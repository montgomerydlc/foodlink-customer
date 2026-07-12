package com.example.foodlink_mobile.data
import com.google.gson.annotations.SerializedName

data class User(
    @SerializedName("user_id") val userId: Int,
    @SerializedName("nama_lengkap") val namaLengkap: String,
    @SerializedName("email") val email: String,
    @SerializedName("jenis_kelamin") val jenisKelamin: String?,
    @SerializedName("nomor_telepon") val nomorTelepon: String?,
    @SerializedName("poin_reward") val poin: Int = 0
)