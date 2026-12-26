package com.example.foodlink_mobile.notifikasi

import android.content.Context
import androidx.core.content.edit
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Siaran
import java.util.concurrent.TimeUnit

/** Notifikasi mana yang sudah pernah tampil dan sudah dibaca di ponsel ini. */
class CatatanNotifikasi(context: Context) {

    private val prefs = context.getSharedPreferences("foodlink_notifikasi", Context.MODE_PRIVATE)

    /** Yang sudah pernah dilihat aplikasi. null sebelum pemeriksaan pertama. */
    val diketahui: Set<Int>? get() = baca(KEY_DIKETAHUI)

    private val dibaca: Set<Int> get() = baca(KEY_DIBACA).orEmpty()

    fun tandaiDiketahui(daftar: List<Siaran>) = tambah(KEY_DIKETAHUI, daftar)

    fun tandaiDibaca(daftar: List<Siaran>) = tambah(KEY_DIBACA, daftar)

    fun belumDibaca(daftar: List<Siaran>): Set<Int> = daftar.map { it.id }.toSet() - dibaca

    private val kiriman: List<Siaran>
        get() {
            val berlaku = System.currentTimeMillis() - prefs.getLong(KEY_KIRIMAN_PADA, 0) < MASA_KIRIMAN
            val isi = prefs.getString(KEY_KIRIMAN, null).takeIf { berlaku } ?: return emptyList()
            return ApiClient.gson.fromJson(isi, Array<Siaran>::class.java).toList()
        }

    fun simpanKiriman(siaran: Siaran) {
        val semua = listOf(siaran) + kiriman.filter { it.id != siaran.id }
        prefs.edit {
            putString(KEY_KIRIMAN, ApiClient.gson.toJson(semua))
            putLong(KEY_KIRIMAN_PADA, System.currentTimeMillis())
        }
    }

    /**
     * Daftar dari server disimpan jaringan Vercel sampai 10 menit. Tanpa ini, kabar dari push yang
     * baru saja diketuk belum ada di halaman yang dibukanya.
     */
    fun denganKiriman(daftar: List<Siaran>): List<Siaran> {
        val ada = daftar.map { it.id }.toSet()
        return kiriman.filter { it.id !in ada } + daftar
    }

    private fun baca(kunci: String): Set<Int>? = prefs.getStringSet(kunci, null)?.mapTo(mutableSetOf()) { it.toInt() }

    private fun tambah(kunci: String, daftar: List<Siaran>) {
        // Jawaban server bisa tertinggal beberapa menit, jadi catatan lama tidak langsung dibuang.
        val semua = (baca(kunci).orEmpty() + daftar.map { it.id }).sortedDescending().take(MAKS_CATATAN)
        prefs.edit { putStringSet(kunci, semua.map { it.toString() }.toSet()) }
    }

    private companion object {
        const val KEY_DIKETAHUI = "diketahui"
        const val KEY_DIBACA = "dibaca"
        const val KEY_KIRIMAN = "kiriman"
        const val KEY_KIRIMAN_PADA = "kiriman_pada"
        val MASA_KIRIMAN = TimeUnit.MINUTES.toMillis(15)

        /** Jauh di atas jumlah yang dikirim server (30). */
        const val MAKS_CATATAN = 300
    }
}
