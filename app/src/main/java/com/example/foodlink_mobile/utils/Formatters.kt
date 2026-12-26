package com.example.foodlink_mobile.utils

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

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

    private val localeID = Locale.forLanguageTag("id-ID")

    /**
     * Pemisahnya ditulis sendiri, bukan diambil dari Locale: format mata uang bawaan
     * berbeda-beda antar versi Android ("Rp15.000", "Rp 15.000,00").
     */
    private val angka = ThreadLocal.withInitial {
        DecimalFormat("#,##0", DecimalFormatSymbols(localeID).apply { groupingSeparator = '.' })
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
    fun rupiah(amount: Int): String =
        (if (amount < 0) "-" else "") + "Rp " + angka.get()!!.format(abs(amount.toLong()))

    /** "1.200" — untuk poin */
    fun number(value: Int): String = angka.get()!!.format(value)

    /** "10.00" dari server menjadi "10", "12.50" menjadi "12,5". */
    fun persen(nilai: String?): String =
        nilai?.toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString()?.replace('.', ',') ?: "0"

    /** "4,7" — rata-rata bintang */
    fun rating(nilai: Double): String = "%.1f".format(Locale.US, nilai).replace('.', ',')

    /** "350 m", "1,2 km", atau "14 km" */
    fun jarak(meter: Float): String = when {
        meter < 950 -> "${(meter / 50).roundToInt().coerceAtLeast(1) * 50} m"
        meter < 9_950 -> "${rating(meter / 1000.0)} km"
        else -> "${number((meter / 1000).roundToInt())} km"
    }

    /** "233 terjual" */
    fun terjual(jumlah: Int): String = "${number(jumlah)} terjual"

    /** "08.00 - 20.00", atau null bila mitranya belum mengisi jam buka. */
    fun jamBuka(buka: String?, tutup: String?): String? =
        if (buka.isNullOrBlank() || tutup.isNullOrBlank()) null else "${jam(buka)} - ${jam(tutup)}"

    /** "08:00:00" menjadi "08.00" */
    private fun jam(isi: String): String = isi.take(5).replace(':', '.')

    /** "23:59:05" — sisa waktu bayar */
    fun sisaWaktu(detik: Long): String {
        val sisa = detik.coerceAtLeast(0)
        return "%02d:%02d:%02d".format(Locale.US, sisa / 3600, sisa / 60 % 60, sisa % 60)
    }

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

    /**
     * Waktu pengambilan: "24 Jan, 17.00 - 20.00", atau "24 Jan 17.00 - 25 Jan 08.00" bila
     * melewati tengah malam. null bila server tidak mengirim waktunya.
     */
    fun waktuAmbil(mulai: String?, selesai: String?): String? = when {
        mulai.isNullOrEmpty() && selesai.isNullOrEmpty() -> null
        mulai.isNullOrEmpty() -> "Sampai ${dateTime(selesai, "d MMM, HH.mm")}"
        selesai.isNullOrEmpty() -> "Mulai ${dateTime(mulai, "d MMM, HH.mm")}"
        mulai.take(10) == selesai.take(10) -> "${dateTime(mulai, "d MMM, HH.mm")} - ${timeOnly(selesai)}"
        else -> "${dateTime(mulai, "d MMM HH.mm")} - ${dateTime(selesai, "d MMM HH.mm")}"
    }
}
