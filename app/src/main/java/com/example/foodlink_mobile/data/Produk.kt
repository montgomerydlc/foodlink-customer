package com.example.foodlink_mobile.data

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize // Pastikan import ini manual jika tidak otomatis

@Parcelize // 1. Tambahkan ini
data class Produk(
    @SerializedName("produk_id") val produkId: Int,
    @SerializedName("nama_produk") val namaProduk: String,
    @SerializedName("deskripsi") val deskripsi: String,
    @SerializedName("harga_diskon") val hargaPoin: Int,
    @SerializedName("stok_tersisa") val stok: Int,
    @SerializedName("foto_produk") val fotoUrl: String?
) : Parcelable // 2. Tambahkan ini