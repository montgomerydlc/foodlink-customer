package com.example.foodlink_mobile.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    // GANTI DENGAN IP LAPTOP ANDA SAAT INI
    // Soal '/api/', lihat penjelasan saya di bawah kode ini
    const val BASE_URL = "https://laney-rebarbative-drake.ngrok-free.dev/"

    val instance: ApiService by lazy {

        // Interceptor ini WAJIB agar Laravel mengirim JSON saat Error/Validasi Gagal
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val original = chain.request()
                val requestBuilder = original.newBuilder()
                    .header("Accept", "application/json") // <--- INI KUNCINYA

                val request = requestBuilder.build()
                chain.proceed(request)
            }
            // Logging agar Anda bisa lihat error di Logcat (Opsional tapi sangat disarankan)
            .addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY))
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client) // <--- Pasang clientnya
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        retrofit.create(ApiService::class.java)
    }
}