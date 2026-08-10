package com.example.foodlink_mobile.ui.screens.voucher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.VoucherModel
import com.example.foodlink_mobile.repository.VoucherRepository
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel daftar voucher.
 *
 * KENAPA TIDAK MEMAKAI VoucherViewModel YANG SUDAH ADA:
 * VoucherViewModel memancarkan Resource<VoucherResponse> — pembungkus respons HTTP,
 * bukan status layar. Akibatnya VoucherActivity harus membongkar sendiri
 * `resource.data.data ?: emptyList()` lalu memutuskan kosong/tidak, dan logika itu
 * bercampur dengan penataan visibility view (VoucherActivity.kt:103-113).
 *
 * Di sini pemetaan itu terjadi sekali di ViewModel dan layar hanya menerima UiState
 * yang sudah final. VoucherViewModel lama TIDAK dihapus karena masih memegang
 * cekVoucher() yang dipakai alur pembayaran — mengubahnya berisiko tanpa manfaat.
 *
 * Repository-nya dipakai ulang apa adanya, jadi penanganan error dan pesan dari
 * server tetap sama persis.
 */
class VoucherListViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = VoucherRepository(ApiClient.instance)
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

        val token = session.getToken()
        if (token == null) {
            _state.value = UiState.Error("Sesi berakhir, silakan login kembali")
            return
        }

        viewModelScope.launch {
            _state.value = UiState.Loading

            _state.value = when (val hasil = repository.getVouchers(token, mitraId)) {
                is Resource.Success -> {
                    val data = hasil.data.data ?: emptyList()
                    if (data.isEmpty()) UiState.Empty else UiState.Success(data)
                }

                is Resource.Error -> UiState.Error(hasil.message)

                Resource.Loading -> UiState.Loading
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
