package com.example.foodlink_mobile.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Transaksi
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.awaitResponse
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
    val poin: Int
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
 * tab. Data diambil SEKALI dan disimpan di StateFlow. Berpindah tab sekarang hanya
 * membaca state yang sudah ada — nol inflate, nol request jaringan, posisi scroll
 * dipertahankan oleh Compose.
 */
class DashboardViewModel(app: Application) : AndroidViewModel(app) {

    private val session = SessionManager(app.applicationContext)

    private val _profil = MutableStateFlow(
        ProfilData(
            nama = session.getNama() ?: "Pengguna",
            email = session.getEmail() ?: "-",
            poin = session.getPoin()
        )
    )
    val profil: StateFlow<ProfilData> = _profil.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    private val _sesiHabis = MutableStateFlow(false)
    val sesiHabis: StateFlow<Boolean> = _sesiHabis.asStateFlow()

    private val _riwayat = MutableStateFlow<UiState<List<Transaksi>>>(UiState.Loading)
    val riwayat: StateFlow<UiState<List<Transaksi>>> = _riwayat.asStateFlow()

    /** Menandai riwayat sudah pernah dimuat, supaya tidak di-fetch tiap buka tab. */
    private var riwayatSudahDimuat = false

    fun refreshProfil() {
        val token = session.getToken()
        if (token.isNullOrEmpty()) {
            _isRefreshing.value = false
            return
        }

        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                val response = ApiClient.instance.getProfile("Bearer $token").awaitResponse()

                if (response.isSuccessful) {
                    val user = response.body()?.user
                    if (user == null) {
                        _pesan.value = "Data user kosong dari server"
                    } else {
                        session.saveSession(
                            token = response.body()?.token ?: token,
                            nama = user.namaLengkap,
                            email = user.email,
                            poin = user.poin,
                            gender = user.jenisKelamin ?: "-",
                            phone = user.nomorTelepon ?: "-"
                        )
                        _profil.value = ProfilData(user.namaLengkap, user.email, user.poin)
                        _pesan.value = "Saldo poin diperbarui"
                    }
                } else if (response.code() == 401) {
                    session.logout()
                    _sesiHabis.value = true
                } else {
                    _pesan.value = "Gagal memuat: ${response.code()}"
                }
            } catch (e: Exception) {
                _pesan.value = "Koneksi error: ${e.message}"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    /**
     * @param paksa true saat user menarik untuk refresh. Default false berarti
     *   membuka kembali tab Riwayat TIDAK memicu request baru — data yang sudah
     *   ada langsung ditampilkan.
     */
    fun muatRiwayat(paksa: Boolean = false) {
        if (riwayatSudahDimuat && !paksa) return

        val token = session.getToken()
        if (token.isNullOrEmpty()) {
            _riwayat.value = UiState.Error("Sesi tidak ditemukan, silakan login ulang")
            return
        }

        viewModelScope.launch {
            // Saat refresh manual, jangan kembali ke skeleton — data lama tetap
            // terlihat sampai data baru siap. Layar yang berkedip ke kosong lalu
            // terisi lagi terbaca sebagai kesalahan, bukan pembaruan.
            if (!riwayatSudahDimuat) _riwayat.value = UiState.Loading

            try {
                val response = ApiClient.instance.getHistory("Bearer $token").awaitResponse()

                if (response.isSuccessful) {
                    val list = response.body()?.data ?: emptyList()
                    _riwayat.value = if (list.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(list)
                    }
                    riwayatSudahDimuat = true
                } else if (response.code() == 401) {
                    session.logout()
                    _sesiHabis.value = true
                } else {
                    _riwayat.value = UiState.Error("Gagal memuat riwayat (${response.code()})")
                }
            } catch (e: Exception) {
                _riwayat.value = UiState.Error(e.message ?: "Koneksi bermasalah")
            }
        }
    }

    fun pesanDitampilkan() {
        _pesan.value = null
    }

    fun logout() {
        session.logout()
        _sesiHabis.value = true
    }
}
