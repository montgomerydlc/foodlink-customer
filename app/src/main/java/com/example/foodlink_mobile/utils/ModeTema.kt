package com.example.foodlink_mobile.utils

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit

/**
 * Pilihan tema di Pengaturan Akun. Berlaku untuk ponsel ini, jadi tidak ikut terhapus saat keluar
 * dari akun.
 */
enum class ModeTema(val label: String, private val nilaiAppCompat: Int, private val nilaiSistem: Int) {
    IkutiPonsel("Ikuti ponsel", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, UiModeManager.MODE_NIGHT_AUTO),
    Terang("Terang", AppCompatDelegate.MODE_NIGHT_NO, UiModeManager.MODE_NIGHT_NO),
    Gelap("Gelap", AppCompatDelegate.MODE_NIGHT_YES, UiModeManager.MODE_NIGHT_YES);

    /** Semua layar yang sedang terbuka ikut berganti tema. */
    fun terapkan(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Lewat sistem, supaya layar pembuka yang digambar Android ikut memakai tema ini.
            context.getSystemService(UiModeManager::class.java).setApplicationNightMode(nilaiSistem)
        } else {
            AppCompatDelegate.setDefaultNightMode(nilaiAppCompat)
        }
    }

    companion object {
        private const val KUNCI = "mode_tema"

        private fun prefs(context: Context) = context.getSharedPreferences("foodlink_tampilan", Context.MODE_PRIVATE)

        fun tersimpan(context: Context): ModeTema {
            val nama = prefs(context).getString(KUNCI, null)
            return entries.find { it.name == nama } ?: IkutiPonsel
        }

        fun pilih(context: Context, mode: ModeTema) {
            prefs(context).edit { putString(KUNCI, mode.name) }
            mode.terapkan(context)
        }
    }
}
