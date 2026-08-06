package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName
import android.os.Parcelable
import kotlinx.parcelize.Parcelize

data class VoucherResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: List<VoucherModel>?
)

@Parcelize
data class VoucherModel(
    @SerializedName("id") val id: Int,
    @SerializedName("mitra_id") val mitraId: Int,
    @SerializedName("nama_voucher") val namaVoucher: String,
    @SerializedName("kode_voucher") val kodeVoucher: String,
    @SerializedName("tipe_potongan") val tipePotongan: String,
    @SerializedName("nilai_potongan") val nilaiPotongan: String,
    @SerializedName("alokasi") val alokasi: String?,
    @SerializedName("produk_id") val produkId: Int?,
    @SerializedName("minimal_belanja") val minimalBelanja: Int,
    @SerializedName("kuota") val kuota: Int,
    @SerializedName("tanggal_mulai") val tanggalMulai: String?,
    @SerializedName("tanggal_selesai") val tanggalSelesai: String?,
    @SerializedName("status") val status: String?,
    @SerializedName("mitra") val mitra: MitraModel?,
    @SerializedName("nominal_potongan_dihitung") val nominalPotonganDihitung: Int? = null
) : Parcelable

@Parcelize
data class MitraModel(
    @SerializedName("mitra_id") val id: Int,
    @SerializedName("nama_mitra") val nama: String,
    @SerializedName("logo_mitra") val logo: String?
) : Parcelable

data class CekVoucherRequest(
    @SerializedName("kode_voucher") val kodeVoucher: String,
    @SerializedName("mitra_id") val mitraId: Int,
    @SerializedName("total_belanja") val totalBelanja: Double
)

data class CekVoucherResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: VoucherModel?
)

// Tambahan model untuk Apply Voucher di PaymentActivity (Opsional jika masih digunakan)
data class ApplyVoucherRequest(
    @SerializedName("kode_voucher") val kode: String,
    @SerializedName("mitra_id") val mitraId: Int,
    @SerializedName("total_belanja") val totalBelanja: Int,
    @SerializedName("items") val items: List<Int>
)

data class ApplyVoucherResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("diskon") val diskon: Int?,
    @SerializedName("voucher") val voucher: VoucherModel?
)
