package com.example.foodlink_mobile.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.edit

/** Mencatat izin yang sudah pernah diminta sendiri oleh aplikasi, supaya pengguna tidak ditanya terus-menerus. */
object IzinSekali {
    const val LOKASI = "lokasi"
    const val NOTIFIKASI = "notifikasi"

    /** @return true hanya pada pemanggilan pertama di ponsel ini */
    fun giliranBertanya(context: Context, izin: String): Boolean {
        val prefs = context.getSharedPreferences("foodlink_izin", Context.MODE_PRIVATE)
        if (prefs.getBoolean(izin, false)) return false
        prefs.edit { putBoolean(izin, true) }
        return true
    }
}

/** Halaman aplikasi ini di pengaturan ponsel, tempat izin yang sudah ditolak bisa dinyalakan lagi. */
fun intentPengaturanAplikasi(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
