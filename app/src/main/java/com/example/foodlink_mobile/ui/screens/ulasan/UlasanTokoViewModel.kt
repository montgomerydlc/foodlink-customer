package com.example.foodlink_mobile.ui.screens.ulasan

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Halaman
import com.example.foodlink_mobile.data.UlasanToko
import com.example.foodlink_mobile.data.UlasanTokoResponse
import com.example.foodlink_mobile.ui.components.DaftarBerhalaman
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Rata-rata dan daftar ulasan sebuah toko. */
class UlasanTokoViewModel(app: Application) : AndroidViewModel(app) {

    private val api = ApiClient.instance
    private val session = SessionManager(app.applicationContext)
    private var mitraId = 0

    private val _ringkasan = MutableStateFlow<UlasanTokoResponse?>(null)
    val ringkasan: StateFlow<UlasanTokoResponse?> = _ringkasan.asStateFlow()

    val ulasan = DaftarBerhalaman(viewModelScope, UlasanToko::id, ::ambilHalaman)

    fun mulai(mitraId: Int) {
        if (this.mitraId == mitraId) return
        this.mitraId = mitraId
        ulasan.muat()
    }

    private suspend fun ambilHalaman(halaman: Int): Resource<Halaman<UlasanToko>> =
        when (val hasil = api.getUlasanToko(session.bearer(), mitraId, halaman).ambil()) {
            is Resource.Success -> {
                _ringkasan.value = hasil.data
                Resource.Success(hasil.data.ulasan ?: Halaman(emptyList(), 1, 1, 0))
            }

            is Resource.Error -> hasil
        }
}
