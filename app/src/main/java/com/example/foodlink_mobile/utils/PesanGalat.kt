package com.example.foodlink_mobile.utils

import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.google.gson.stream.MalformedJsonException
import retrofit2.Response
import java.io.EOFException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.net.ssl.SSLException

/** Mengubah kegagalan apa pun menjadi pesan yang layak dibaca pengguna, tanpa rincian teknis. */
object PesanGalat {

    const val UMUM = "Terjadi gangguan. Silakan coba lagi beberapa saat lagi."
    const val TANPA_KONEKSI = "Tidak bisa terhubung ke server. Periksa koneksi internet Anda."
    const val TERLALU_LAMA = "Server terlalu lama menjawab. Silakan coba lagi."
    const val JARINGAN_TIDAK_AMAN =
        "Koneksi aman ke server gagal. Periksa jaringan serta tanggal dan jam di HP Anda."
    const val SESI_BERAKHIR = "Sesi Anda sudah berakhir. Silakan masuk kembali."

    fun dari(galat: Throwable): String = when (galat) {
        // Dua yang pertama turunan IOException, tetapi artinya jawaban server rusak.
        is MalformedJsonException, is EOFException, is JsonParseException -> UMUM
        is SocketTimeoutException -> TERLALU_LAMA
        is SSLException -> JARINGAN_TIDAK_AMAN
        is IOException -> TANPA_KONEKSI
        else -> UMUM
    }

    fun dari(response: Response<*>): String? =
        dariIsi(runCatching { response.errorBody()?.string() }.getOrNull())

    /**
     * Pesan dari server FoodLink. Kesalahan isian ada di "errors", penolakan lain di "message".
     *
     * @return null bila isinya bukan JSON yang dikenal, misalnya halaman kesalahan dari hosting
     */
    fun dariIsi(isi: String?): String? = runCatching {
        val json = JsonParser.parseString(isi.orEmpty()).asJsonObject
        val errors = json.get("errors")?.takeIf { it.isJsonObject }?.asJsonObject
        val pertama = errors?.entrySet()?.firstOrNull()?.value
            ?.takeIf { it.isJsonArray }?.asJsonArray?.firstOrNull()

        (pertama ?: json.get("message"))?.asString?.takeIf { it.isNotBlank() }
    }.getOrNull()
}
