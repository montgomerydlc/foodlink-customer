package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

/** Diisi salah satunya: [produkId] untuk melaporkan produk, [mitraId] untuk melaporkan toko. */
data class LaporanRequest(
    @SerializedName("produk_id") val produkId: Int?,
    @SerializedName("mitra_id") val mitraId: Int?,
    @SerializedName("alasan") val alasan: String,
    @SerializedName("keterangan") val keterangan: String?
)

/** @property kunci nilai yang dikenal server (config/foodlink.php, alasan_laporan) */
enum class AlasanLaporan(val kunci: String, val label: String) {
    TidakLayak("tidak_layak", "Produk kedaluwarsa atau tidak layak konsumsi"),
    TidakSesuai("tidak_sesuai", "Tidak sesuai foto atau deskripsi"),
    TidakBisaDiambil("tidak_bisa_diambil", "Toko tutup atau pesanan tidak bisa diambil"),
    Penipuan("penipuan", "Dugaan penipuan"),
    TidakPantas("tidak_pantas", "Konten tidak pantas"),
    Lainnya("lainnya", "Lainnya")
}
