package com.example.foodlink_mobile.api

import com.example.foodlink_mobile.utils.PesanGalat
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Server menjawab 401 bila token sudah tidak berlaku dan 403 bila akunnya diblokir. Ditangani
 * di satu tempat supaya semua layar mengarahkan ke halaman masuk dengan cara yang sama.
 */
internal class PenjagaSesi(
    private val saatDitolak: (token: String, pesan: String) -> Unit
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        val token = request.header("Authorization")?.removePrefix("Bearer")?.trim()
        if (token.isNullOrEmpty() || (response.code != 401 && response.code != 403)) return response

        val pesan = PesanGalat.dariIsi(response.peekBody(MAKS_ISI).string())
        // 403 tanpa pesan bisa berasal dari penyaring jaringan, bukan berarti akunnya diblokir.
        if (response.code == 401 || pesan != null) {
            saatDitolak(token, pesan ?: PesanGalat.SESI_BERAKHIR)
        }
        return response
    }

    private companion object {
        const val MAKS_ISI = 64 * 1024L
    }
}
