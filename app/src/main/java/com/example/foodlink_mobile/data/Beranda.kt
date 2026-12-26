package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

/** Gambar geser di beranda. Diisi superadmin, atau mitra setelah disetujui superadmin. */
data class Slide(
    @SerializedName("id") val id: Int,
    @SerializedName("judul") val judul: String,
    @SerializedName("deskripsi") val deskripsi: String?,
    @SerializedName("gambar") val gambar: String?,
    /** null bila dari FoodLink, bukan dari sebuah toko. */
    @SerializedName("mitra_id") val mitraId: Int?,
    @SerializedName("nama_toko") val namaToko: String?
)

/** Notifikasi dari superadmin, admin, atau mitra. */
data class Siaran(
    @SerializedName("id") val id: Int,
    @SerializedName("judul") val judul: String,
    @SerializedName("isi") val isi: String,
    @SerializedName("pengirim") val pengirim: String?,
    @SerializedName("mitra_id") val mitraId: Int?,
    /** Sudah berupa teks siap tampil, misalnya "26 Des 2026, 16:51". */
    @SerializedName("waktu") val waktu: String?
)
