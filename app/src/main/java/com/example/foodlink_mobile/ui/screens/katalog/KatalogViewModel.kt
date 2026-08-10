package com.example.foodlink_mobile.ui.screens.katalog

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.utils.awaitResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.Call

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

    private val _state = MutableStateFlow<UiState<List<Produk>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Produk>>> = _state.asStateFlow()

    private var tipe: KatalogTipe = KatalogTipe.FlashSale
    private var sudahDimuat = false

    fun muat(tipe: KatalogTipe, paksa: Boolean = false) {
        this.tipe = tipe
        if (sudahDimuat && !paksa) return

        _state.value = UiState.Loading

        viewModelScope.launch {
            try {
                val call: Call<List<Produk>> = when (tipe) {
                    KatalogTipe.FlashSale -> ApiClient.instance.getFlashSaleProduk()
                    KatalogTipe.Donasi -> ApiClient.instance.getDonationData()
                }

                // awaitResponse membatalkan request HTTP kalau layar ditutup
                // sebelum respons datang. Dengan enqueue biasa, callback tetap
                // berjalan dan menyentuh view dari Activity yang sudah mati.
                val response = call.awaitResponse()

                if (response.isSuccessful) {
                    val list = response.body().orEmpty()
                    sudahDimuat = true
                    _state.value = if (list.isEmpty()) UiState.Empty else UiState.Success(list)
                } else {
                    _state.value = UiState.Error("Gagal memuat data: ${response.code()}")
                }
            } catch (e: Exception) {
                _state.value = UiState.Error("Error: ${e.message ?: "koneksi bermasalah"}")
            }
        }
    }

    fun muatUlang() = muat(tipe, paksa = true)
}
