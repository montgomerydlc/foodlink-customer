package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

/** Satu baris di Riwayat. */
data class Transaksi(
    @SerializedName("id") val id: Int,
    @SerializedName("kode_transaksi") val kodeTransaksi: String,
    @SerializedName("mitra_nama") val namaToko: String?,
    @SerializedName("waktu") val waktu: String?,
    @SerializedName("total_harga") val totalHarga: Int,
    /** SUKSES, GAGAL, atau PENDING. */
    @SerializedName("status") val status: String?,
    /** Status sebenarnya di server: Pending, Paid, Siap Diambil, Selesai, atau Batal. */
    @SerializedName("status_pesanan") val statusPesanan: String?,
    @SerializedName("detail_singkat") val detailSingkat: String?,
    @SerializedName("bisa_diulas") val bisaDiulas: Boolean = false
)
