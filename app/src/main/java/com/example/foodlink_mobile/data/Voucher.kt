package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

data class VoucherResponse(
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: List<VoucherModel>?
)

data class VoucherModel(
    @SerializedName("id") val id: Int,
    @SerializedName("mitra_id") val mitraId: Int,
    @SerializedName("nama_voucher") val namaVoucher: String,
    @SerializedName("kode_voucher") val kodeVoucher: String,
    /** "persentase" atau "nominal". */
    @SerializedName("tipe_potongan") val tipePotongan: String?,
    /** Teks dengan dua desimal, misalnya "10.00". */
    @SerializedName("nilai_potongan") val nilaiPotongan: String?,
    @SerializedName("minimal_belanja") val minimalBelanja: Int,
    /** 0 berarti tanpa batas. */
    @SerializedName("kuota") val kuota: Int,
    @SerializedName("sisa_kuota") val sisaKuota: Int?,
    @SerializedName("tanggal_selesai") val tanggalSelesai: String?,
    @SerializedName("mitra") val mitra: MitraVoucher?,
    /** Terisi bila voucher hanya berlaku untuk satu produk. */
    @SerializedName("produk") val produk: ProdukVoucher?
)

data class MitraVoucher(
    @SerializedName("mitra_id") val id: Int,
    @SerializedName("nama_mitra") val nama: String?
)

data class ProdukVoucher(
    @SerializedName("produk_id") val id: Int,
    @SerializedName("nama_produk") val nama: String?
)
