package com.example.foodlink_mobile.ui.screens.detail

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.DetailTransaksiResponse
import com.example.foodlink_mobile.data.StatusPesanan
import com.example.foodlink_mobile.data.StatusPesananResponse
import com.example.foodlink_mobile.data.TagihanMidtrans
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.utils.Formatters
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * State layar Detail Transaksi, termasuk seluruh urusan membayar pesanan yang masih menunggu.
 *
 * Lunas atau belum selalu ditanyakan ke server. Laporan SDK Midtrans di HP tidak dipakai,
 * karena bisa keliru atau tidak sampai (misalnya aplikasi ditutup di tengah pembayaran).
 */
class DetailTransaksiViewModel(app: Application) : AndroidViewModel(app) {

    /** Perintah satu kali ke Activity (halaman bayar / navigasi). */
    sealed interface Aksi {
        data class BukaMidtrans(val tagihan: TagihanMidtrans) : Aksi
        data class KeHalamanSukses(val kodeTransaksi: String, val totalBayar: Int) : Aksi
        data object Tutup : Aksi
    }

    /** Dialog yang sedang tampil. null = tidak ada. */
    sealed interface Dialog {
        data object KonfirmasiBatal : Dialog
        data class GantiMetode(val saldoPoin: Int? = null, val gagalMuat: Boolean = false) : Dialog
        data class Info(val judul: String, val isi: String) : Dialog
    }

    /** Aksi yang sedang berjalan. */
    enum class Proses { CEK_STATUS, MEMBATALKAN, BAYAR_POIN }

    /** Hitung mundur batas pembayaran. */
    data class HitungMundur(
        val teks: String,
        val mendesak: Boolean = false,
        val habis: Boolean = false
    )

    private val session = SessionManager(app.applicationContext)
    private val api = ApiClient.instance

    private val _state = MutableStateFlow<UiState<DetailTransaksiResponse>>(UiState.Loading)
    val state: StateFlow<UiState<DetailTransaksiResponse>> = _state.asStateFlow()

    private val _hitungMundur = MutableStateFlow<HitungMundur?>(null)
    val hitungMundur: StateFlow<HitungMundur?> = _hitungMundur.asStateFlow()

    private val _proses = MutableStateFlow<Proses?>(null)
    val proses: StateFlow<Proses?> = _proses.asStateFlow()

    private val _sedangMenyegarkan = MutableStateFlow(false)
    val sedangMenyegarkan: StateFlow<Boolean> = _sedangMenyegarkan.asStateFlow()

    private val _dialog = MutableStateFlow<Dialog?>(null)
    val dialog: StateFlow<Dialog?> = _dialog.asStateFlow()

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    private val _aksi = MutableStateFlow<Aksi?>(null)
    val aksi: StateFlow<Aksi?> = _aksi.asStateFlow()

    private var kodeTransaksi: String = ""
    private var timerJob: Job? = null
    private var sudahMulai = false

    private val data: DetailTransaksiResponse?
        get() = (_state.value as? UiState.Success)?.data

    // ------------------------------------------------------------------ SIKLUS

    /** @param langsungBayar buka halaman bayar begitu datanya siap (baru saja checkout) */
    fun mulai(kode: String, langsungBayar: Boolean = false) {
        if (sudahMulai) return
        sudahMulai = true
        kodeTransaksi = kode

        if (kode.isBlank()) {
            _aksi.value = Aksi.Tutup
            return
        }
        viewModelScope.launch {
            muatDetail()
            if (langsungBayar && data?.menungguBayar == true) bayarSekarang()
        }
    }

    fun muatUlang() {
        viewModelScope.launch { muatDetail() }
    }

    /**
     * Dipanggil setiap kali layar tampil. Setelah halaman bayar ditutup (atau aplikasi dibuka
     * lagi dari latar belakang), inilah yang mencari tahu apakah pembayarannya sudah masuk.
     */
    fun saatTampil() {
        if (data?.menungguBayar == true) periksaStatus(atasPermintaan = false)
    }

    /**
     * Kegagalan saat menyegarkan TIDAK menghapus data yang sudah tampil: cukup lewat snackbar.
     * Layar kesalahan hanya muncul bila memang belum ada data sama sekali.
     */
    private suspend fun muatDetail() {
        if (data == null) _state.value = UiState.Loading else _sedangMenyegarkan.value = true

        when (val hasil = api.getDetailTransaksi(session.bearer(), kodeTransaksi).ambil()) {
            is Resource.Success -> {
                _state.value = UiState.Success(hasil.data)
                aturHitungMundur(hasil.data)
            }

            is Resource.Error ->
                if (data == null) _state.value = UiState.Error(hasil.message)
                else _pesan.value = hasil.message
        }

        _sedangMenyegarkan.value = false
    }

    // ----------------------------------------------------------- HITUNG MUNDUR

    /**
     * Sisa waktunya dari server, lalu dihitung turun dengan jam internal HP yang tidak
     * terpengaruh bila pengguna mengubah tanggal atau jamnya.
     */
    private fun aturHitungMundur(data: DetailTransaksiResponse) {
        timerJob?.cancel()

        val sisaDetik = data.sisaDetik
        if (!data.menungguBayar || sisaDetik == null) {
            _hitungMundur.value = null
            return
        }

        val batas = SystemClock.elapsedRealtime() + sisaDetik * 1000
        timerJob = viewModelScope.launch {
            do {
                val sisa = (batas - SystemClock.elapsedRealtime() + 999) / 1000
                _hitungMundur.value = HitungMundur(
                    teks = Formatters.sisaWaktu(sisa),
                    mendesak = sisa < AMBANG_MENDESAK_DETIK,
                    habis = sisa <= 0
                )
                delay(1000)
            } while (sisa > 0)
        }
    }

    // ------------------------------------------------------------------- AKSI

    /**
     * Hanya satu aksi pada satu waktu, jadi ketukan ganda tidak mengirim permintaan kedua.
     *
     * @param otomatis dijalankan aplikasi sendiri, jadi tidak perlu memberi tahu bila dilewati
     */
    private fun jalankan(proses: Proses, otomatis: Boolean = false, kerja: suspend () -> Unit) {
        if (_proses.value != null) {
            if (!otomatis) _pesan.value = "Tunggu sebentar, permintaan sebelumnya masih diproses."
            return
        }
        _proses.value = proses
        viewModelScope.launch {
            try {
                kerja()
            } finally {
                _proses.value = null
            }
        }
    }

    fun bayarSekarang() {
        val tagihan = data?.tagihan
        if (tagihan == null) {
            _pesan.value = "Halaman pembayaran belum tersedia. Silakan muat ulang."
            return
        }
        _aksi.value = Aksi.BukaMidtrans(tagihan)
    }

    fun gagalMembukaPembayaran() {
        _pesan.value = "Halaman pembayaran tidak bisa dibuka. Pastikan ada aplikasi browser di HP Anda."
    }

    fun cekStatus() = periksaStatus(atasPermintaan = true)

    private fun periksaStatus(atasPermintaan: Boolean) = jalankan(
        Proses.CEK_STATUS, otomatis = !atasPermintaan
    ) {
        when (val hasil = api.cekStatusTransaksi(session.bearer(), kodeTransaksi).ambil()) {
            is Resource.Success -> terapkanStatus(hasil.data, atasPermintaan)
            is Resource.Error -> _pesan.value = hasil.message
        }
    }

    private suspend fun terapkanStatus(status: StatusPesananResponse, atasPermintaan: Boolean) {
        if (StatusPesanan.lunas(status.status)) {
            _aksi.value = Aksi.KeHalamanSukses(kodeTransaksi, status.totalHarga)
            return
        }

        // Nomor VA atau alasan batalnya baru ada di detail.
        muatDetail()

        if (status.status == StatusPesanan.BATAL) {
            _pesan.value = status.alasanBatal ?: "Pesanan ini sudah dibatalkan."
        } else if (atasPermintaan) {
            _pesan.value = "Pembayaran belum kami terima."
        }
    }

    fun mintaKonfirmasiBatal() {
        _dialog.value = Dialog.KonfirmasiBatal
    }

    fun tutupDialog() {
        _dialog.value = null
    }

    fun batalkanTransaksi() {
        _dialog.value = null
        jalankan(Proses.MEMBATALKAN) {
            val hasil = api.batalkanTransaksi(session.bearer(), kodeTransaksi)
                .ambil("Pesanan tidak bisa dibatalkan.")
            muatDetail() // Gagal pun dimuat ulang: mungkin statusnya sudah berubah.
            _pesan.value = when (hasil) {
                is Resource.Success -> hasil.data.message ?: "Transaksi berhasil dibatalkan"
                is Resource.Error -> hasil.message
            }
        }
    }

    // ---------------------------------------------------------- GANTI METODE

    /** Saldo dimuat setelah panelnya terbuka, supaya ketukan langsung terasa ditanggapi. */
    fun bukaGantiMetode() {
        _dialog.value = Dialog.GantiMetode()

        viewModelScope.launch {
            val hasil = api.getProfile(session.bearer()).ambil()
            val poin = (hasil as? Resource.Success)?.data?.user?.poin

            // Panelnya bisa sudah ditutup sebelum jawaban datang.
            if (_dialog.value is Dialog.GantiMetode) {
                _dialog.value = Dialog.GantiMetode(saldoPoin = poin, gagalMuat = poin == null)
            }
        }
    }

    fun totalBayar(): Int = data?.rincianBiaya?.totalBayar ?: 0

    fun bayarDenganPoin() {
        _dialog.value = null
        jalankan(Proses.BAYAR_POIN) {
            val hasil = api.gantiMetodePoin(session.bearer(), kodeTransaksi)
                .ambil("Pembayaran dengan poin gagal.")
            when (hasil) {
                is Resource.Success -> _aksi.value = Aksi.KeHalamanSukses(kodeTransaksi, totalBayar())
                is Resource.Error -> {
                    muatDetail()
                    _pesan.value = hasil.message
                }
            }
        }
    }

    /** Setelah nomor VA terbit, bank lain hanya bisa dipilih lewat pesanan baru. */
    fun pilihMidtransDariGantiMetode() {
        val data = data ?: return
        _dialog.value = null

        if (data.vaNumber.isNullOrEmpty()) {
            bayarSekarang()
        } else {
            _dialog.value = Dialog.Info(
                judul = "Ganti Metode Midtrans",
                isi = "Anda sudah memiliki tagihan ${labelMetode(data)}. " +
                    "Silakan batalkan transaksi ini terlebih dahulu jika ingin memilih cara bayar lain."
            )
        }
    }

    // ------------------------------------------------------------------ UTIL

    fun tampilkanPesan(teks: String) {
        _pesan.value = teks
    }

    fun pesanDitampilkan() {
        _pesan.value = null
    }

    fun aksiSelesai() {
        _aksi.value = null
    }

    companion object {
        private const val AMBANG_MENDESAK_DETIK = 5 * 60

        /** Nama cara bayar yang mudah dibaca, dari payment_type dan nama bank kiriman Midtrans. */
        fun labelMetode(data: DetailTransaksiResponse): String {
            val type = data.paymentType?.lowercase().orEmpty()
            val bank = data.bank?.uppercase().orEmpty()

            return when {
                type == "echannel" || bank == "MANDIRI" -> "Mandiri Bill"
                type == "bank_transfer" && bank.isNotEmpty() -> "$bank Virtual Account"
                type == "bank_transfer" -> "Transfer Bank"
                type == "cstore" -> when (bank) {
                    "INDOMARET" -> "Indomaret"
                    "ALFAMART" -> "Alfamart"
                    else -> "Gerai Minimarket"
                }
                type == "gopay" -> "GoPay"
                type == "shopeepay" -> "ShopeePay"
                type.endsWith("qris") -> "QRIS"
                type == "credit_card" -> "Kartu Kredit"
                type.isEmpty() -> data.metodePembayaran ?: "Midtrans"
                else -> type.replace('_', ' ').replaceFirstChar(Char::uppercase)
            }
        }
    }
}
