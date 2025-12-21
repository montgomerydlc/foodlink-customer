package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

data class Transaksi(
    @SerializedName("id") val id: Int,
    @SerializedName("kode_transaksi") val kodeTransaksi: String,
    @SerializedName("total_harga") val totalHarga: Int,
    @SerializedName("status") val status: String, // "PENDING", "SUKSES", "GAGAL"
    @SerializedName("created_at") val tanggal: String,
    @SerializedName("mitra_nama") val namaToko: String?,
    @SerializedName("detail_singkat") val detailSingkat: String? // Contoh: "Roti Bakar, Kopi..."
)