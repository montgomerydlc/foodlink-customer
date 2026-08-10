package com.example.foodlink_mobile.ui.screens.akun

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.awaitResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * State Pengaturan Akun + Edit Profil.
 *
 * KENAPA SATU ViewModel UNTUK DUA LAYAR:
 * Keduanya membaca sumber yang sama (SessionManager + /api/profile) dan menulis
 * ke sana juga. Dipisah, keduanya harus sepakat sendiri soal urutan simpan —
 * itulah yang membuat versi lama menampilkan data basi setelah profil diubah:
 * AccountSettingsActivity hanya membaca session di onCreate, sedangkan
 * EditProfileActivity menutup dirinya tanpa memberi tahu siapa pun.
 * Di sini Activity memanggil [segarkanDariSession] pada onResume, jadi data
 * yang baru disimpan langsung terlihat begitu layar edit ditutup.
 *
 * PERMUKAAN API TIDAK BERUBAH:
 * getProfile("Bearer $token") dan updateProfile(token, nama, gender, email,
 * phone, password, confirm) dipanggil dengan argumen persis sama seperti
 * sebelumnya, termasuk password null saat kolomnya dikosongkan.
 */
class AkunViewModel(app: Application) : AndroidViewModel(app) {

    /** Perintah satu kali ke Activity. */
    sealed interface Aksi {
        data object KeLogin : Aksi
        data class Tersimpan(val pesan: String) : Aksi
    }

    data class Profil(
        val nama: String = "",
        val email: String = "",
        val telepon: String = "-",
        val gender: String = "-",
        val poin: Int = 0
    )

    data class FormEdit(
        val nama: String = "",
        val email: String = "",
        val telepon: String = "",
        val gender: String = "",
        val password: String = "",
        val galatNama: String? = null,
        val galatEmail: String? = null,
        val galatTelepon: String? = null,
        val galatGender: String? = null
    )

    private val session = SessionManager(app.applicationContext)
    private val api = ApiClient.instance

    private val _profil = MutableStateFlow(bacaSession())
    val profil: StateFlow<Profil> = _profil.asStateFlow()

    private val _form = MutableStateFlow(formDariSession())
    val form: StateFlow<FormEdit> = _form.asStateFlow()

    private val _sedangSinkron = MutableStateFlow(false)
    val sedangSinkron: StateFlow<Boolean> = _sedangSinkron.asStateFlow()

    private val _sedangSimpan = MutableStateFlow(false)
    val sedangSimpan: StateFlow<Boolean> = _sedangSimpan.asStateFlow()

    private val _galat = MutableStateFlow<String?>(null)
    val galat: StateFlow<String?> = _galat.asStateFlow()

    private val _dialogKeluar = MutableStateFlow(false)
    val dialogKeluar: StateFlow<Boolean> = _dialogKeluar.asStateFlow()

    private val _aksi = MutableStateFlow<Aksi?>(null)
    val aksi: StateFlow<Aksi?> = _aksi.asStateFlow()

    private fun bacaSession() = Profil(
        nama = session.getNama(),
        email = session.getEmail(),
        telepon = session.getPhone(),
        gender = session.getGender(),
        poin = session.getPoin()
    )

    private fun formDariSession(): FormEdit {
        val p = bacaSession()
        return FormEdit(
            nama = p.nama,
            email = p.email,
            telepon = if (p.telepon == "-") "" else p.telepon,
            gender = if (p.gender == "-") "" else p.gender
        )
    }

    /** Dipanggil dari onResume supaya perubahan dari layar Edit langsung terlihat. */
    fun segarkanDariSession() {
        _profil.value = bacaSession()
    }

    // -------------------------------------------------------- SINKRON KE SERVER

    /**
     * Sinkronisasi data terbaru.
     *
     * Versi lama membuka LoadingDialog full-screen untuk ini — layar yang baru
     * dibuka langsung tertutup kotak abu-abu, padahal data dari session sudah
     * ada dan bisa ditampilkan sejak frame pertama. Sekarang data lokal tampil
     * lebih dulu dan sinkronisasi berjalan diam-diam di belakang; satu-satunya
     * penanda adalah indikator tipis di kepala layar.
     */
    fun sinkron() {
        if (_sedangSinkron.value) return
        val token = session.getToken() ?: return

        _sedangSinkron.value = true
        viewModelScope.launch {
            try {
                val response = api.getProfile("Bearer $token").awaitResponse()
                val user = response.body()?.user
                if (response.isSuccessful && user != null) {
                    session.saveSession(
                        token = token,
                        nama = user.namaLengkap,
                        email = user.email,
                        poin = user.poin,
                        gender = user.jenisKelamin ?: "-",
                        phone = user.nomorTelepon ?: "-"
                    )
                    _profil.value = bacaSession()
                    _form.value = formDariSession()
                }
            } catch (_: Exception) {
                // Diam saja: data session tetap tampil. Sinkronisasi latar yang
                // gagal bukan alasan untuk mengagetkan user dengan pesan galat.
            }
            _sedangSinkron.value = false
        }
    }

    // ------------------------------------------------------------- FORM EDIT

    fun ubahNama(nilai: String) {
        _form.value = _form.value.copy(nama = nilai, galatNama = null); _galat.value = null
    }

    fun ubahEmail(nilai: String) {
        _form.value = _form.value.copy(email = nilai, galatEmail = null); _galat.value = null
    }

    fun ubahTelepon(nilai: String) {
        _form.value = _form.value.copy(telepon = nilai, galatTelepon = null); _galat.value = null
    }

    fun ubahGender(nilai: String) {
        _form.value = _form.value.copy(gender = nilai, galatGender = null); _galat.value = null
    }

    fun ubahPassword(nilai: String) {
        _form.value = _form.value.copy(password = nilai); _galat.value = null
    }

    /**
     * Aturan validasi dipertahankan: semua wajib kecuali password.
     * Bedanya, pesan menempel di kolomnya masing-masing, bukan satu Toast
     * "Semua field kecuali password wajib diisi" yang tidak menunjuk apa-apa.
     */
    fun simpan() {
        if (_sedangSimpan.value) return

        val f = _form.value
        val nama = f.nama.trim()
        val email = f.email.trim()
        val telepon = f.telepon.trim()
        val gender = f.gender.trim()
        val password = f.password.trim()

        val hasil = f.copy(
            galatNama = if (nama.isEmpty()) "Nama wajib diisi" else null,
            galatEmail = if (email.isEmpty()) "Email wajib diisi" else null,
            galatTelepon = if (telepon.isEmpty()) "Nomor telepon wajib diisi" else null,
            galatGender = if (gender.isEmpty()) "Pilih jenis kelamin" else null
        )

        val adaGalat = listOfNotNull(
            hasil.galatNama, hasil.galatEmail, hasil.galatTelepon, hasil.galatGender
        ).isNotEmpty()

        if (adaGalat) {
            _form.value = hasil
            return
        }

        val token = "Bearer ${session.getToken()}"
        val passValue = password.ifEmpty { null }

        _sedangSimpan.value = true
        _galat.value = null

        viewModelScope.launch {
            try {
                val response = api
                    .updateProfile(token, nama, gender, email, telepon, passValue, passValue)
                    .awaitResponse()

                if (response.isSuccessful) {
                    val user = response.body()?.user
                    session.saveSession(
                        token = session.getToken() ?: "",
                        nama = user?.namaLengkap ?: nama,
                        email = user?.email ?: email,
                        poin = session.getPoin(),
                        gender = user?.jenisKelamin ?: gender,
                        phone = user?.nomorTelepon ?: telepon
                    )
                    _profil.value = bacaSession()
                    _aksi.value = Aksi.Tersimpan("Profil berhasil diperbarui")
                } else {
                    _galat.value =
                        bacaPesanGalat(response.errorBody()?.string(), "Gagal memperbarui profil")
                }
            } catch (e: Exception) {
                _galat.value = "Gagal terhubung ke server"
            }
            _sedangSimpan.value = false
        }
    }

    // ---------------------------------------------------------------- KELUAR

    fun mintaKeluar() {
        _dialogKeluar.value = true
    }

    fun batalKeluar() {
        _dialogKeluar.value = false
    }

    fun konfirmasiKeluar() {
        _dialogKeluar.value = false
        session.logout()
        _aksi.value = Aksi.KeLogin
    }

    // ------------------------------------------------------------------ UTIL

    private fun bacaPesanGalat(raw: String?, bawaan: String): String {
        if (raw.isNullOrBlank()) return bawaan
        return runCatching {
            val json = JSONObject(raw)
            val errors = json.optJSONObject("errors")
            if (errors != null && errors.length() > 0) {
                val kunci = errors.keys().next()
                val daftar = errors.optJSONArray(kunci)
                if (daftar != null && daftar.length() > 0) return@runCatching daftar.getString(0)
            }
            json.optString("message").ifBlank { bawaan }
        }.getOrDefault(bawaan)
    }

    fun galatDitampilkan() {
        _galat.value = null
    }

    fun aksiSelesai() {
        _aksi.value = null
    }
}
