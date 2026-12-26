package com.example.foodlink_mobile.data

import android.os.Parcelable
import com.example.foodlink_mobile.utils.Berlokasi
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
data class Produk(
    @SerializedName("produk_id") val produkId: Int,
    @SerializedName("nama_produk") val namaProduk: String,
    @SerializedName("deskripsi") val deskripsi: String?,
    @SerializedName("harga_diskon") val hargaDiskon: Int,
    @SerializedName("harga_normal") val hargaNormal: Int,
    @SerializedName("harga_jual") private val hargaJual: Int?,
    @SerializedName("stok_tersisa") val stok: Int,
    @SerializedName("foto_produk") val fotoUrl: String?,

    @SerializedName("waktu_kadaluarsa") val waktuKadaluarsa: String?,
    @SerializedName("waktu_ambil_mulai") val waktuAmbilMulai: String?,
    @SerializedName("waktu_ambil_selesai") val waktuAmbilSelesai: String?,
    @SerializedName("tipe_penawaran") val tipePenawaran: String?,

    @SerializedName("nama_toko") val namaToko: String?,
    @SerializedName("mitra_id") val mitraId: Int,

    /** Hanya dikirim di halaman detail produk. */
    @SerializedName("kategori") val kategori: String? = null,
    @SerializedName("terjual") val terjual: Int = 0,
    /** Letak tokonya. */
    @SerializedName("latitude") override val latitude: Double? = null,
    @SerializedName("longitude") override val longitude: Double? = null
) : Parcelable, Berlokasi {

    /** Harga yang ditagih server: harga diskon bila ada, kalau tidak harga normal. */
    val harga: Int
        get() = hargaJual ?: if (hargaDiskon > 0) hargaDiskon else hargaNormal
}
