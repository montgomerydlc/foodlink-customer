package com.example.foodlink_mobile.utils

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Menjalankan permintaan dan mengembalikan hasilnya. Setiap kegagalan sudah berupa pesan yang
 * bisa langsung ditampilkan.
 *
 * Permintaan ikut dibatalkan saat coroutine pemanggilnya selesai, misalnya karena layar ditutup.
 *
 * @param cadangan pesan bila server menolak tanpa menyebutkan alasannya
 */
suspend fun <T : Any> Call<T>.ambil(cadangan: String = PesanGalat.UMUM): Resource<T> = try {
    val response = tunggu()
    val isi = response.body()
    if (response.isSuccessful && isi != null) {
        Resource.Success(isi)
    } else {
        Resource.Error(PesanGalat.dari(response) ?: cadangan, response.code())
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Resource.Error(PesanGalat.dari(e))
}

private suspend fun <T> Call<T>.tunggu(): Response<T> =
    suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { runCatching { cancel() } }

        enqueue(object : Callback<T> {
            override fun onResponse(call: Call<T>, response: Response<T>) {
                if (cont.isActive) cont.resume(response)
            }

            override fun onFailure(call: Call<T>, t: Throwable) {
                if (cont.isActive) cont.resumeWithException(t)
            }
        })
    }
