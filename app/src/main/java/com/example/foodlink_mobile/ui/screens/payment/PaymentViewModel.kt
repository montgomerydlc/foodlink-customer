package com.example.foodlink_mobile.ui.screens.payment

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.api.CheckoutItem
import com.example.foodlink_mobile.api.CheckoutRequest
import com.example.foodlink_mobile.data.CekVoucherRequest
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.data.VoucherModel
import com.example.foodlink_mobile.repository.VoucherRepository
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.awaitResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * State layar Pembayaran.
 *
 * KENAPA DIPINDAH KE ViewModel:
 * PaymentActivity lama menyimpan totalHarga, totalBayar, nominalDiskon dan
 * selectedVoucher sebagai field Activity (PaymentActivity.kt:35-38). Semuanya hilang
 * saat konfigurasi berubah — putar layar setelah memasang voucher, dan diskonnya
 * lenyap sementara EditText masih menampilkan kodenya. User melihat kode voucher
 * terpasang tapi harga kembali penuh. Di sini state-nya bertahan.
 *
 * YANG SENGAJA TETAP DI ACTIVITY:
 * UiKitApi Midtrans butuh instance Activity dan ActivityResultLauncher, jadi
 * pemanggilan startPaymentUiFlow tetap di Activity. ViewModel hanya memberi tahu
 * "snap token sudah siap" lewat [aksi]. Batas ini penting: alur pembayaran adalah
 * bagian paling berisiko untuk disentuh, jadi urutan panggilan Midtrans tidak
 * diubah sama sekali — hanya sumber datanya yang berpindah.
 */
class PaymentViewModel(app: Application) : AndroidViewModel(app) {

    /** Perintah satu kali dari ViewModel ke Activity (navigasi / SDK pihak ketiga). */
    sealed interface Aksi {
        data class BukaMidtrans(val snapToken: String) : Aksi
        data class KeHalamanSukses(val kodeTransaksi: String) : Aksi
        data class KeDetailTransaksi(val kodeTransaksi: String) : Aksi
        data object Tutup : Aksi
    }

    private val session = SessionManager(app.applicationContext)
    private val voucherRepo = VoucherRepository(ApiClient.instance)

    private val _items = MutableStateFlow<List<ItemCheckout>>(emptyList())
    val items: StateFlow<List<ItemCheckout>> = _items.asStateFlow()

    private val _totalHarga = MutableStateFlow(0)
    val totalHarga: StateFlow<Int> = _totalHarga.asStateFlow()

    private val _nominalDiskon = MutableStateFlow(0)
    val nominalDiskon: StateFlow<Int> = _nominalDiskon.asStateFlow()

    private val _totalBayar = MutableStateFlow(0)
    val totalBayar: StateFlow<Int> = _totalBayar.asStateFlow()

    private val _kodeVoucher = MutableStateFlow("")
    val kodeVoucher: StateFlow<String> = _kodeVoucher.asStateFlow()

    private val _voucherTerpasang = MutableStateFlow<VoucherModel?>(null)
    val voucherTerpasang: StateFlow<VoucherModel?> = _voucherTerpasang.asStateFlow()

    private val _sedangValidasiVoucher = MutableStateFlow(false)
    val sedangValidasiVoucher: StateFlow<Boolean> = _sedangValidasiVoucher.asStateFlow()

    private val _sedangMemproses = MutableStateFlow(false)
    val sedangMemproses: StateFlow<Boolean> = _sedangMemproses.asStateFlow()

    /** false = Saldo Poin (default, sama dengan rbPayPoint android:checked="true"). */
    private val _metodeMidtrans = MutableStateFlow(false)
    val metodeMidtrans: StateFlow<Boolean> = _metodeMidtrans.asStateFlow()

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    private val _aksi = MutableStateFlow<Aksi?>(null)
    val aksi: StateFlow<Aksi?> = _aksi.asStateFlow()

    /** Dipakai Activity untuk mengisi trxId saat Midtrans kembali. */
    var kodeTransaksiSaatIni: String? = null
        private set

    private var sudahDiisi = false

    /**
     * Mengisi layar dari extra intent. Dijaga agar hanya berjalan sekali supaya
     * rotasi layar tidak mereset diskon yang sudah dipasang.
     */
    fun mulai(listProduk: List<Produk>, listQty: List<Int>, totalHarga: Int) {
        if (sudahDiisi) return
        sudahDiisi = true

        // Dua list paralel dipasangkan DI SATU TEMPAT. CartAdapter lama mengindeks
        // listCart[position] dan listQty[position] terpisah, jadi panjang yang tidak
        // sama langsung berarti IndexOutOfBoundsException saat menggambar baris.
        // zip() memotong pada panjang terpendek: data cacat menghasilkan daftar
        // lebih pendek, bukan aplikasi tertutup.
        _items.value = listProduk.zip(listQty) { produk, qty -> ItemCheckout(produk, qty) }
        _totalHarga.value = totalHarga
        _totalBayar.value = totalHarga
    }

    fun setKodeVoucher(kode: String) {
        _kodeVoucher.value = kode.uppercase()
    }

    fun setMetode(midtrans: Boolean) {
        _metodeMidtrans.value = midtrans
    }

    fun tampilkanPesan(teks: String) {
        _pesan.value = teks
    }

    fun pesanDitampilkan() {
        _pesan.value = null
    }

    fun aksiSelesai() {
        _aksi.value = null
    }

    fun mitraIdAktif(): Int = _items.value.firstOrNull()?.produk?.mitraId ?: 0

    // ---------------------------------------------------------------- VOUCHER

    /** Dipanggil dari tombol "Pakai" maupun dari hasil VoucherActivity. */
    fun applyVoucher(kode: String = _kodeVoucher.value) {
        val bersih = kode.trim()
        if (bersih.isEmpty()) return

        _kodeVoucher.value = bersih
        val token = session.getToken()
        if (token == null) {
            _pesan.value = "Sesi habis, silakan login ulang"
            return
        }

        _sedangValidasiVoucher.value = true

        viewModelScope.launch {
            val request = CekVoucherRequest(bersih, mitraIdAktif(), _totalHarga.value.toDouble())

            when (val hasil = voucherRepo.cekVoucher(token, request)) {
                is Resource.Success -> {
                    val body = hasil.data
                    val voucher = body.data
                    if (body.success && voucher != null) {
                        pasangVoucher(voucher)
                    } else {
                        // Pesan dari server dipertahankan apa adanya, sama seperti
                        // PaymentActivity.kt:160.
                        _pesan.value = body.message.ifBlank { "Voucher tidak valid" }
                    }
                }

                is Resource.Error -> _pesan.value = hasil.message

                Resource.Loading -> Unit
            }

            _sedangValidasiVoucher.value = false
        }
    }

    /**
     * Validasi lokal + perhitungan diskon.
     * Ketiga aturan di bawah disalin persis dari applyVoucherLocally lama
     * (PaymentActivity.kt:171-210) termasuk urutan pemeriksaannya.
     */
    private fun pasangVoucher(voucher: VoucherModel) {
        if (_totalHarga.value < voucher.minimalBelanja) {
            _pesan.value = "Minimal belanja belum tercapai"
            return
        }

        if (voucher.alokasi == "menu_tertentu") {
            val targetId = voucher.produkId
            val adaProduk = targetId != null && _items.value.any { it.produk.produkId == targetId }
            if (!adaProduk) {
                _pesan.value = "Voucher ini hanya untuk produk tertentu"
                return
            }
        }

        _voucherTerpasang.value = voucher
        _kodeVoucher.value = voucher.kodeVoucher

        val diskon = when {
            voucher.nominalPotonganDihitung != null -> voucher.nominalPotonganDihitung
            voucher.tipePotongan == "persentase" -> {
                val persen = voucher.nilaiPotongan.toDoubleOrNull() ?: 0.0
                (_totalHarga.value * (persen / 100)).toInt()
            }
            else -> voucher.nilaiPotongan.toDoubleOrNull()?.toInt() ?: 0
        }

        _nominalDiskon.value = diskon
        _totalBayar.value = (_totalHarga.value - diskon).coerceAtLeast(0)
        _pesan.value = "Voucher berhasil dipasang!"
    }

    /**
     * Melepas voucher.
     *
     * FITUR YANG SEBELUMNYA TIDAK ADA: pada kode lama, voucher yang sudah terpasang
     * tidak bisa dibatalkan — nominalDiskon hanya bisa berubah dengan memasang
     * voucher lain, sehingga satu salah klik memaksa user keluar dari layar
     * pembayaran dan checkout ulang dari keranjang.
     */
    fun hapusVoucher() {
        _voucherTerpasang.value = null
        _kodeVoucher.value = ""
        _nominalDiskon.value = 0
        _totalBayar.value = _totalHarga.value
        _pesan.value = "Voucher dilepas"
    }

    // ------------------------------------------------------------- PEMBAYARAN

    fun bayar() {
        if (_sedangMemproses.value) return

        val token = session.getToken()
        if (token == null) {
            _pesan.value = "Sesi habis, silakan login ulang"
            return
        }

        val body = CheckoutRequest(
            _items.value.map { CheckoutItem(it.produk.produkId, it.qty) }
        )

        _sedangMemproses.value = true

        viewModelScope.launch {
            try {
                if (_metodeMidtrans.value) {
                    val response = ApiClient.instance
                        .checkout("Bearer $token", body)
                        .awaitResponse()

                    if (response.isSuccessful) {
                        val hasil = response.body()
                        val snapToken = hasil?.get("snap_token")?.toString()
                        kodeTransaksiSaatIni = hasil?.get("transaksi_id")?.toString()

                        if (!snapToken.isNullOrEmpty()) {
                            _aksi.value = Aksi.BukaMidtrans(snapToken)
                            // Tombol TIDAK diaktifkan kembali di sini: UI Midtrans
                            // sedang terbuka di atas layar ini. Status dikembalikan
                            // oleh selesaiMemproses() saat Midtrans menutup.
                            return@launch
                        }
                        _pesan.value = "Gagal mendapat token pembayaran"
                    } else {
                        _pesan.value = "Gagal: ${response.code()}"
                    }
                } else {
                    val response = ApiClient.instance
                        .checkoutPoin("Bearer $token", body)
                        .awaitResponse()

                    if (response.isSuccessful) {
                        val kode = response.body()?.get("transaksi_id")?.toString()
                            ?: "TRX-${System.currentTimeMillis()}"
                        _pesan.value = "Pembayaran poin berhasil!"
                        _aksi.value = Aksi.KeHalamanSukses(kode)
                        return@launch
                    }
                    _pesan.value = "Gagal: ${response.errorBody()?.string() ?: "Gagal"}"
                }
            } catch (e: Exception) {
                _pesan.value = "Error: ${e.message ?: "tidak diketahui"}"
            }

            _sedangMemproses.value = false
        }
    }

    /** Dipanggil Activity setelah UI Midtrans ditutup tanpa keberhasilan. */
    fun selesaiMemproses() {
        _sedangMemproses.value = false
    }

    /** Hasil dari UI Midtrans; pemetaan status dipertahankan persis dari kode lama. */
    fun hasilMidtrans(status: String?, message: String?, transactionId: String?) {
        val trxId = kodeTransaksiSaatIni ?: transactionId ?: "-"

        if (status == null) {
            // User menekan back hardware tanpa memilih apapun.
            teruskanKeDetail(trxId)
            return
        }

        when (status) {
            "success", "settlement", "capture" -> {
                _pesan.value = "Pembayaran Berhasil!"
                _aksi.value = Aksi.KeHalamanSukses(trxId)
            }

            "pending", "canceled" -> {
                _pesan.value = "Silakan selesaikan pembayaran Anda."
                teruskanKeDetail(trxId)
            }

            "failed", "deny", "expire" -> {
                _pesan.value = "Pembayaran Gagal: ${message ?: "-"}"
                selesaiMemproses()
            }

            else -> selesaiMemproses()
        }
    }

    private fun teruskanKeDetail(trxId: String) {
        if (trxId != "-") {
            _aksi.value = Aksi.KeDetailTransaksi(trxId)
        } else {
            selesaiMemproses()
        }
    }

    /** Data transaksi kosong — layar tidak punya apa pun untuk ditampilkan. */
    fun tutupKarenaKosong() {
        _pesan.value = "Data transaksi kosong"
        _aksi.value = Aksi.Tutup
    }
}
