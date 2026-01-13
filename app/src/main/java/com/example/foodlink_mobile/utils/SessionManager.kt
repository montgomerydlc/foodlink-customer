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
        // Key baru ditambahkan di sini
        const val KEY_GENDER = "jenis_kelamin"
        const val KEY_PHONE = "nomor_telepon"
    }

    // 1. Simpan Session (DIPERBARUI untuk mendukung gender dan telepon)
    fun saveSession(token: String, nama: String, email: String, poin: Int, gender: String = "-", phone: String = "-") {
        val editor = prefs.edit()
        editor.putString(KEY_TOKEN, token)
        editor.putString(KEY_NAMA, nama)
        editor.putString(KEY_EMAIL, email)
        editor.putInt(KEY_POIN, poin)
        editor.putString(KEY_GENDER, gender)
        editor.putString(KEY_PHONE, phone)
        editor.putBoolean(KEY_IS_LOGIN, true)
        editor.apply()
    }

    // 2. Cek Status Login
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

    // --- FUNGSI BARU YANG DITAMBAHKAN ---

    // 8. Ambil Jenis Kelamin
    fun getGender(): String {
        return prefs.getString(KEY_GENDER, "-") ?: "-"
    }

    // 9. Ambil Nomor Telepon
    fun getPhone(): String {
        return prefs.getString(KEY_PHONE, "-") ?: "-"
    }

    // 10. Update Spesifik Data (Opsional jika ingin update parsial)
    fun updateProfile(nama: String, gender: String, phone: String) {
        val editor = prefs.edit()
        editor.putString(KEY_NAMA, nama)
        editor.putString(KEY_GENDER, gender)
        editor.putString(KEY_PHONE, phone)
        editor.apply()
    }

    // --- AKHIR FUNGSI BARU ---

    // 11. Logout (Hapus Semua Data)
    fun logout() {
        val editor = prefs.edit()
        editor.clear()
        editor.apply()
    }
}