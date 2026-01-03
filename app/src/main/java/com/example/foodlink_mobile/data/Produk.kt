package com.example.foodlink_mobile.data

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
data class Produk(
    @SerializedName("produk_id") val produkId: Int,
    @SerializedName("nama_produk") val namaProduk: String,
    @SerializedName("deskripsi") val deskripsi: String,

    // Pastikan tipe data Double agar akurat untuk mata uang
    @SerializedName("harga_diskon") val hargaDiskon: Int,
    @SerializedName("harga_normal") val hargaNormal: Int, // Kolom baru dari SQL

    @SerializedName("stok_tersisa") val stok: Int,
    @SerializedName("foto_produk") val fotoUrl: String?,

    // Field tambahan hasil JOIN tabel Mitra
    @SerializedName("nama_toko") val namaToko: String?,
    @SerializedName("mitra_id") val mitraId: Int
) : Parcelable