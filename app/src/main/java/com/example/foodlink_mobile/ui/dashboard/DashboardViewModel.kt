package com.example.foodlink_mobile.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.api.keluar
import com.example.foodlink_mobile.data.Transaksi
import com.example.foodlink_mobile.ui.components.DaftarBerhalaman
import com.example.foodlink_mobile.ui.components.IsiDaftar
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Data untuk kartu profil/poin di Home.
 */
data class ProfilData(
    val nama: String,
    val email: String,
    val poin: Int,
    val foto: String? = null
)

/**
 * ViewModel bersama untuk ketiga tab dashboard.
 *
 * INI PERBAIKAN JANK TERBESAR DI APLIKASI.
 *
 * MASALAH LAMA (DashboardActivity.kt:61-76):
 *   navHome.setOnClickListener { loadFragment(HomeFragment()) }
 *   navHistory.setOnClickListener { loadFragment(HistoryFragment()) }
 *
 * Setiap tap membuat INSTANCE FRAGMENT BARU, lalu .replace() memusnahkan yang lama.
 * Akibatnya, setiap kali pindah tab:
 *   1. fragment_home.xml (375 baris, 22 ViewGroup bersarang) di-inflate ULANG dari
 *      nol. Inflate XML adalah operasi sinkron di main thread — layout sebesar ini
 *      memakan puluhan milidetik, jauh melewati anggaran 16ms per frame. Inilah
 *      sebabnya perpindahan tab terasa "nyangkut".
 *   2. Posisi scroll hilang, user kembali ke atas.
 *   3. API dipanggil ulang untuk data yang identik.
 *
 * SOLUSI: ViewModel ini terikat pada Activity, jadi hidupnya melampaui perpindahan
 * tab. Datanya disimpan di StateFlow, jadi berpindah tab langsung menampilkan yang
 * sudah ada dan menyamakannya dengan server di latar belakang — nol inflate, dan
 * posisi scroll dipertahankan oleh Compose.
 */
class DashboardViewModel(app: Application) : AndroidViewModel(app) {

    private val session = SessionManager(app.applicationContext)
    private val api = ApiClient.instance

    private val _profil = MutableStateFlow(profilTersimpan())
    val profil: StateFlow<ProfilData> = _profil.asStateFlow()

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    private val _sudahKeluar = MutableStateFlow(false)
    val sudahKeluar: StateFlow<Boolean> = _sudahKeluar.asStateFlow()

    private val riwayatPesanan = DaftarBerhalaman(viewModelScope, Transaksi::kodeTransaksi) { halaman ->
        api.getHistory(session.bearer(), halaman).ambil()
    }
    val riwayat: StateFlow<UiState<IsiDaftar<Transaksi>>> = riwayatPesanan.state
    val sedangMenyegarkanRiwayat: StateFlow<Boolean> = riwayatPesanan.sedangMenyegarkan

    private fun profilTersimpan() = ProfilData(
        nama = session.getNama(),
        email = session.getEmail(),
        poin = session.getPoin(),
        foto = session.getFoto()
    )

    /** Poin dan pesanan bisa berubah di layar lain, jadi keduanya disamakan setiap dashboard tampil. */
    fun saatTampil() {
        muatProfil()
        if (riwayatPesanan.sudahDimuat) riwayatPesanan.muat()
    }

    private fun muatProfil() {
        viewModelScope.launch {
            when (val hasil = api.getProfile(session.bearer()).ambil()) {
                is Resource.Success -> hasil.data.user?.let {
                    session.perbarui(it)
                    _profil.value = profilTersimpan()
                }

                is Resource.Error -> _pesan.value = hasil.message
            }
        }
    }

    /** Dipanggil setiap tab Riwayat dibuka. */
    fun muatRiwayat() = riwayatPesanan.muat()

    fun segarkanRiwayat() = riwayatPesanan.segarkan { _pesan.value = it }

    fun muatRiwayatLagi() = riwayatPesanan.muatLagi()

    fun pesanDitampilkan() {
        _pesan.value = null
    }

    fun logout() {
        session.keluar()
        _sudahKeluar.value = true
    }
}
