package com.example.foodlink_mobile.ui.screens.payment

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.CheckoutItem
import com.example.foodlink_mobile.data.CheckoutRequest
import com.example.foodlink_mobile.data.CheckoutResponse
import com.example.foodlink_mobile.data.HitungResponse
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.data.StatusPesanan
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * State layar Pembayaran.
 *
 * Total, PPN, biaya layanan, dan potongan voucher tidak dihitung di HP. Semuanya diminta ke
 * server, sehingga angka yang disetujui pembeli selalu sama dengan yang ditagih.
 */
class PaymentViewModel(app: Application) : AndroidViewModel(app) {

    /** Perintah satu kali dari ViewModel ke Activity. */
    sealed interface Aksi {
        data class KeHalamanSukses(val kodeTransaksi: String, val totalBayar: Int) : Aksi

        /** Pesanan sudah dibuat, tinggal dibayar lewat Midtrans dari layar detailnya. */
        data class BayarLewatMidtrans(val kodeTransaksi: String) : Aksi
        data object Tutup : Aksi
    }

    private val session = SessionManager(app.applicationContext)
    private val api = ApiClient.instance

    private val _items = MutableStateFlow<List<ItemCheckout>>(emptyList())
    val items: StateFlow<List<ItemCheckout>> = _items.asStateFlow()

    /** Biaya dari server. Selama belum Success, tombol bayar tidak aktif. */
    private val _biaya = MutableStateFlow<UiState<HitungResponse>>(UiState.Loading)
    val biaya: StateFlow<UiState<HitungResponse>> = _biaya.asStateFlow()

    private val _kodeVoucher = MutableStateFlow("")
    val kodeVoucher: StateFlow<String> = _kodeVoucher.asStateFlow()

    private val _sedangMenghitung = MutableStateFlow(false)
    val sedangMenghitung: StateFlow<Boolean> = _sedangMenghitung.asStateFlow()

    private val _sedangValidasiVoucher = MutableStateFlow(false)
    val sedangValidasiVoucher: StateFlow<Boolean> = _sedangValidasiVoucher.asStateFlow()

    private val _sedangMemproses = MutableStateFlow(false)
    val sedangMemproses: StateFlow<Boolean> = _sedangMemproses.asStateFlow()

    /** false = Saldo Poin (bawaan). */
    private val _metodeMidtrans = MutableStateFlow(false)
    val metodeMidtrans: StateFlow<Boolean> = _metodeMidtrans.asStateFlow()

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    private val _aksi = MutableStateFlow<Aksi?>(null)
    val aksi: StateFlow<Aksi?> = _aksi.asStateFlow()

    private var sudahDiisi = false
    private var hitungJob: Job? = null

    private val hitungan: HitungResponse?
        get() = (_biaya.value as? UiState.Success)?.data

    /**
     * Dijaga agar hanya berjalan sekali supaya rotasi layar tidak mereset voucher yang sudah dipasang.
     *
     * @param kodeVoucher voucher yang dipilih sebelum belanja, langsung dicoba
     */
    fun mulai(listProduk: List<Produk>, listQty: List<Int>, kodeVoucher: String? = null) {
        if (sudahDiisi) return
        sudahDiisi = true

        _items.value = listProduk.zip(listQty) { produk, qty -> ItemCheckout(produk, qty) }
        if (_items.value.isEmpty()) {
            _aksi.value = Aksi.Tutup
            return
        }

        if (kodeVoucher.isNullOrBlank()) hitung(voucher = null) else applyVoucher(kodeVoucher)
    }

    fun setKodeVoucher(kode: String) {
        _kodeVoucher.value = kode.uppercase()
    }

    fun setMetode(midtrans: Boolean) {
        _metodeMidtrans.value = midtrans
    }

    fun pesanDitampilkan() {
        _pesan.value = null
    }

    fun aksiSelesai() {
        _aksi.value = null
    }

    fun mitraIdAktif(): Int = _items.value.firstOrNull()?.produk?.mitraId ?: 0

    // ------------------------------------------------------------------ BIAYA

    private fun keranjang(voucher: String?) = CheckoutRequest(
        items = _items.value.map { CheckoutItem(it.produk.produkId, it.qty, it.produk.harga) },
        kodeVoucher = voucher
    )

    /** Setelah gagal memuat, atau setelah saldo poin berubah. Voucher yang terpasang tetap dipakai. */
    fun hitungUlang() {
        val lama = hitungan
        hitung(voucher = if (lama == null) _kodeVoucher.value.trim().ifEmpty { null } else lama.kodeVoucher)
    }

    private fun hitung(voucher: String?, voucherBaru: Boolean = false) {
        // Jawaban untuk voucher sebelumnya tidak boleh menimpa yang terbaru.
        hitungJob?.cancel()
        _sedangMenghitung.value = true
        _sedangValidasiVoucher.value = voucherBaru

        hitungJob = viewModelScope.launch {
            // Biaya lama tetap tampil selama yang baru dihitung, supaya layarnya tidak berkedip.
            if (hitungan == null) _biaya.value = UiState.Loading

            when (val hasil = api.hitungBiaya(session.bearer(), keranjang(voucher)).ambil()) {
                is Resource.Success -> {
                    _biaya.value = UiState.Success(hasil.data)
                    if (voucherBaru) laporkanVoucher(hasil.data)
                }

                is Resource.Error ->
                    if (hitungan == null) _biaya.value = UiState.Error(hasil.message)
                    else _pesan.value = hasil.message
            }

            _sedangMenghitung.value = false
            _sedangValidasiVoucher.value = false
        }
    }

    private fun laporkanVoucher(hasil: HitungResponse) {
        if (hasil.kodeVoucher != null) {
            _kodeVoucher.value = hasil.kodeVoucher
            _pesan.value = "Voucher berhasil dipasang!"
        } else {
            _pesan.value = hasil.pesanVoucher ?: "Voucher tidak bisa dipakai."
        }
    }

    // ---------------------------------------------------------------- VOUCHER

    /** Dipanggil dari tombol "Pakai" maupun dari hasil VoucherActivity. */
    fun applyVoucher(kode: String = _kodeVoucher.value) {
        val bersih = kode.trim().uppercase()
        if (bersih.isEmpty()) return

        _kodeVoucher.value = bersih
        hitung(voucher = bersih, voucherBaru = true)
    }

    fun hapusVoucher() {
        _kodeVoucher.value = ""
        hitung(voucher = null)
    }

    // ------------------------------------------------------------- PEMBAYARAN

    fun bayar() {
        val biaya = hitungan ?: return
        if (_sedangMemproses.value || _sedangMenghitung.value) return
        _sedangMemproses.value = true

        val gratis = biaya.rincian.totalBayar == 0
        val lewatMidtrans = _metodeMidtrans.value && !gratis
        val isi = keranjang(biaya.kodeVoucher)

        viewModelScope.launch {
            val permintaan =
                if (lewatMidtrans) api.checkout(session.bearer(), isi)
                else api.checkoutPoin(session.bearer(), isi)

            when (val hasil = permintaan.ambil("Pesanan tidak bisa dibuat.")) {
                is Resource.Success -> lanjutkan(hasil.data)

                is Resource.Error -> {
                    // Tanpa jawaban dari server, pesanannya bisa saja sudah terlanjur dibuat.
                    _pesan.value = if (hasil.code == null) {
                        "${hasil.message} Periksa Riwayat sebelum memesan lagi, " +
                            "siapa tahu pesanan ini sudah masuk."
                    } else {
                        hasil.message
                    }
                    _sedangMemproses.value = false
                    // Ditolak biasanya karena stok, harga, atau voucher berubah.
                    if (hasil.code != null) hitung(voucher = biaya.kodeVoucher)
                }
            }
        }
    }

    /** Tombol bayar sengaja tidak diaktifkan lagi: pesanannya sudah ada dan layar ini ditutup. */
    private fun lanjutkan(pesanan: CheckoutResponse) {
        val kode = pesanan.kodeTransaksi.orEmpty()
        _aksi.value = if (StatusPesanan.lunas(pesanan.status)) {
            Aksi.KeHalamanSukses(kode, pesanan.totalBayar)
        } else {
            Aksi.BayarLewatMidtrans(kode)
        }
    }
}
