package com.example.foodlink_mobile.utils

import android.content.Context
import android.content.SharedPreferences
import java.text.NumberFormat
import java.util.Locale

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("foodlink_session", Context.MODE_PRIVATE)

    companion object {
        const val KEY_TOKEN = "auth_token"
        const val KEY_NAMA = "nama_lengkap"
        const val KEY_EMAIL = "email"
        const val KEY_POIN = "poin_reward"
        const val KEY_IS_LOGIN = "is_login"
    }

    // 1. Simpan Session (Saat Login Berhasil)
    fun saveSession(token: String, nama: String, email: String, poin: Int) {
        val editor = prefs.edit()
        editor.putString(KEY_TOKEN, token)
        editor.putString(KEY_NAMA, nama)
        editor.putString(KEY_EMAIL, email)
        editor.putInt(KEY_POIN, poin)
        editor.putBoolean(KEY_IS_LOGIN, true) // Menandakan user sudah login
        editor.apply()
    }

    // 2. Cek Status Login (INI YANG ERROR SEBELUMNYA)
    fun isLogin(): Boolean {
        return prefs.getBoolean(KEY_IS_LOGIN, false)
    }

    // 3. Ambil Token
    fun getToken(): String? {
        return prefs.getString(KEY_TOKEN, null)
    }

    // 4. Ambil Nama
    fun getNama(): String {
        return prefs.getString(KEY_NAMA, "Pengguna") ?: "Pengguna"
    }

    // 5. Ambil Email
    fun getEmail(): String {
        return prefs.getString(KEY_EMAIL, "-") ?: "-"
    }

    // 6. Ambil Poin (Angka Asli)
    fun getPoin(): Int {
        return prefs.getInt(KEY_POIN, 0)
    }

    // 7. Ambil Poin (Format Rupiah/Ribuan, misal: "1.200")
    fun getFormattedPoin(): String {
        val poin = getPoin()
        return NumberFormat.getNumberInstance(Locale("id", "ID")).format(poin)
    }

    // 8. Logout (Hapus Semua Data)
    fun logout() {
        val editor = prefs.edit()
        editor.clear()
        editor.apply()
    }
}