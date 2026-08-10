package com.example.foodlink_mobile.utils

import kotlinx.coroutines.suspendCancellableCoroutine
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Menjembatani Retrofit Call (gaya callback) ke coroutine.
 *
 * KENAPA PERLU:
 * ApiService memakai Call<T> dan seluruh project memanggilnya dengan .enqueue().
 * Mengubah semua endpoint jadi `suspend` akan menyentuh ~20 file sekaligus dan
 * berisiko memecahkan alur pembayaran. Ekstensi ini memberi ViewModel Compose
 * akses coroutine TANPA mengubah satu baris pun di ApiService.
 *
 * MANFAAT NYATA UNTUK KEHALUSAN UI:
 * invokeOnCancellation membatalkan request HTTP saat layar ditutup atau tab
 * diganti. Pada kode lama, callback tetap berjalan lalu dijaga dengan `if (!isAdded)
 * return` (HomeFragment.kt:155, :200) — request-nya sendiri tidak pernah dibatalkan,
 * jadi tetap memakan bandwidth dan thread. Saat scroll cepat di list bergambar,
 * request yatim seperti ini merebut koneksi dari item yang sedang terlihat.
 */
suspend fun <T> Call<T>.awaitResponse(): Response<T> =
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
