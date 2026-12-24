package com.example.foodlink_mobile.ui.screens.akun

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.api.keluar
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * State Pengaturan Akun, Edit Profil, dan Keamanan Akun.
 *
 * KENAPA SATU ViewModel UNTUK BEBERAPA LAYAR:
 * Semuanya membaca sumber yang sama (SessionManager + /api/profile) dan menulis
 * ke sana juga. Dipisah, masing-masing harus sepakat sendiri soal urutan simpan —
 * itulah yang membuat versi lama menampilkan data basi setelah profil diubah:
 * AccountSettingsActivity hanya membaca session di onCreate, sedangkan
 * EditProfileActivity menutup dirinya tanpa memberi tahu siapa pun.
 * Di sini Activity memanggil [segarkanDariSession] pada onResume, jadi data
 * yang baru disimpan langsung terlihat begitu layar edit ditutup.
 */
class AkunViewModel(app: Application) : AndroidViewModel(app) {

    /** Perintah satu kali ke Activity. */
    sealed interface Aksi {
        /** Sesinya sudah tidak ada: pengguna keluar, atau akunnya dihapus. */
        data class KeLogin(val pesan: String? = null) : Aksi
        data class Tersimpan(val pesan: String) : Aksi
    }

    data class Profil(
        val nama: String,
        val email: String,
        val telepon: String?,
        val gender: String?,
        val poin: Int
    )

    data class FormEdit(
        val nama: String = "",
        val email: String = "",
        val telepon: String = "",
        val gender: String = "",
        val password: String = "",
        val sandiSaatIni: String = "",
        val emailTersimpan: String = "",
        val galatNama: String? = null,
        val galatEmail: String? = null,
        val galatTelepon: String? = null,
        val galatPassword: String? = null,
        val galatSandiSaatIni: String? = null
    ) {
        /** Server meminta kata sandi lama sebelum email atau kata sandi diganti. */
        val perluSandiSaatIni: Boolean
            get() = password.isNotEmpty() || !email.trim().equals(emailTersimpan, ignoreCase = true)
    }

    /** Isi dialog hapus akun. */
    data class FormHapusAkun(
        val sandi: String = "",
        val sedangProses: Boolean = false,
        val galat: String? = null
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

    /** null = dialognya tidak tampil. */
    private val _hapusAkun = MutableStateFlow<FormHapusAkun?>(null)
    val hapusAkun: StateFlow<FormHapusAkun?> = _hapusAkun.asStateFlow()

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
            telepon = p.telepon.orEmpty(),
            gender = p.gender.orEmpty(),
            emailTersimpan = p.email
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

        _sedangSinkron.value = true
        viewModelScope.launch {
            // Kegagalannya didiamkan: data session tetap tampil. Sinkronisasi latar yang
            // gagal bukan alasan untuk mengagetkan user dengan pesan galat.
            val hasil = api.getProfile(session.bearer()).ambil()
            (hasil as? Resource.Success)?.data?.user?.let {
                session.perbarui(it)
                _profil.value = bacaSession()
            }
            _sedangSinkron.value = false
        }
    }

    // ------------------------------------------------------------- FORM EDIT

    private fun ubahForm(ubah: FormEdit.() -> FormEdit) {
        _form.value = _form.value.ubah()
        _galat.value = null
    }

    fun ubahNama(nilai: String) = ubahForm { copy(nama = nilai, galatNama = null) }

    fun ubahEmail(nilai: String) = ubahForm { copy(email = nilai, galatEmail = null) }

    fun ubahTelepon(nilai: String) = ubahForm { copy(telepon = nilai, galatTelepon = null) }

    fun ubahGender(nilai: String) = ubahForm { copy(gender = nilai) }

    fun ubahPassword(nilai: String) = ubahForm { copy(password = nilai, galatPassword = null) }

    fun ubahSandiSaatIni(nilai: String) = ubahForm { copy(sandiSaatIni = nilai, galatSandiSaatIni = null) }

    /** Pesan menempel di kolomnya masing-masing, bukan satu Toast yang tidak menunjuk apa-apa. */
    fun simpan() {
        if (_sedangSimpan.value) return

        val f = _form.value
        val nama = f.nama.trim()
        val email = f.email.trim()
        val telepon = f.telepon.trim()

        val hasil = f.copy(
            galatNama = if (nama.isEmpty()) "Nama wajib diisi" else null,
            galatEmail = if (email.isEmpty()) "Email wajib diisi" else null,
            // Nomor yang sudah tersimpan bisa diganti, tetapi tidak bisa dihapus.
            galatTelepon = if (telepon.isEmpty() && session.getPhone() != null) {
                "Nomor telepon wajib diisi"
            } else null,
            galatPassword = if (f.password.length in 1 until PANJANG_SANDI) {
                "Minimal $PANJANG_SANDI karakter"
            } else null,
            galatSandiSaatIni = if (f.perluSandiSaatIni && f.sandiSaatIni.isEmpty()) {
                "Masukkan password Anda saat ini"
            } else null
        )

        val adaGalat = listOfNotNull(
            hasil.galatNama, hasil.galatEmail, hasil.galatTelepon, hasil.galatPassword, hasil.galatSandiSaatIni
        ).isNotEmpty()

        if (adaGalat) {
            _form.value = hasil
            return
        }

        val sandiBaru = f.password.ifEmpty { null }

        _sedangSimpan.value = true
        _galat.value = null

        viewModelScope.launch {
            val permintaan = api.updateProfile(
                token = session.bearer(),
                nama = nama,
                gender = f.gender.ifEmpty { null },
                email = email,
                phone = telepon.ifEmpty { null },
                sandiSaatIni = if (f.perluSandiSaatIni) f.sandiSaatIni else null,
                password = sandiBaru,
                confirm = sandiBaru
            )

            when (val jawaban = permintaan.ambil("Gagal memperbarui profil")) {
                is Resource.Success -> {
                    jawaban.data.user?.let { session.perbarui(it) }
                    _profil.value = bacaSession()
                    _aksi.value = Aksi.Tersimpan("Profil berhasil diperbarui")
                }

                is Resource.Error -> _galat.value = jawaban.message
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
        session.keluar()
        _aksi.value = Aksi.KeLogin()
    }

    // ------------------------------------------------------------ HAPUS AKUN

    fun mintaHapusAkun() {
        _hapusAkun.value = FormHapusAkun()
    }

    fun batalHapusAkun() {
        if (_hapusAkun.value?.sedangProses != true) _hapusAkun.value = null
    }

    fun ubahSandiHapusAkun(nilai: String) {
        _hapusAkun.value = _hapusAkun.value?.copy(sandi = nilai, galat = null)
    }

    fun konfirmasiHapusAkun() {
        val form = _hapusAkun.value ?: return
        if (form.sedangProses) return
        if (form.sandi.isEmpty()) {
            _hapusAkun.value = form.copy(galat = "Password wajib diisi")
            return
        }

        _hapusAkun.value = form.copy(sedangProses = true, galat = null)
        viewModelScope.launch {
            when (val hasil = api.hapusAkun(session.bearer(), form.sandi).ambil()) {
                is Resource.Success -> {
                    _hapusAkun.value = null
                    session.logout()
                    _aksi.value = Aksi.KeLogin(hasil.data.message ?: "Akun Anda sudah dihapus.")
                }

                is Resource.Error ->
                    _hapusAkun.value = form.copy(sedangProses = false, galat = hasil.message)
            }
        }
    }

    fun aksiSelesai() {
        _aksi.value = null
    }

    private companion object {
        const val PANJANG_SANDI = 8
    }
}
