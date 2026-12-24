package com.example.foodlink_mobile.ui.screens.katalog

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.keUiState
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _state = MutableStateFlow<UiState<List<Produk>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Produk>>> = _state.asStateFlow()

    private var tipe: KatalogTipe = KatalogTipe.FlashSale
    private var sudahDimuat = false

    fun muat(tipe: KatalogTipe, paksa: Boolean = false) {
        this.tipe = tipe
        if (sudahDimuat && !paksa) return

        _state.value = UiState.Loading

        viewModelScope.launch {
            val permintaan = when (tipe) {
                KatalogTipe.FlashSale -> api.getFlashSaleProduk()
                KatalogTipe.Donasi -> api.getDonationData()
            }
            _state.value = permintaan.ambil().keUiState()
            sudahDimuat = _state.value !is UiState.Error
        }
    }

    fun muatUlang() = muat(tipe, paksa = true)
}
