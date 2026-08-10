package com.example.foodlink_mobile.ui.screens.auth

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
 * State layar Masuk & Daftar.
 *
 * KENAPA DI ViewModel:
 * LoginActivity2 lama menyimpan hasil ketikan hanya di dalam TextInputEditText.
 * Putar layar saat menunggu respons login dan Activity dibuat ulang: email dan
 * password hilang, sementara callback Retrofit yang sedang berjalan tetap hidup
 * dan memanggil loadingDialog.hide() pada dialog milik Activity yang sudah mati.
 * Di sini isian dan status proses bertahan, dan request ikut dibatalkan lewat
 * viewModelScope ketika layar benar-benar ditutup.
 *
 * PERMUKAAN API TIDAK BERUBAH:
 * ApiClient.instance.login(email, password) dan .register(nama, email, pass,
 * passConfirm) dipanggil dengan argumen yang sama persis. sessionManager
 * .saveSession() juga dipanggil dengan field yang sama — termasuk fallback
 * "Pengguna" dan email yang diketik ketika server mengembalikan null.
 */
class AuthViewModel(app: Application) : AndroidViewModel(app) {

    /** Perintah satu kali ke Activity. */
    sealed interface Aksi {
        data object KeDashboard : Aksi
        data class DaftarBerhasil(val pesan: String) : Aksi
    }

    data class FormMasuk(
        val email: String = "",
        val password: String = "",
        val galatEmail: String? = null,
        val galatPassword: String? = null
    )

    data class FormDaftar(
        val nama: String = "",
        val email: String = "",
        val password: String = "",
        val konfirmasi: String = "",
        val galatNama: String? = null,
        val galatEmail: String? = null,
        val galatPassword: String? = null,
        val galatKonfirmasi: String? = null
    )

    private val session = SessionManager(app.applicationContext)
    private val api = ApiClient.instance

    private val _masuk = MutableStateFlow(FormMasuk())
    val masuk: StateFlow<FormMasuk> = _masuk.asStateFlow()

    private val _daftar = MutableStateFlow(FormDaftar())
    val daftar: StateFlow<FormDaftar> = _daftar.asStateFlow()

    private val _sedangProses = MutableStateFlow(false)
    val sedangProses: StateFlow<Boolean> = _sedangProses.asStateFlow()

    private val _galat = MutableStateFlow<String?>(null)
    val galat: StateFlow<String?> = _galat.asStateFlow()

    private val _pesan = MutableStateFlow<String?>(null)
    val pesan: StateFlow<String?> = _pesan.asStateFlow()

    private val _aksi = MutableStateFlow<Aksi?>(null)
    val aksi: StateFlow<Aksi?> = _aksi.asStateFlow()

    // ------------------------------------------------------------------ MASUK

    fun ubahEmailMasuk(nilai: String) {
        _masuk.value = _masuk.value.copy(email = nilai, galatEmail = null)
        _galat.value = null
    }

    fun ubahPasswordMasuk(nilai: String) {
        _masuk.value = _masuk.value.copy(password = nilai, galatPassword = null)
        _galat.value = null
    }

    /**
     * Validasi sekarang menandai kolom yang bermasalah, bukan satu Toast umum.
     * Kode lama: `if (email.isEmpty() || password.isEmpty()) Toast(...)` — user
     * harus menebak sendiri kolom mana yang kurang.
     */
    fun kirimMasuk() {
        if (_sedangProses.value) return

        val form = _masuk.value
        val email = form.email.trim()
        val password = form.password.trim()

        val galatEmail = if (email.isEmpty()) "Email wajib diisi" else null
        val galatPassword = if (password.isEmpty()) "Password wajib diisi" else null
        if (galatEmail != null || galatPassword != null) {
            _masuk.value = form.copy(galatEmail = galatEmail, galatPassword = galatPassword)
            return
        }

        _sedangProses.value = true
        _galat.value = null

        viewModelScope.launch {
            try {
                val response = api.login(email, password).awaitResponse()
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        session.saveSession(
                            token = body.token ?: "",
                            nama = body.user?.namaLengkap ?: "Pengguna",
                            email = body.user?.email ?: email,
                            poin = body.user?.poin ?: 0
                        )
                        _pesan.value = "Selamat datang, ${body.user?.namaLengkap ?: "Pengguna"}!"
                        _aksi.value = Aksi.KeDashboard
                    } else {
                        _galat.value = "Respons server kosong"
                    }
                } else {
                    _galat.value = bacaPesanGalat(response.errorBody()?.string(), "Login gagal")
                }
            } catch (e: Exception) {
                _galat.value = "Gagal terhubung ke server"
            }
            _sedangProses.value = false
        }
    }

    // ----------------------------------------------------------------- DAFTAR

    fun ubahNamaDaftar(nilai: String) {
        _daftar.value = _daftar.value.copy(nama = nilai, galatNama = null)
        _galat.value = null
    }

    fun ubahEmailDaftar(nilai: String) {
        _daftar.value = _daftar.value.copy(email = nilai, galatEmail = null)
        _galat.value = null
    }

    fun ubahPasswordDaftar(nilai: String) {
        _daftar.value = _daftar.value.copy(password = nilai, galatPassword = null)
        _galat.value = null
    }

    fun ubahKonfirmasiDaftar(nilai: String) {
        _daftar.value = _daftar.value.copy(konfirmasi = nilai, galatKonfirmasi = null)
        _galat.value = null
    }

    /** Aturan validasi dipertahankan persis: wajib isi, cocok, minimal 8 karakter. */
    fun kirimDaftar() {
        if (_sedangProses.value) return

        val form = _daftar.value
        val nama = form.nama.trim()
        val email = form.email.trim()
        val pass = form.password.trim()
        val konfirmasi = form.konfirmasi.trim()

        var hasil = form.copy(
            galatNama = if (nama.isEmpty()) "Nama wajib diisi" else null,
            galatEmail = if (email.isEmpty()) "Email wajib diisi" else null,
            galatPassword = when {
                pass.isEmpty() -> "Password wajib diisi"
                pass.length < 8 -> "Minimal 8 karakter"
                else -> null
            },
            galatKonfirmasi = when {
                konfirmasi.isEmpty() -> "Konfirmasi wajib diisi"
                pass.isNotEmpty() && pass != konfirmasi -> "Password tidak cocok"
                else -> null
            }
        )

        val adaGalat = listOfNotNull(
            hasil.galatNama, hasil.galatEmail, hasil.galatPassword, hasil.galatKonfirmasi
        ).isNotEmpty()

        if (adaGalat) {
            _daftar.value = hasil
            return
        }

        _sedangProses.value = true
        _galat.value = null

        viewModelScope.launch {
            try {
                val response = api.register(nama, email, pass, konfirmasi).awaitResponse()
                if (response.isSuccessful) {
                    _aksi.value = Aksi.DaftarBerhasil("Pendaftaran berhasil! Silakan masuk.")
                } else {
                    _galat.value =
                        bacaPesanGalat(response.errorBody()?.string(), "Gagal mendaftar")
                }
            } catch (e: Exception) {
                _galat.value = "Gagal terhubung ke server"
            }
            _sedangProses.value = false
        }
    }

    // ------------------------------------------------------------------- UTIL

    /**
     * Laravel mengembalikan {"message": "...", "errors": {"email": ["..."]}}.
     * Kode lama di RegisterActivity menampilkan errorBody MENTAH ke Toast —
     * user melihat JSON. Di sini pesannya diambil, dan kalau ada detail per-field
     * yang pertama ikut ditampilkan karena itu yang paling berguna.
     */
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

    fun pesanDitampilkan() {
        _pesan.value = null
    }

    fun aksiSelesai() {
        _aksi.value = null
    }
}
