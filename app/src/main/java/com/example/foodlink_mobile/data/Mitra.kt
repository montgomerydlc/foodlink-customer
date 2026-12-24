package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

data class Mitra(
    @SerializedName("mitra_id") val id: Long,
    @SerializedName("nama_mitra") val nama: String,
    @SerializedName("alamat") val alamat: String?,
    @SerializedName("deskripsi") val deskripsi: String?,
    @SerializedName("telepon") val telepon: String?,
    @SerializedName("logo_mitra") val foto: String?,
    @SerializedName("jam_buka") val jamBuka: String?,
    @SerializedName("jam_tutup") val jamTutup: String?,
    /** Rata-rata ulasan pembeli. null selama belum ada yang mengulas. */
    @SerializedName("rating") val rating: Double?,
    @SerializedName("jumlah_ulasan") val jumlahUlasan: Int = 0
)
