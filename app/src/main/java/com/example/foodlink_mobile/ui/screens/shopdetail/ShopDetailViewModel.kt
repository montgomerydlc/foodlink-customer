package com.example.foodlink_mobile.ui.screens.shopdetail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Mitra
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.keUiState
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * State layar Detail Toko: daftar produk + isi keranjang.
 *
 * KENAPA KERANJANG PINDAH KE ViewModel:
 * Di ShopDetailActivity lama, cartMap dan qtyMap adalah field Activity, DAN qty
 * per-item juga disimpan lagi di dalam ProdukAdapter (`private val quantities`).
 * Dua sumber kebenaran untuk data yang sama. Kalau adapter dibuat ulang (dan itu
 * terjadi setiap kali produk dimuat ulang), `quantities` kembali kosong sementara
 * cartMap di Activity masih terisi — tombol kembali menampilkan "Tambah" padahal
 * barangnya masih di keranjang. Sekarang hanya ada SATU sumber: qty di sini.
 *
 * Bonus: rotasi layar tidak lagi mengosongkan keranjang.
 */
class ShopDetailViewModel(app: Application) : AndroidViewModel(app) {

    private val session = SessionManager(app.applicationContext)
    private val api = ApiClient.instance

    /** null selama dimuat. */
    private val _toko = MutableStateFlow<Resource<Mitra>?>(null)
    val toko: StateFlow<Resource<Mitra>?> = _toko.asStateFlow()

    private val _produk = MutableStateFlow<UiState<List<Produk>>>(UiState.Loading)
    val produk: StateFlow<UiState<List<Produk>>> = _produk.asStateFlow()

    /** produkId -> jumlah dipesan. Hanya berisi item dengan jumlah > 0. */
    private val _qty = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val qty: StateFlow<Map<Int, Int>> = _qty.asStateFlow()

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    private var mitraId: Int = 0
    private var sudahDimuat = false

    /** Produk yang dipilih pembeli di katalog. Masuk keranjang begitu daftarnya datang. */
    private var titipan: Int? = null

    fun titip(produkId: Int) {
        titipan = produkId
    }

    fun muatUlang() = muat(mitraId, paksa = true)

    fun muat(mitraId: Int, paksa: Boolean = false) {
        this.mitraId = mitraId

        if (mitraId == 0) {
            _produk.value = UiState.Error("ID Toko tidak valid")
            return
        }
        if (sudahDimuat && !paksa) return

        // Daftar yang sudah tampil dibiarkan sampai yang baru datang.
        val sudahAda = _produk.value is UiState.Success
        if (!sudahAda) _produk.value = UiState.Loading
        if (_toko.value is Resource.Error) _toko.value = null

        viewModelScope.launch {
            val hasil = api.getDetailMitra(session.bearer(), mitraId).ambil()
            if (hasil is Resource.Success || _toko.value !is Resource.Success) _toko.value = hasil
        }

        viewModelScope.launch {
            val hasil = api.getProdukByMitra(session.bearer(), mitraId).ambil()
            if (hasil is Resource.Error && sudahAda) {
                _pesan.value = hasil.message
                return@launch
            }
            _produk.value = hasil.keUiState()
            if (hasil is Resource.Success) {
                sudahDimuat = true
                sesuaikanKeranjang(hasil.data)
                masukkanTitipan(hasil.data)
            }
        }
    }

    /** Stok bisa berkurang sejak barangnya dimasukkan ke keranjang. */
    private fun sesuaikanKeranjang(terbaru: List<Produk>) {
        val stok = terbaru.associate { it.produkId to it.stok }
        val lama = _qty.value
        val baru = lama
            .mapValues { (id, jumlah) -> jumlah.coerceAtMost(stok[id] ?: 0) }
            .filterValues { it > 0 }

        if (baru != lama) {
            _qty.value = baru
            _pesan.value = "Keranjang disesuaikan dengan stok terbaru"
        }
    }

    private fun masukkanTitipan(terbaru: List<Produk>) {
        val produk = terbaru.find { it.produkId == titipan }
        titipan = null
        if (produk == null || produk.stok <= 0 || produk.produkId in _qty.value) return

        setQty(produk, 1)
        _pesan.value = "${produk.namaProduk} sudah masuk keranjang"
    }

    fun kosongkanKeranjang() {
        _qty.value = emptyMap()
    }

    /**
     * Menetapkan jumlah pesanan sebuah produk.
     *
     * Aturan dipertahankan persis dari ProdukAdapter + ShopDetailActivity lama:
     * jumlah 0 atau kurang berarti item dikeluarkan dari keranjang, dan jumlah
     * tidak pernah boleh melewati stok.
     */
    fun setQty(produk: Produk, jumlah: Int) {
        val dibatasi = jumlah.coerceIn(0, produk.stok)
        _qty.value = _qty.value.toMutableMap().apply {
            if (dibatasi > 0) put(produk.produkId, dibatasi) else remove(produk.produkId)
        }
    }

    fun tampilkanPesan(teks: String) { _pesan.value = teks }

    fun pesanDitampilkan() { _pesan.value = null }

    /** Produk yang ada di keranjang, beserta jumlahnya, urut sesuai daftar produk. */
    fun isiKeranjang(): List<Pair<Produk, Int>> {
        val list = (_produk.value as? UiState.Success)?.data ?: return emptyList()
        val qtyMap = _qty.value
        return list.mapNotNull { p ->
            val j = qtyMap[p.produkId] ?: return@mapNotNull null
            if (j > 0) p to j else null
        }
    }

    fun totalHarga(): Int = isiKeranjang().sumOf { (p, j) -> p.harga * j }
}
