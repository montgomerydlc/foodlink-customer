package com.example.foodlink_mobile.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.foodlink_mobile.data.User

/** Data pengguna yang sedang masuk. Berkas ini dikecualikan dari cadangan (data_extraction_rules.xml). */
class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("foodlink_session", Context.MODE_PRIVATE)

    fun mulai(token: String, user: User) {
        prefs.edit {
            putString(KEY_TOKEN, token)
            putBoolean(KEY_IS_LOGIN, true)
        }
        perbarui(user)
    }

    /** Samakan dengan data terbaru dari server. */
    fun perbarui(user: User) {
        prefs.edit {
            putString(KEY_NAMA, user.namaLengkap)
            putString(KEY_EMAIL, user.email)
            putString(KEY_GENDER, user.jenisKelamin)
            putString(KEY_PHONE, user.nomorTelepon)
            putString(KEY_FOTO, user.fotoProfil)
            putInt(KEY_POIN, user.poin)
        }
    }

    fun isLogin(): Boolean = prefs.getBoolean(KEY_IS_LOGIN, false)

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    /** Isi header Authorization. */
    fun bearer(): String = "Bearer ${getToken().orEmpty()}"

    fun getNama(): String = prefs.getString(KEY_NAMA, null) ?: "Pengguna"

    fun getEmail(): String = prefs.getString(KEY_EMAIL, null) ?: "-"

    fun getPoin(): Int = prefs.getInt(KEY_POIN, 0)

    /** "Laki-laki", "Perempuan", atau null bila belum diisi. */
    fun getGender(): String? = isiAtauNull(KEY_GENDER)

    fun getPhone(): String? = isiAtauNull(KEY_PHONE)

    fun getFoto(): String? = isiAtauNull(KEY_FOTO)

    fun logout() = prefs.edit { clear() }

    /** Versi lama menyimpan "-" untuk data yang belum diisi. */
    private fun isiAtauNull(kunci: String): String? =
        prefs.getString(kunci, null)?.takeIf { it.isNotBlank() && it != "-" }

    private companion object {
        const val KEY_TOKEN = "auth_token"
        const val KEY_NAMA = "nama_lengkap"
        const val KEY_EMAIL = "email"
        const val KEY_POIN = "poin_reward"
        const val KEY_IS_LOGIN = "is_login"
        const val KEY_GENDER = "jenis_kelamin"
        const val KEY_PHONE = "nomor_telepon"
        const val KEY_FOTO = "foto_profil"
    }
}
