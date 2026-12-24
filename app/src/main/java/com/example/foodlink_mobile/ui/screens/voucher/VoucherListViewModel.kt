package com.example.foodlink_mobile.ui.screens.voucher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.VoucherModel
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.keUiState
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Daftar voucher, milik semua toko atau satu toko saja. */
class VoucherListViewModel(app: Application) : AndroidViewModel(app) {

    private val api = ApiClient.instance
    private val session = SessionManager(app)

    private val _state = MutableStateFlow<UiState<List<VoucherModel>>>(UiState.Loading)
    val state: StateFlow<UiState<List<VoucherModel>>> = _state.asStateFlow()

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    /** null = semua voucher; nilai = voucher milik satu mitra (dipakai dari PaymentActivity). */
    private var mitraId: Int? = null
    private var sudahDimuat = false

    fun muat(mitraId: Int?, paksa: Boolean = false) {
        // Tanpa penjaga ini, muat() akan berjalan ulang setiap kali Activity
        // dikomposisi ulang (mis. rotasi layar) dan daftar berkedip ke skeleton
        // walaupun datanya sudah ada.
        if (sudahDimuat && !paksa && this.mitraId == mitraId) return

        this.mitraId = mitraId
        sudahDimuat = true

        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = when (val hasil = api.getVouchers(session.bearer(), mitraId).ambil()) {
                is Resource.Success -> Resource.Success(hasil.data.data.orEmpty()).keUiState()
                is Resource.Error -> UiState.Error(hasil.message)
            }
        }
    }

    fun muatUlang() = muat(mitraId, paksa = true)

    fun tampilkanPesan(teks: String) {
        _pesan.value = teks
    }

    fun pesanDitampilkan() {
        _pesan.value = null
    }
}
