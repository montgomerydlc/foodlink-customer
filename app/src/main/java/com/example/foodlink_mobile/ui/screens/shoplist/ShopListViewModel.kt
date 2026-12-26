package com.example.foodlink_mobile.ui.screens.shoplist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Mitra
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.utils.LokasiPembeli
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import com.example.foodlink_mobile.utils.terdekatDulu
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * State layar Daftar Toko, termasuk pencarian dan urutannya: yang terdekat dari pembeli tampil lebih
 * dulu begitu posisinya diketahui.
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
    private val api = ApiClient.instance

    /** null selama daftarnya sedang dimuat. */
    private val jawaban = MutableStateFlow<Resource<List<Mitra>>?>(null)

    private val _kueri = MutableStateFlow("")
    val kueri: StateFlow<String> = _kueri.asStateFlow()

    val state: StateFlow<UiState<List<Mitra>>> =
        combine(jawaban, _kueri, LokasiPembeli.titik) { jawaban, kueri, pembeli ->
            when (jawaban) {
                null -> UiState.Loading
                is Resource.Error -> UiState.Error(jawaban.message)
                is Resource.Success -> saring(jawaban.data.terdekatDulu(pembeli), kueri.trim())
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    fun muat(paksa: Boolean = false) {
        if (jawaban.value is Resource.Success && !paksa) return

        jawaban.value = null
        viewModelScope.launch { jawaban.value = api.getMitra(session.bearer()).ambil() }
    }

    fun cari(teks: String) {
        _kueri.value = teks
    }

    private fun saring(daftar: List<Mitra>, kueri: String): UiState<List<Mitra>> {
        val cocok = daftar.filter {
            kueri.isEmpty() || it.nama.contains(kueri, ignoreCase = true) ||
                it.alamat.orEmpty().contains(kueri, ignoreCase = true)
        }
        return when {
            cocok.isNotEmpty() -> UiState.Success(cocok)
            kueri.isNotEmpty() -> UiState.Error("Tidak ada toko yang cocok dengan \"$kueri\"")
            else -> UiState.Empty
        }
    }
}
