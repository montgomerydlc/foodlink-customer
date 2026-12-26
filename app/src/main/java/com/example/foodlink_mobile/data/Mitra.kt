package com.example.foodlink_mobile.data

import com.example.foodlink_mobile.utils.Berlokasi
import com.google.gson.annotations.SerializedName

data class Mitra(
    @SerializedName("mitra_id") val id: Long,
    @SerializedName("nama_mitra") val nama: String,
    @SerializedName("alamat") val alamat: String?,
    @SerializedName("deskripsi") val deskripsi: String?,
    @SerializedName("telepon") val telepon: String?,
    @SerializedName("logo_mitra") val foto: String?,
    /** Foto lebar di atas halaman toko. */
    @SerializedName("foto_header") val fotoHeader: String?,
    @SerializedName("kategori") val kategori: String?,
    @SerializedName("jam_buka") val jamBuka: String?,
    @SerializedName("jam_tutup") val jamTutup: String?,
    /** Rata-rata ulasan pembeli. null selama belum ada yang mengulas. */
    @SerializedName("rating") val rating: Double?,
    @SerializedName("jumlah_ulasan") val jumlahUlasan: Int = 0,
    /** Jumlah barang yang sudah terjual di toko ini. */
    @SerializedName("terjual") val terjual: Int = 0,
    @SerializedName("latitude") override val latitude: Double?,
    @SerializedName("longitude") override val longitude: Double?
) : Berlokasi
