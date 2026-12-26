package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

data class UlasanRequest(
    @SerializedName("rating") val rating: Int,
    @SerializedName("komentar") val komentar: String?
)

data class UlasanToko(
    @SerializedName("id") val id: Int,
    @SerializedName("nama") val nama: String?,
    @SerializedName("rating") val rating: Int,
    @SerializedName("komentar") val komentar: String?,
    @SerializedName("waktu") val waktu: String?
)

data class JumlahPerBintang(
    @SerializedName("bintang") val bintang: Int,
    @SerializedName("jumlah") val jumlah: Int
)

/** Bentuknya sama untuk ulasan sebuah toko dan ulasan sebuah produk. */
data class UlasanTokoResponse(
    @SerializedName("rating") val rating: Double?,
    @SerializedName("jumlah_ulasan") val jumlahUlasan: Int,
    @SerializedName("per_bintang") val perBintang: List<JumlahPerBintang>?,
    @SerializedName("ulasan") val ulasan: Halaman<UlasanToko>?
)
