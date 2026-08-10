package com.example.foodlink_mobile.ui.screens.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.DetailTransaksiResponse
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.awaitResponse
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * State layar Detail Transaksi.
 *
 * KENAPA DIPINDAH KE ViewModel:
 * DetailTransaksiActivity lama memegang currentDetailData, currentSnapToken,
 * currentTotalBayar dan countDownTimer sebagai field Activity
 * (DetailTransaksiActivity.kt:64-70). Putar layar saat menunggu pembayaran dan
 * seluruh layar dimuat ulang dari nol: hitung mundur mulai lagi, nomor VA berkedip
 * hilang lalu muncul. Di sini semuanya bertahan.
 *
 * SATU CountDownTimer YANG BOCOR:
 * countDownTimer lama hanya dibatalkan di onDestroy. Setiap kali getDetailTransaksi()
 * berhasil dan status masih Pending, mulaiCountdown() membuat timer BARU — dan yang
 * lama memang dibatalkan di awal fungsi, tapi refresh yang dipicu onFinish() bisa
 * menumpuk. Di sini hitung mundur adalah satu Job coroutine yang terikat
 * viewModelScope: dibatalkan otomatis, tidak mungkin dobel.
 *
 * SEMUA PERMUKAAN API DIPERTAHANKAN PERSIS:
 * getDetailTransaksi, cekStatusTransaksi, gantiMetodePoin, batalkanTransaksi dan
 * getProfile dipanggil dengan endpoint, header dan urutan yang sama. Yang berubah
 * hanya callback Retrofit -> coroutine (lewat awaitResponse) supaya request ikut
 * dibatalkan saat layar ditutup — callback lama tetap berjalan dan menyentuh View
 * yang sudah mati.
 */
class DetailTransaksiViewModel(app: Application) : AndroidViewModel(app) {

    /** Perintah satu kali ke Activity (SDK pihak ketiga / navigasi). */
    sealed interface Aksi {
        data class BukaMidtrans(val snapToken: String) : Aksi
        data class KeHalamanSukses(val kodeTransaksi: String, val totalBayar: Int) : Aksi
        data object Tutup : Aksi
    }

    /** Dialog yang sedang tampil. null = tidak ada. */
    sealed interface Dialog {
        data object KonfirmasiBatal : Dialog
        data class GantiMetode(val saldoPoin: Int? = null, val gagalMuat: Boolean = false) : Dialog
        data class Info(val judul: String, val isi: String) : Dialog
    }

    /** Hasil hitung mundur batas pembayaran. */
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

    private val _sedangCekStatus = MutableStateFlow(false)
    val sedangCekStatus: StateFlow<Boolean> = _sedangCekStatus.asStateFlow()

    private val _sedangBatalkan = MutableStateFlow(false)
    val sedangBatalkan: StateFlow<Boolean> = _sedangBatalkan.asStateFlow()

    private val _sedangMenyegarkan = MutableStateFlow(false)
    val sedangMenyegarkan: StateFlow<Boolean> = _sedangMenyegarkan.asStateFlow()

    private val _dialog = MutableStateFlow<Dialog?>(null)
    val dialog: StateFlow<Dialog?> = _dialog.asStateFlow()

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    private val _aksi = MutableStateFlow<Aksi?>(null)
    val aksi: StateFlow<Aksi?> = _aksi.asStateFlow()

    private var kodeTransaksi: String = ""
    private var totalBayarTerakhir: Int = 0
    private var timerJob: Job? = null
    private var sudahMulai = false

    // ------------------------------------------------------------------ SIKLUS

    fun mulai(kode: String) {
        if (sudahMulai) return
        sudahMulai = true
        kodeTransaksi = kode

        if (kode.isBlank()) {
            _pesan.value = "Kode transaksi tidak ditemukan"
            _aksi.value = Aksi.Tutup
            return
        }
        muat(pertamaKali = true)
    }

    fun muatUlang() = muat(pertamaKali = false)

    private fun muat(pertamaKali: Boolean) {
        val token = session.getToken()
        if (token == null) {
            _state.value = UiState.Error("Sesi berakhir, silakan login kembali")
            return
        }

        viewModelScope.launch {
            if (pertamaKali) _state.value = UiState.Loading else _sedangMenyegarkan.value = true

            try {
                val response = api.getDetailTransaksi("Bearer $token", kodeTransaksi).awaitResponse()
                if (response.isSuccessful) {
                    val data = response.body()
                    if (data != null) {
                        totalBayarTerakhir = data.rincianBiaya.totalBayar
                        _state.value = UiState.Success(data)
                        aturHitungMundur(data)
                    } else {
                        tandaiGagal("Data transaksi kosong", pertamaKali)
                    }
                } else {
                    tandaiGagal("Gagal memuat data (${response.code()})", pertamaKali)
                }
            } catch (e: Exception) {
                tandaiGagal("Koneksi gagal: ${e.message ?: "tidak diketahui"}", pertamaKali)
            }

            _sedangMenyegarkan.value = false
        }
    }

    /**
     * Kegagalan saat menyegarkan TIDAK menghapus data yang sudah tampil.
     * Kode lama memakai Toast untuk semua kegagalan; kalau refresh gagal, layar
     * tetap menampilkan data lama tanpa penjelasan. Di sini: gagal saat pemuatan
     * pertama -> layar error dengan tombol coba lagi; gagal saat refresh -> data
     * lama dipertahankan, pesan lewat snackbar.
     */
    private fun tandaiGagal(pesanError: String, pertamaKali: Boolean) {
        if (pertamaKali || _state.value !is UiState.Success) {
            _state.value = UiState.Error(pesanError)
        } else {
            _pesan.value = pesanError
        }
    }

    // ----------------------------------------------------------- HITUNG MUNDUR

    /**
     * Hitung mundur 10 menit dari waktu transaksi — aturan yang sama persis dengan
     * mulaiCountdown() lama (DetailTransaksiActivity.kt:242-299), termasuk daftar
     * format tanggal yang dicoba dan ambang 5 menit untuk warna merah.
     *
     * Bedanya: ini coroutine, bukan CountDownTimer. CountDownTimer memegang Handler
     * yang terikat Activity; kalau Activity mati sebelum onDestroy sempat jalan,
     * tick berikutnya menyentuh TextView yang sudah lepas. viewModelScope membatalkan
     * job ini secara otomatis.
     */
    private fun aturHitungMundur(data: DetailTransaksiResponse) {
        timerJob?.cancel()

        if (data.status != STATUS_PENDING) {
            _hitungMundur.value = null
            return
        }

        val tanggal = data.tanggal
        if (tanggal.isBlank()) {
            _hitungMundur.value = HitungMundur("Bayar sebelum: -")
            return
        }

        val waktuTransaksi = parseTanggal(tanggal)
        if (waktuTransaksi == null) {
            _hitungMundur.value = HitungMundur("Bayar sebelum: $tanggal")
            return
        }

        val batasMs = waktuTransaksi.time + TimeUnit.MINUTES.toMillis(BATAS_BAYAR_MENIT)

        timerJob = viewModelScope.launch {
            while (true) {
                val sisa = batasMs - System.currentTimeMillis()
                if (sisa <= 0) {
                    _hitungMundur.value =
                        HitungMundur("Waktu pembayaran habis", mendesak = true, habis = true)
                    // Perilaku onFinish() lama: menyegarkan status dari server.
                    muatUlang()
                    return@launch
                }

                val jam = TimeUnit.MILLISECONDS.toHours(sisa)
                val menit = TimeUnit.MILLISECONDS.toMinutes(sisa) % 60
                val detik = TimeUnit.MILLISECONDS.toSeconds(sisa) % 60

                _hitungMundur.value = HitungMundur(
                    teks = "%02d:%02d:%02d".format(jam, menit, detik),
                    mendesak = sisa < TimeUnit.MINUTES.toMillis(AMBANG_MENDESAK_MENIT)
                )
                delay(1000)
            }
        }
    }

    private fun parseTanggal(raw: String): Date? {
        for (pola in FORMAT_TANGGAL) {
            val hasil = runCatching {
                SimpleDateFormat(pola, Locale.getDefault()).parse(raw)
            }.getOrNull()
            if (hasil != null) return hasil
        }
        return null
    }

    // ------------------------------------------------------------------- AKSI

    fun bayarUlang() {
        val snapToken = (_state.value as? UiState.Success)?.data?.snapToken
        if (snapToken.isNullOrEmpty()) {
            _pesan.value = "Token tidak tersedia"
            return
        }
        _aksi.value = Aksi.BukaMidtrans(snapToken)
    }

    /** Dipanggil setelah UI Midtrans ditutup — status apa pun berujung refresh. */
    fun hasilMidtrans(status: String?) {
        when (status) {
            "success", "settlement", "capture" -> _pesan.value = "Pembayaran Berhasil!"
            "pending" -> _pesan.value = "Menunggu konfirmasi pembayaran..."
        }
        muatUlang()
    }

    fun cekStatus() {
        if (_sedangCekStatus.value) return
        val token = session.getToken() ?: return

        _sedangCekStatus.value = true
        viewModelScope.launch {
            try {
                val response = api.cekStatusTransaksi("Bearer $token", kodeTransaksi).awaitResponse()
                if (response.isSuccessful) {
                    val statusBaru = response.body()?.get("status")?.toString().orEmpty()
                    if (statusBaru in STATUS_LUNAS) {
                        _pesan.value = "Pembayaran terverifikasi!"
                        muatUlang()
                    } else {
                        _pesan.value = "Pembayaran belum terkonfirmasi"
                    }
                }
            } catch (e: Exception) {
                _pesan.value = "Koneksi gagal"
            }
            _sedangCekStatus.value = false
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
        if (_sedangBatalkan.value) return
        val token = session.getToken() ?: return

        _sedangBatalkan.value = true
        viewModelScope.launch {
            try {
                val response = api.batalkanTransaksi("Bearer $token", kodeTransaksi).awaitResponse()
                if (response.isSuccessful) {
                    _pesan.value = "Transaksi berhasil dibatalkan"
                    muatUlang()
                } else {
                    _pesan.value = "Gagal membatalkan (${response.code()})"
                }
            } catch (e: Exception) {
                _pesan.value = "Koneksi gagal: ${e.message ?: "tidak diketahui"}"
            }
            _sedangBatalkan.value = false
        }
    }

    // ---------------------------------------------------------- GANTI METODE

    /**
     * Membuka panel ganti metode dan memuat saldo poin.
     *
     * Kode lama membangun AlertDialog dari dialog_ganti_metode.xml lalu mengisi
     * TextView-nya dari dalam callback Retrofit — kalau user menutup dialog sebelum
     * respons tiba, callback tetap menulis ke view yang sudah dilepas. Di sini
     * saldo hanyalah state; dialog yang sudah tertutup tidak menerima apa pun.
     */
    fun bukaGantiMetode() {
        _dialog.value = Dialog.GantiMetode()
        val token = session.getToken() ?: ""

        viewModelScope.launch {
            val poin = try {
                val response = api.getProfile("Bearer $token").awaitResponse()
                if (response.isSuccessful) response.body()?.user?.poin else null
            } catch (e: Exception) {
                null
            }

            // Hanya perbarui kalau dialognya masih yang sama.
            val sekarang = _dialog.value
            if (sekarang is Dialog.GantiMetode) {
                _dialog.value = Dialog.GantiMetode(saldoPoin = poin, gagalMuat = poin == null)
            }
        }
    }

    fun totalBayar(): Int = totalBayarTerakhir

    fun bayarDenganPoin() {
        _dialog.value = null
        val token = session.getToken() ?: return

        _sedangBatalkan.value = false
        viewModelScope.launch {
            try {
                val response = api.gantiMetodePoin("Bearer $token", kodeTransaksi).awaitResponse()
                if (response.isSuccessful) {
                    _pesan.value = "Berhasil dibayar dengan poin!"
                    _aksi.value = Aksi.KeHalamanSukses(kodeTransaksi, totalBayarTerakhir)
                } else {
                    val err = response.errorBody()?.string() ?: "Gagal"
                    _pesan.value = "Gagal: $err"
                }
            } catch (e: Exception) {
                _pesan.value = "Error: ${e.message ?: "tidak diketahui"}"
            }
        }
    }

    /**
     * Pilihan Midtrans di panel ganti metode.
     * Aturannya sama dengan kode lama: kalau VA sudah terbit, user harus membatalkan
     * transaksi dulu; kalau belum, ambil snapToken terbaru lalu buka Midtrans.
     */
    fun pilihMidtransDariGantiMetode() {
        val data = (_state.value as? UiState.Success)?.data ?: return
        _dialog.value = null

        if (!data.vaNumber.isNullOrEmpty()) {
            _dialog.value = Dialog.Info(
                judul = "Ganti Metode Midtrans",
                isi = "Anda sudah memiliki tagihan ${labelMetode(data)}. " +
                    "Silakan batalkan transaksi ini terlebih dahulu jika ingin memilih bank lain."
            )
            return
        }

        val token = session.getToken() ?: return
        viewModelScope.launch {
            try {
                val response = api.getDetailTransaksi("Bearer $token", kodeTransaksi).awaitResponse()
                if (response.isSuccessful) {
                    val snapToken = response.body()?.snapToken
                    if (!snapToken.isNullOrEmpty()) {
                        _aksi.value = Aksi.BukaMidtrans(snapToken)
                    } else {
                        _pesan.value = "Token pembayaran tidak tersedia"
                    }
                }
            } catch (e: Exception) {
                _pesan.value = "Gagal menghubungi server"
            }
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

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    companion object {
        const val STATUS_PENDING = "Pending"
        private const val BATAS_BAYAR_MENIT = 10L
        private const val AMBANG_MENDESAK_MENIT = 5L
        private val STATUS_LUNAS = setOf("Paid", "Siap Diambil", "Selesai")
        private val FORMAT_TANGGAL = arrayOf(
            "yyyy-MM-dd HH:mm:ss",
            "dd MMM yyyy, HH:mm",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
        )

        /** Pemetaan payment_type -> nama yang dibaca manusia. Disalin persis. */
        fun labelMetode(data: DetailTransaksiResponse): String {
            val type = data.paymentType?.lowercase() ?: ""
            val bank = data.bank?.uppercase() ?: ""

            return when {
                type.contains("bca") || bank == "BCA" -> "BCA Virtual Account"
                type.contains("bni") || bank == "BNI" -> "BNI Virtual Account"
                type.contains("bri") || bank == "BRI" -> "BRI Virtual Account"
                type.contains("mandiri") || type.contains("echannel") || bank == "MANDIRI" -> "Mandiri Bill"
                type.contains("permata") || bank == "PERMATA" -> "Permata Virtual Account"
                type.contains("gopay") -> "GoPay"
                type.contains("shopeepay") -> "ShopeePay"
                type.contains("qris") -> "QRIS"
                type.contains("cstore") || type.contains("alfamart") || type.contains("indomaret") ->
                    "Gerai Retail (Minimarket)"
                type == "bank_transfer" -> if (bank.isNotEmpty()) "Transfer Bank $bank" else "Transfer Bank"
                type.isEmpty() -> "Midtrans"
                else -> data.paymentType?.replace("_", " ")?.uppercase() ?: "Midtrans"
            }
        }
    }
}
