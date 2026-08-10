package com.example.foodlink_mobile.ui.screens.shoplist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Mitra
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.awaitResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * State layar Daftar Toko, termasuk pencarian.
 *
 * FITUR YANG DULU MATI, SEKARANG HIDUP:
 * `etSearchShop` sudah ada di activity_shop_list.xml dan di-findViewById di
 * ShopListActivity.kt:45 — tapi tidak pernah diberi listener apapun. User bisa
 * mengetik dan tidak terjadi apa-apa. Sekarang kueri difilter di sisi klien
 * terhadap nama dan alamat toko.
 *
 * Filter dilakukan lokal karena API getMitra tidak menerima parameter pencarian;
 * menambahkannya butuh perubahan backend, jadi di luar cakupan pekerjaan ini.
 */
class ShopListViewModel(app: Application) : AndroidViewModel(app) {

    private val session = SessionManager(app.applicationContext)

    private val semuaMitra = MutableStateFlow<List<Mitra>>(emptyList())

    private val _state = MutableStateFlow<UiState<List<Mitra>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Mitra>>> = _state.asStateFlow()

    private val _kueri = MutableStateFlow("")
    val kueri: StateFlow<String> = _kueri.asStateFlow()

    private var sudahDimuat = false

    fun muat(paksa: Boolean = false) {
        if (sudahDimuat && !paksa) return

        val token = session.getToken()
        if (token == null) {
            _state.value = UiState.Error("Silakan login kembali")
            return
        }

        _state.value = UiState.Loading

        viewModelScope.launch {
            try {
                val response = ApiClient.instance.getMitra("Bearer $token").awaitResponse()

                if (response.isSuccessful) {
                    val list = response.body().orEmpty()
                    semuaMitra.value = list
                    sudahDimuat = true
                    terapkanFilter()
                } else {
                    _state.value = UiState.Error(
                        "Gagal: ${response.code()} - ${response.message()}"
                    )
                }
            } catch (e: Exception) {
                _state.value = UiState.Error("Koneksi error: ${e.message ?: "tidak diketahui"}")
            }
        }
    }

    fun cari(teks: String) {
        _kueri.value = teks
        if (sudahDimuat) terapkanFilter()
    }

    private fun terapkanFilter() {
        val q = _kueri.value.trim()
        val hasil = if (q.isEmpty()) {
            semuaMitra.value
        } else {
            semuaMitra.value.filter {
                it.nama.contains(q, ignoreCase = true) ||
                    it.alamat.contains(q, ignoreCase = true)
            }
        }

        _state.value = when {
            hasil.isNotEmpty() -> UiState.Success(hasil)
            q.isNotEmpty() -> UiState.Error("Tidak ada toko yang cocok dengan \"$q\"")
            else -> UiState.Empty
        }
    }
}
