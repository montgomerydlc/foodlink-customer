package com.example.foodlink_mobile.utils

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Formatter yang dibuat SEKALI dan dipakai ulang.
 *
 * MASALAH YANG DIPERBAIKI (dari audit):
 * ProdukAdapter.kt:137-138 dan :154-155 membuat SimpleDateFormat dan NumberFormat
 * BARU di dalam onBindViewHolder — artinya 2 objek berat dibuat untuk SETIAP baris,
 * setiap kali baris itu di-bind.
 *
 * Saat scroll grid 2 kolom, satu layar bisa memicu puluhan bind per detik.
 * Ratusan objek per detik -> GC berjalan sering -> GC menghentikan thread UI ->
 * frame terlewat. Inilah penyebab teknis "list terasa nge-lag" yang Anda rasakan.
 *
 * SimpleDateFormat TIDAK thread-safe, jadi tidak boleh sekadar dijadikan objek
 * global biasa. ThreadLocal memberi satu instance per thread: aman, tapi tetap
 * nol alokasi setelah pemakaian pertama.
 */
object Formatters {

    private val localeID = Locale("in", "ID")

    private val rupiahFormat: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(localeID)
    }

    private val numberFormat: NumberFormat by lazy {
        NumberFormat.getNumberInstance(Locale("id", "ID"))
    }

    /** Format DATETIME MySQL dari API Laravel. */
    private val mysqlDateTime = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", localeID)
    }

    /** Format ISO 8601 (created_at Laravel kadang mengirim bentuk ini). */
    private val isoDateTime = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", localeID)
    }

    private val outputCache = HashMap<String, ThreadLocal<SimpleDateFormat>>()

    private fun outputFormat(pattern: String): SimpleDateFormat {
        val holder = synchronized(outputCache) {
            outputCache.getOrPut(pattern) {
                ThreadLocal.withInitial { SimpleDateFormat(pattern, localeID) }
            }
        }
        return holder.get()!!
    }

    /** "Rp 15.000" */
    fun rupiah(amount: Int): String = rupiahFormat.format(amount).replace("Rp", "Rp ")

    /** "1.200" — untuk poin */
    fun number(value: Int): String = numberFormat.format(value)

    /**
     * Mengubah waktu dari API ke pola tampilan.
     * Mendukung DATETIME MySQL maupun ISO 8601; kalau keduanya gagal,
     * mengembalikan potongan string mentah seperti perilaku kode lama.
     */
    fun dateTime(raw: String?, pattern: String): String {
        if (raw.isNullOrEmpty()) return "-"

        val parsed: Date? = runCatching { mysqlDateTime.get()!!.parse(raw) }.getOrNull()
            ?: runCatching { isoDateTime.get()!!.parse(raw.take(19)) }.getOrNull()

        return if (parsed != null) {
            outputFormat(pattern).format(parsed).replace(":", ".")
        } else {
            raw.take(16).replace(":", ".")
        }
    }

    /** "24 Jan | 17.00" — dipakai label kadaluarsa */
    fun expiry(raw: String?): String = "Exp: ${dateTime(raw, "d MMM | HH.mm")}"

    /** "17.00" — jam saja */
    fun timeOnly(raw: String?): String = dateTime(raw, "HH.mm")

    /** "24 Jan 2026" — tanggal transaksi di riwayat */
    fun dateReadable(raw: String?): String = dateTime(raw, "d MMM yyyy")
}
