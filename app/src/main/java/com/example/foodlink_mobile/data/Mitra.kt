package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

data class Mitra(
    @SerializedName("mitra_id") // Sesuai kolom DB: mitra_id
    val id: Long,

    @SerializedName("nama_mitra") // Sesuai kolom DB: nama_mitra
    val nama: String,

    @SerializedName("alamat") // Sesuai kolom DB: alamat
    val alamat: String,

    @SerializedName("logo_mitra") // Sesuai kolom DB: logo_mitra
    val foto: String?,

    @SerializedName("jam_buka") // Tambahan (Opsional) sesuai DB
    val jamBuka: String?,

    @SerializedName("jam_tutup") // Tambahan (Opsional) sesuai DB
    val jamTutup: String?
) {

    val rating: Double
        get() = 4.5
}