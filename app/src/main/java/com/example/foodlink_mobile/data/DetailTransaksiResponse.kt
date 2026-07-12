package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

data class DetailTransaksiResponse(
    @SerializedName("kode_transaksi")
    val kodeTransaksi: String,

    @SerializedName("status")
    val status: String,

    @SerializedName("metode_pembayaran")
    val metodePembayaran: String?,

    @SerializedName("mitra_nama")
    val mitraNama: String,

    @SerializedName("alamat_mitra")
    val alamatMitra: String,

    @SerializedName("tanggal")
    val tanggal: String,

    // Info bayar ulang — hanya ada jika status Pending & Midtrans
    @SerializedName("snap_token")
    val snapToken: String?,

    @SerializedName("batas_bayar")
    val batasBayar: String?,

    @SerializedName("va_number")
    val vaNumber: String?,

    @SerializedName("bank")
    val bank: String?,

    @SerializedName("payment_type")
    val paymentType: String?,

    @SerializedName("items")
    val items: List<DetailItem>,

    @SerializedName("rincian_biaya")
    val rincianBiaya: RincianBiaya
)

data class DetailItem(
    @SerializedName("nama_produk")
    val namaProduk: String,

    @SerializedName("qty")
    val qty: Int,

    @SerializedName("harga")
    val harga: Int,

    @SerializedName("subtotal")
    val subtotal: Int,

    @SerializedName("gambar")
    val gambar: String?
)

data class RincianBiaya(
    @SerializedName("total_produk")
    val totalProduk: Int,

    @SerializedName("biaya_ppn")
    val biayaPpn: Int,

    @SerializedName("biaya_layanan")
    val biayaLayanan: Int,

    @SerializedName("total_bayar")
    val totalBayar: Int
)