package com.example.foodlink_mobile.ui.screens.produk

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Halaman
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.data.UlasanToko
import com.example.foodlink_mobile.data.UlasanTokoResponse
import com.example.foodlink_mobile.ui.components.DaftarBerhalaman
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Produk yang sedang dibuka pembeli, beserta ulasannya. Dipakai di halaman toko dan di katalog. */
class ProdukDetailViewModel(app: Application) : AndroidViewModel(app) {

    /** Satu produk yang dibuka. Setiap produk punya daftar ulasannya sendiri. */
    class Buka(
        val produk: StateFlow<Produk>,
        val ringkasan: StateFlow<UlasanTokoResponse?>,
        val ulasan: DaftarBerhalaman<UlasanToko>
    )

    private val api = ApiClient.instance

    private val _terbuka = MutableStateFlow<Buka?>(null)

    /** null selama tidak ada produk yang dibuka. */
    val terbuka: StateFlow<Buka?> = _terbuka.asStateFlow()

    fun buka(dariDaftar: Produk) {
        // Isi dari daftar langsung tampil, lalu disamakan dengan server.
        val produk = MutableStateFlow(dariDaftar)
        val ringkasan = MutableStateFlow<UlasanTokoResponse?>(null)
        val ulasan = DaftarBerhalaman(viewModelScope, UlasanToko::id) { halaman ->
            ambilUlasan(dariDaftar.produkId, halaman) { ringkasan.value = it }
        }

        _terbuka.value = Buka(produk, ringkasan, ulasan)
        ulasan.muat()

        viewModelScope.launch {
            when (val hasil = api.getProduk(dariDaftar.produkId).ambil()) {
                is Resource.Success -> produk.value = hasil.data
                // 404: sejak daftarnya dimuat, produknya habis, ditarik, atau kedaluwarsa.
                is Resource.Error -> if (hasil.code == 404) produk.value = dariDaftar.copy(stok = 0)
            }
        }
    }

    fun tutup() {
        _terbuka.value = null
    }

    private suspend fun ambilUlasan(
        produkId: Int,
        halaman: Int,
        saatRingkasan: (UlasanTokoResponse) -> Unit
    ): Resource<Halaman<UlasanToko>> = when (val hasil = api.getUlasanProduk(produkId, halaman).ambil()) {
        is Resource.Success -> {
            saatRingkasan(hasil.data)
            Resource.Success(hasil.data.ulasan ?: Halaman(emptyList(), 1, 1, 0))
        }

        is Resource.Error -> hasil
    }
}
