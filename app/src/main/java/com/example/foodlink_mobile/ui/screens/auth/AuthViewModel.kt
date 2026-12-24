package com.example.foodlink_mobile.ui.screens.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.ApiResponse
import com.example.foodlink_mobile.utils.PesanGalat
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * State layar Masuk, Daftar, dan Lupa Kata Sandi.
 *
 * KENAPA DI ViewModel:
 * LoginActivity2 lama menyimpan hasil ketikan hanya di dalam TextInputEditText.
 * Putar layar saat menunggu respons login dan Activity dibuat ulang: email dan
 * password hilang, sementara callback Retrofit yang sedang berjalan tetap hidup
 * dan memanggil loadingDialog.hide() pada dialog milik Activity yang sudah mati.
 * Di sini isian dan status proses bertahan, dan request ikut dibatalkan lewat
 * viewModelScope ketika layar benar-benar ditutup.
 *
 * Kata sandi dikirim persis seperti yang diketik. Memangkas spasinya membuat kata
 * sandi yang tersimpan berbeda dari yang diingat penggunanya.
 */
class AuthViewModel(app: Application) : AndroidViewModel(app) {

    data class FormMasuk(
        val email: String = "",
        val password: String = "",
        val galatEmail: String? = null,
        val galatPassword: String? = null
    )

    data class FormDaftar(
        val nama: String = "",
        val email: String = "",
        val telepon: String = "",
        val gender: String = "",
        val password: String = "",
        val konfirmasi: String = "",
        val galatNama: String? = null,
        val galatEmail: String? = null,
        val galatPassword: String? = null,
        val galatKonfirmasi: String? = null
    )

    data class FormLupaSandi(
        val email: String = "",
        val galatEmail: String? = null,
        /** Jawaban server setelah permintaannya diterima. */
        val terkirim: String? = null
    )

    private val session = SessionManager(app.applicationContext)
    private val api = ApiClient.instance

    private val _masuk = MutableStateFlow(FormMasuk())
    val masuk: StateFlow<FormMasuk> = _masuk.asStateFlow()

    private val _daftar = MutableStateFlow(FormDaftar())
    val daftar: StateFlow<FormDaftar> = _daftar.asStateFlow()

    private val _lupaSandi = MutableStateFlow(FormLupaSandi())
    val lupaSandi: StateFlow<FormLupaSandi> = _lupaSandi.asStateFlow()

    private val _sedangProses = MutableStateFlow(false)
    val sedangProses: StateFlow<Boolean> = _sedangProses.asStateFlow()

    private val _galat = MutableStateFlow<String?>(null)
    val galat: StateFlow<String?> = _galat.asStateFlow()

    /** Sesinya sudah tersimpan, saatnya membuka dashboard. */
    private val _sudahMasuk = MutableStateFlow(false)
    val sudahMasuk: StateFlow<Boolean> = _sudahMasuk.asStateFlow()

    private fun proses(kerja: suspend () -> Unit) {
        _sedangProses.value = true
        _galat.value = null
        viewModelScope.launch {
            kerja()
            _sedangProses.value = false
        }
    }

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
     * Validasi menandai kolom yang bermasalah, bukan satu Toast umum. Dengan Toast,
     * pengguna harus menebak sendiri kolom mana yang kurang.
     */
    fun kirimMasuk() {
        if (_sedangProses.value) return

        val form = _masuk.value
        val email = form.email.trim()

        val galatEmail = if (email.isEmpty()) "Email wajib diisi" else null
        val galatPassword = if (form.password.isEmpty()) "Password wajib diisi" else null
        if (galatEmail != null || galatPassword != null) {
            _masuk.value = form.copy(galatEmail = galatEmail, galatPassword = galatPassword)
            return
        }

        proses {
            when (val hasil = api.login(email, form.password).ambil("Login gagal")) {
                is Resource.Success -> mulaiSesi(hasil.data)
                is Resource.Error -> _galat.value = hasil.message
            }
        }
    }

    private fun mulaiSesi(jawaban: ApiResponse) {
        val token = jawaban.token
        val user = jawaban.user
        if (token.isNullOrBlank() || user == null) {
            _galat.value = PesanGalat.UMUM
        } else {
            session.mulai(token, user)
            _sudahMasuk.value = true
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

    fun ubahTeleponDaftar(nilai: String) {
        _daftar.value = _daftar.value.copy(telepon = nilai)
        _galat.value = null
    }

    /** Isian opsional, jadi mengetuk pilihan yang sama membatalkannya. */
    fun ubahGenderDaftar(nilai: String) {
        val lama = _daftar.value
        _daftar.value = lama.copy(gender = if (lama.gender == nilai) "" else nilai)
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

    fun kirimDaftar() {
        if (_sedangProses.value) return

        val form = _daftar.value
        val nama = form.nama.trim()
        val email = form.email.trim()

        val hasil = form.copy(
            galatNama = if (nama.isEmpty()) "Nama wajib diisi" else null,
            galatEmail = if (email.isEmpty()) "Email wajib diisi" else null,
            galatPassword = when {
                form.password.isEmpty() -> "Password wajib diisi"
                form.password.length < PANJANG_SANDI -> "Minimal $PANJANG_SANDI karakter"
                else -> null
            },
            galatKonfirmasi = when {
                form.konfirmasi.isEmpty() -> "Konfirmasi wajib diisi"
                form.password.isNotEmpty() && form.password != form.konfirmasi -> "Password tidak cocok"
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

        proses {
            val permintaan = api.register(
                nama = nama,
                email = email,
                telepon = form.telepon.trim().ifEmpty { null },
                jenisKelamin = form.gender.ifEmpty { null },
                pass = form.password,
                passConfirm = form.konfirmasi
            )
            when (val jawaban = permintaan.ambil("Gagal mendaftar")) {
                is Resource.Success -> mulaiSesi(jawaban.data)
                is Resource.Error -> _galat.value = jawaban.message
            }
        }
    }

    // ------------------------------------------------------------- LUPA SANDI

    fun ubahEmailLupaSandi(nilai: String) {
        _lupaSandi.value = FormLupaSandi(email = nilai)
        _galat.value = null
    }

    fun kirimLupaSandi() {
        if (_sedangProses.value) return

        val form = _lupaSandi.value
        val email = form.email.trim()
        if (email.isEmpty()) {
            _lupaSandi.value = form.copy(galatEmail = "Email wajib diisi")
            return
        }

        proses {
            when (val hasil = api.lupaSandi(email).ambil()) {
                is Resource.Success -> _lupaSandi.value =
                    form.copy(terkirim = hasil.data.message ?: "Periksa email Anda.")

                is Resource.Error -> _galat.value = hasil.message
            }
        }
    }

    /** Alasan pengguna dikembalikan ke halaman masuk, misalnya sesinya berakhir. */
    fun tampilkanGalat(pesan: String) {
        _galat.value = pesan
    }

    private companion object {
        const val PANJANG_SANDI = 8
    }
}
