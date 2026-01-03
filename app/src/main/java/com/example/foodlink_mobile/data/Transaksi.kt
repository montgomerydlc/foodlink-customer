package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

data class Transaksi(
    @SerializedName("id") val id: Int,
    @SerializedName("kode_transaksi") val kodeTransaksi: String,
    @SerializedName("mitra_nama") val namaToko: String,
    @SerializedName("created_at") val tanggal: String, // Di JSON namanya created_at
    @SerializedName("total_harga") val totalHarga: Int, // Di JSON namanya total_harga
    @SerializedName("status") val status: String,
    @SerializedName("detail_singkat") val detailSingkat: String?
)