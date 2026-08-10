package com.example.foodlink_mobile.ui.screens.shopdetail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.awaitResponse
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

    private val _produk = MutableStateFlow<UiState<List<Produk>>>(UiState.Loading)
    val produk: StateFlow<UiState<List<Produk>>> = _produk.asStateFlow()

    /** produkId -> jumlah dipesan. Hanya berisi item dengan jumlah > 0. */
    private val _qty = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val qty: StateFlow<Map<Int, Int>> = _qty.asStateFlow()

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    private var mitraId: Int = 0
    private var sudahDimuat = false

    /** Dipakai tombol "Coba lagi" untuk memuat ulang tanpa perlu tahu id-nya. */
    val mitraIdSaatIni: Int get() = mitraId

    fun muatUlang() = muat(mitraId, paksa = true)

    fun muat(mitraId: Int, paksa: Boolean = false) {
        this.mitraId = mitraId

        if (mitraId == 0) {
            _produk.value = UiState.Error("ID Toko tidak valid")
            return
        }
        if (sudahDimuat && !paksa) return

        val token = session.getToken()
        if (token == null) {
            _produk.value = UiState.Error("Sesi habis, silakan login kembali")
            return
        }

        _produk.value = UiState.Loading

        viewModelScope.launch {
            try {
                val response = ApiClient.instance
                    .getProdukByMitra("Bearer $token", mitraId)
                    .awaitResponse()

                if (response.isSuccessful) {
                    val list = response.body().orEmpty()
                    sudahDimuat = true
                    _produk.value = if (list.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(list)
                    }
                } else {
                    _produk.value = UiState.Error("Gagal memuat: ${response.code()}")
                }
            } catch (e: Exception) {
                _produk.value = UiState.Error("Error koneksi: ${e.message ?: "tidak diketahui"}")
            }
        }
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

    fun qtyDari(produk: Produk): Int = _qty.value[produk.produkId] ?: 0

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

    fun totalItem(): Int = _qty.value.values.sum()

    fun totalHarga(): Int = isiKeranjang().sumOf { (p, j) -> p.hargaDiskon * j }
}
