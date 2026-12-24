package com.example.foodlink_mobile.ui.screens.chat

import com.example.foodlink_mobile.utils.Formatters
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Balasan AI bisa memuat blok ```chart dan ```calculator berisi JSON. Di web keduanya menjadi
 * grafik dan simulator; di sini diubah menjadi tabel supaya angkanya tetap bisa dibaca.
 */
object TeksBalasanAi {

    private val BLOK = Regex("```(chart|calculator)[ \\t]*\\r?\\n(.*?)```", RegexOption.DOT_MATCHES_ALL)

    fun rapikan(markdown: String): String = BLOK.replace(markdown) { cocok ->
        val (jenis, isi) = cocok.destructured
        runCatching {
            val data = JSONObject(isi)
            if (jenis == "chart") grafik(data) else kalkulator(data)
        }.getOrDefault(cocok.value) // JSON yang rusak dibiarkan apa adanya.
    }

    private fun grafik(data: JSONObject): String {
        val label = data.getJSONArray("labels")
        val nilai = data.getJSONArray("data")
        val baris = (0 until minOf(label.length(), nilai.length())).map { i ->
            label.getString(i) to angka(nilai, i)
        }
        return tabel(data.optString("title").ifBlank { "Grafik" }, baris)
    }

    /** Rumusnya sama dengan simulator di web: harga jual dibulatkan ke atas ke kelipatan Rp 500. */
    private fun kalkulator(data: JSONObject): String {
        val modal = data.getDouble("hpp")
        val margin = data.optDouble("defaultMargin", 40.0)
        require(modal > 0 && margin > 0 && margin < 100)

        val harga = ceil(modal / (1 - margin / 100) / 500) * 500
        return tabel(
            judul = "Simulasi harga " + data.optString("menu").ifBlank { "menu" },
            baris = listOf(
                "Modal (HPP)" to Formatters.rupiah(modal.roundToInt()),
                "Harga jual, margin ${Formatters.persen(margin.toString())}%" to Formatters.rupiah(harga.roundToInt()),
                "Laba per porsi" to Formatters.rupiah((harga - modal).roundToInt())
            )
        )
    }

    private fun angka(nilai: JSONArray, i: Int): String {
        val angka = nilai.getDouble(i)
        return if (angka % 1.0 == 0.0) Formatters.number(angka.roundToInt()) else Formatters.persen(nilai.getString(i))
    }

    private fun tabel(judul: String, baris: List<Pair<String, String>>): String = buildString {
        append("\n**").append(judul).append("**\n\n| Rincian | Nilai |\n| --- | ---: |\n")
        baris.forEach { (label, nilai) ->
            append("| ").append(label.replace("|", "/")).append(" | ").append(nilai).append(" |\n")
        }
        append('\n')
    }
}
