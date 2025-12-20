package com.example.foodlink_mobile.data
import com.google.gson.annotations.SerializedName

data class Produk(
    @SerializedName("produk_id") val produkId: Int,
    @SerializedName("nama_produk") val namaProduk: String,
    @SerializedName("deskripsi") val deskripsi: String,
    @SerializedName("harga_diskon") val hargaPoin: Int,
    @SerializedName("stok_tersisa") val stok: Int,
    @SerializedName("foto_produk") val fotoUrl: String?
)