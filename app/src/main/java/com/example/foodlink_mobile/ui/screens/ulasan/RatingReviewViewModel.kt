package com.example.foodlink_mobile.ui.screens.ulasan

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Transaksi
import com.example.foodlink_mobile.data.UlasanRequest
import com.example.foodlink_mobile.ui.components.DaftarBerhalaman
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Mengulas satu pesanan yang sudah diambil. */
class RatingReviewViewModel(app: Application) : AndroidViewModel(app) {

    data class Form(
        val rating: Int = 0,
        val komentar: String = "",
        val galatRating: String? = null
    )

    private val api = ApiClient.instance
    private val session = SessionManager(app.applicationContext)

    private val _form = MutableStateFlow(Form())
    val form: StateFlow<Form> = _form.asStateFlow()

    private val _sedangKirim = MutableStateFlow(false)
    val sedangKirim: StateFlow<Boolean> = _sedangKirim.asStateFlow()

    private val _galat = MutableStateFlow<String?>(null)
    val galat: StateFlow<String?> = _galat.asStateFlow()

    /** Ucapan dari server setelah ulasannya tersimpan. */
    private val _terkirim = MutableStateFlow<String?>(null)
    val terkirim: StateFlow<String?> = _terkirim.asStateFlow()

    fun ubahRating(nilai: Int) {
        _form.value = _form.value.copy(rating = nilai, galatRating = null)
        _galat.value = null
    }

    fun ubahKomentar(nilai: String) {
        _form.value = _form.value.copy(komentar = nilai.take(MAKS_KOMENTAR))
        _galat.value = null
    }

    fun kirim(kodeTransaksi: String) {
        if (_sedangKirim.value) return

        val form = _form.value
        if (form.rating == 0) {
            _form.value = form.copy(galatRating = "Mohon berikan rating bintang terlebih dahulu")
            return
        }

        _sedangKirim.value = true
        _galat.value = null
        viewModelScope.launch {
            val ulasan = UlasanRequest(form.rating, form.komentar.trim().ifEmpty { null })
            when (val hasil = api.kirimUlasan(session.bearer(), kodeTransaksi, ulasan).ambil()) {
                is Resource.Success ->
                    _terkirim.value = hasil.data.message ?: "Terima kasih, ulasan Anda sudah tersimpan."

                is Resource.Error -> _galat.value = hasil.message
            }
            _sedangKirim.value = false
        }
    }

    private companion object {
        const val MAKS_KOMENTAR = 1000
    }
}

/** Pesanan yang sudah diambil tetapi belum diulas. */
class BelumDiulasViewModel(app: Application) : AndroidViewModel(app) {

    private val api = ApiClient.instance
    private val session = SessionManager(app.applicationContext)

    val pesanan = DaftarBerhalaman(viewModelScope, Transaksi::kodeTransaksi) { halaman ->
        api.getHistory(session.bearer(), halaman, belumDiulas = 1).ambil()
    }

    init {
        pesanan.muat()
    }
}
