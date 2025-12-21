package com.example.foodlink.data // Sesuaikan package anda

import com.google.gson.annotations.SerializedName

data class DetailTransaksiResponse(
    @SerializedName("kode_transaksi") val kodeTransaksi: String,
    @SerializedName("status") val status: String,
    @SerializedName("mitra_nama") val namaToko: String,
    @SerializedName("alamat_mitra") val alamatToko: String?,
    @SerializedName("tanggal") val tanggal: String,
    @SerializedName("items") val items: List<ItemDetail>,
    @SerializedName("rincian_biaya") val rincian: RincianBiaya
)

data class ItemDetail(
    @SerializedName("nama_produk") val namaProduk: String,
    @SerializedName("qty") val qty: Int,
    @SerializedName("harga") val harga: Int,
    @SerializedName("subtotal") val subtotal: Int
)

data class RincianBiaya(
    @SerializedName("total_produk") val totalProduk: Int,
    @SerializedName("biaya_layanan") val biayaLayanan: Int,
    @SerializedName("total_bayar") val totalBayar: Int
)

data class DetailWrapper(
    @SerializedName("data") val data: DetailTransaksiResponse
)