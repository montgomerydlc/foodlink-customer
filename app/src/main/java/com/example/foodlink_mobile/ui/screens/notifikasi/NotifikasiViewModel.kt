package com.example.foodlink_mobile.ui.screens.notifikasi

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.data.Siaran
import com.example.foodlink_mobile.notifikasi.CatatanNotifikasi
import com.example.foodlink_mobile.notifikasi.Notifikasi
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.keUiState
import com.example.foodlink_mobile.utils.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Notifikasi 30 hari terakhir, dibuka dari lonceng di beranda atau dari panel notifikasi. */
class NotifikasiViewModel(app: Application) : AndroidViewModel(app) {

    private val catatan = CatatanNotifikasi(app)

    private val _state = MutableStateFlow<UiState<List<Siaran>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Siaran>>> = _state.asStateFlow()

    /** Yang belum dibaca saat halaman ini dibuka. Tetap ditandai sampai halamannya ditutup. */
    private val _baru = MutableStateFlow<Set<Int>>(emptySet())
    val baru: StateFlow<Set<Int>> = _baru.asStateFlow()

    init {
        muat()
    }

    fun muat() {
        if (_state.value !is UiState.Success) _state.value = UiState.Loading

        viewModelScope.launch {
            val hasil = Notifikasi.periksa(getApplication(), munculkan = false)
            if (hasil is Resource.Success) {
                _baru.value += catatan.belumDibaca(hasil.data)
                catatan.tandaiDibaca(hasil.data)
            }
            _state.value = hasil.keUiState()
        }
    }
}
