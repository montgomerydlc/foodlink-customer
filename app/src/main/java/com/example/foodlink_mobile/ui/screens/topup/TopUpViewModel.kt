package com.example.foodlink_mobile.ui.screens.topup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.MutasiPoin
import com.example.foodlink_mobile.data.TagihanMidtrans
import com.example.foodlink_mobile.data.TopUp
import com.example.foodlink_mobile.data.TopUpRequest
import com.example.foodlink_mobile.ui.components.DaftarBerhalaman
import com.example.foodlink_mobile.utils.Formatters
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Menambah Foodlink Points lewat Midtrans, beserta riwayatnya. */
class TopUpViewModel(app: Application) : AndroidViewModel(app) {

    data class Form(val jumlah: String = "", val galat: String? = null) {
        val nilai: Int get() = jumlah.toIntOrNull() ?: 0
    }

    private val api = ApiClient.instance
    private val session = SessionManager(app.applicationContext)

    private val _poin = MutableStateFlow(session.getPoin())
    val poin: StateFlow<Int> = _poin.asStateFlow()

    private val _form = MutableStateFlow(Form())
    val form: StateFlow<Form> = _form.asStateFlow()

    private val _sedangProses = MutableStateFlow(false)
    val sedangProses: StateFlow<Boolean> = _sedangProses.asStateFlow()

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    /** Halaman bayar yang harus dibuka Activity. */
    private val _tagihan = MutableStateFlow<TagihanMidtrans?>(null)
    val tagihan: StateFlow<TagihanMidtrans?> = _tagihan.asStateFlow()

    val topUp = DaftarBerhalaman(viewModelScope, TopUp::id) { halaman ->
        api.getTopUp(session.bearer(), halaman).ambil()
    }
    val mutasi = DaftarBerhalaman(viewModelScope, MutasiPoin::id) { halaman ->
        api.getMutasiPoin(session.bearer(), halaman).ambil()
    }

    /** Top up yang halaman bayarnya terakhir dibuka. Statusnya ditanyakan begitu pengguna kembali. */
    private var sedangDibayar: String? = null

    fun saatTampil() {
        val id = sedangDibayar
        if (id != null) periksa(id, otomatis = true) else muatUlang()
    }

    fun muatUlang() {
        topUp.muat()
        mutasi.muat()
        viewModelScope.launch {
            val hasil = api.getProfile(session.bearer()).ambil()
            (hasil as? Resource.Success)?.data?.user?.let {
                session.perbarui(it)
                _poin.value = it.poin
            }
        }
    }

    fun ubahJumlah(nilai: String) {
        // Tujuh angka lebih dari cukup untuk batas maksimal, dan tidak bisa melampaui Int.
        _form.value = Form(jumlah = nilai.filter(Char::isDigit).trimStart('0').take(9))
    }

    fun buat() {
        if (_sedangProses.value) return

        val form = _form.value
        val galat = when {
            form.nilai < MINIMAL -> "Top up minimal ${Formatters.rupiah(MINIMAL)}"
            form.nilai > MAKSIMAL -> "Top up maksimal ${Formatters.rupiah(MAKSIMAL)}"
            else -> null
        }
        if (galat != null) {
            _form.value = form.copy(galat = galat)
            return
        }

        _sedangProses.value = true
        viewModelScope.launch {
            when (val hasil = api.buatTopUp(session.bearer(), TopUpRequest(form.nilai)).ambil()) {
                is Resource.Success -> {
                    _form.value = Form()
                    bayar(hasil.data)
                }

                is Resource.Error -> _pesan.value = hasil.message
            }
            _sedangProses.value = false
        }
    }

    /** Membuka halaman bayar, untuk top up baru maupun yang belum selesai dibayar. */
    fun bayar(topUp: TopUp) {
        sedangDibayar = topUp.id
        val tagihan = topUp.tagihan
        if (tagihan == null) periksa(topUp.id, otomatis = false) else _tagihan.value = tagihan
    }

    fun tagihanDibuka(berhasil: Boolean) {
        _tagihan.value = null
        if (!berhasil) _pesan.value = "Halaman pembayaran tidak bisa dibuka."
    }

    fun cekStatus(topUp: TopUp) = periksa(topUp.id, otomatis = false)

    private fun periksa(id: String, otomatis: Boolean) {
        viewModelScope.launch {
            when (val hasil = api.cekTopUp(session.bearer(), id).ambil()) {
                is Resource.Success -> {
                    val data = hasil.data
                    data.poinSekarang?.let { _poin.value = it }
                    when {
                        data.berhasil ->
                            _pesan.value = "Top up berhasil. ${Formatters.number(data.poinDidapat)} poin sudah masuk."
                        !data.menunggu -> _pesan.value = "Top up ini gagal atau sudah kedaluwarsa."
                        !otomatis -> _pesan.value = "Pembayaran belum kami terima."
                    }
                    if (!data.menunggu) sedangDibayar = null
                }

                is Resource.Error -> if (!otomatis) _pesan.value = hasil.message
            }
            topUp.muat()
            mutasi.muat()
        }
    }

    fun pesanDitampilkan() {
        _pesan.value = null
    }

    companion object {
        // Sama dengan config/foodlink.php di server.
        const val MINIMAL = 10_000
        const val MAKSIMAL = 10_000_000
    }
}
