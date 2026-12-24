package com.example.foodlink_mobile.api

import androidx.annotation.VisibleForTesting
import com.example.foodlink_mobile.BuildConfig
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import okio.BufferedSink
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    /** Diatur di app/build.gradle.kts. Build debug bisa diarahkan ke laptop lewat local.properties. */
    const val BASE_URL = BuildConfig.BASE_URL

    /** Dipanggil saat server menolak token yang dipakai. Diisi oleh FoodLinkApp. */
    @Volatile
    var saatSesiDitolak: (token: String, pesan: String) -> Unit = { _, _ -> }

    val gson: Gson = GsonBuilder()
        .registerTypeAdapter(Int::class.javaPrimitiveType, AngkaBulat)
        .registerTypeAdapter(Int::class.javaObjectType, AngkaBulat)
        .create()

    /** Tes menggantinya supaya mengarah ke server tiruan. */
    @Volatile
    var instance: ApiService = buat(BASE_URL)
        @VisibleForTesting set

    fun buat(alamat: String): ApiService {
        val client = OkHttpClient.Builder()
            .addInterceptor(tajukDanBatasWaktu)
            .addInterceptor(PenjagaSesi { token, pesan -> saatSesiDitolak(token, pesan) })
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)

        // Isi permintaan memuat kata sandi, jadi tidak boleh tercatat di aplikasi yang dipakai pengguna.
        if (BuildConfig.DEBUG) {
            client.addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
                redactHeader("Authorization")
            })
        }

        return Retrofit.Builder()
            .baseUrl(alamat)
            .client(client.build())
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiService::class.java)
    }

    private val tajukDanBatasWaktu
        get() = Interceptor { chain ->
            val asli = chain.request()
            val request = asli.newBuilder()
                .header("Accept", "application/json") // Tanpa ini Laravel menjawab kesalahan dengan halaman HTML.
                .apply { if (asli.method == "POST") post(SekaliKirim(asli.body!!)) }
                .build()

            // Asisten AI bisa butuh hampir satu menit untuk menjawab.
            val sabar = if (request.url.encodedPath.endsWith("/api/chat")) {
                chain.withReadTimeout(75, TimeUnit.SECONDS)
            } else {
                chain
            }
            sabar.proceed(request)
        }

    /**
     * Saat sambungan putus di tengah jalan, OkHttp boleh mengirim ulang permintaan tanpa memberi
     * tahu. Untuk checkout itu berarti pesanan (dan poin yang terpotong) bisa menjadi dua.
     */
    private class SekaliKirim(private val asli: RequestBody) : RequestBody() {
        override fun contentType() = asli.contentType()
        override fun contentLength() = asli.contentLength()
        override fun writeTo(sink: BufferedSink) = asli.writeTo(sink)
        override fun isOneShot() = true
    }
}
