package com.example.foodlink_mobile.ui.screens.katalog

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.keUiState
import com.example.foodlink_mobile.utils.LokasiPembeli
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.ambil
import com.example.foodlink_mobile.utils.terdekatDulu
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Sumber data katalog: Flash Sale atau Donasi. */
enum class KatalogTipe { FlashSale, Donasi }

/**
 * Satu ViewModel untuk Flash Sale DAN Donasi.
 *
 * FlashSaleActivity dan DonationProductActivity punya kode yang praktis identik —
 * beda endpoint saja. Begitu pula FlashSaleAdapter dan DonationProductAdapter yang
 * berbeda hanya pada nama layout. Menyatukannya berarti perbaikan performa apapun
 * berlaku untuk keduanya sekaligus, dan tidak ada lagi risiko satu layar diperbaiki
 * sementara kembarannya tertinggal.
 */
class KatalogViewModel(app: Application) : AndroidViewModel(app) {

    private val api = ApiClient.instance

    /** null selama daftarnya sedang dimuat. */
    private val jawaban = MutableStateFlow<Resource<List<Produk>>?>(null)

    /** Produk dari toko terdekat tampil lebih dulu begitu posisi pembeli diketahui. */
    val state: StateFlow<UiState<List<Produk>>> =
        combine(jawaban, LokasiPembeli.titik) { jawaban, pembeli ->
            when (jawaban) {
                null -> UiState.Loading
                is Resource.Error -> UiState.Error(jawaban.message)
                is Resource.Success -> Resource.Success(jawaban.data.terdekatDulu(pembeli)).keUiState()
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    private var tipe: KatalogTipe = KatalogTipe.FlashSale

    fun muat(tipe: KatalogTipe, paksa: Boolean = false) {
        this.tipe = tipe
        if (jawaban.value is Resource.Success && !paksa) return

        jawaban.value = null
        viewModelScope.launch {
            val permintaan = when (tipe) {
                KatalogTipe.FlashSale -> api.getFlashSaleProduk()
                KatalogTipe.Donasi -> api.getDonationData()
            }
            jawaban.value = permintaan.ambil()
        }
    }

    fun muatUlang() = muat(tipe, paksa = true)
}
