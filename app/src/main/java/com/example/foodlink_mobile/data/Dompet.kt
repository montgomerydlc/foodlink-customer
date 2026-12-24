package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

data class TopUpRequest(
    @SerializedName("amount") val jumlah: Int
)

data class TopUp(
    @SerializedName("topup_id") val id: String,
    @SerializedName("jumlah") val jumlah: Int,
    @SerializedName("poin_didapat") val poinDidapat: Int,
    /** pending, success, atau failed. */
    @SerializedName("status") val status: String?,
    @SerializedName("waktu") val waktu: String?,
    @SerializedName("batas_bayar") val batasBayar: String?,
    @SerializedName("snap_token") val snapToken: String?,
    @SerializedName("redirect_url") val redirectUrl: String?,
    @SerializedName("midtrans") val midtrans: InfoMidtrans?,
    /** Hanya dikirim saat menanyakan status satu top up. */
    @SerializedName("poin_sekarang") val poinSekarang: Int?
) {
    val menunggu: Boolean get() = status == "pending"
    val berhasil: Boolean get() = status == "success"
    val tagihan: TagihanMidtrans? get() = TagihanMidtrans.dari(snapToken, redirectUrl, midtrans)
}

/** Satu catatan keluar masuk poin. */
data class MutasiPoin(
    @SerializedName("id") val id: Int,
    @SerializedName("tipe") val tipe: String?,
    /** Negatif bila poin berkurang. */
    @SerializedName("jumlah") val jumlah: Int,
    @SerializedName("saldo_sesudah") val saldoSesudah: Int,
    @SerializedName("keterangan") val keterangan: String?,
    @SerializedName("waktu") val waktu: String?
)
