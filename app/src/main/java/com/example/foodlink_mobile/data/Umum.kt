package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

/** Jawaban yang hanya berisi pesan, misalnya setelah keluar atau membatalkan pesanan. */
data class PesanResponse(
    @SerializedName("message") val message: String?
)

/** Daftar yang dikirim server per halaman. */
data class Halaman<T>(
    @SerializedName("data") val data: List<T>?,
    @SerializedName("current_page") val halaman: Int,
    @SerializedName("last_page") val halamanTerakhir: Int,
    @SerializedName("total") val total: Int
) {
    val isi: List<T> get() = data.orEmpty()
    val adaLagi: Boolean get() = halaman < halamanTerakhir
}
