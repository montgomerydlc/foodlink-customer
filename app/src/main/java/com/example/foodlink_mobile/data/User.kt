package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

data class User(
    @SerializedName("user_id") val userId: Int,
    @SerializedName("nama_lengkap") val namaLengkap: String?,
    @SerializedName("email") val email: String?,
    @SerializedName("jenis_kelamin") val jenisKelamin: String?,
    @SerializedName("nomor_telepon") val nomorTelepon: String?,
    @SerializedName("foto_profil") val fotoProfil: String?,
    @SerializedName("poin_reward") val poin: Int = 0
)

/** Jawaban masuk, daftar, dan profil. Token hanya ada saat masuk dan daftar. */
data class ApiResponse(
    @SerializedName("message") val message: String?,
    @SerializedName("user") val user: User?,
    @SerializedName("token") val token: String?
)
