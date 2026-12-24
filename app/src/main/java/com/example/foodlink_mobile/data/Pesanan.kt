package com.example.foodlink_mobile.data

import com.google.gson.annotations.SerializedName

/** Nilai status pesanan yang dikirim server. */
object StatusPesanan {
    const val PENDING = "Pending"
    const val PAID = "Paid"
    const val SIAP_DIAMBIL = "Siap Diambil"
    const val SELESAI = "Selesai"
    const val BATAL = "Batal"

    private val LUNAS = setOf(PAID, SIAP_DIAMBIL, SELESAI)

    fun lunas(status: String?): Boolean = status in LUNAS
}

data class CheckoutRequest(
    @SerializedName("items") val items: List<CheckoutItem>,
    @SerializedName("kode_voucher") val kodeVoucher: String? = null
)

data class CheckoutItem(
    @SerializedName("produk_id") val produkId: Int,
    @SerializedName("jumlah") val jumlah: Int,
    @SerializedName("harga_saat_transaksi") val hargaSaatTransaksi: Int = 0
)

data class RincianBiaya(
    @SerializedName("total_produk") val totalProduk: Int,
    @SerializedName("potongan_voucher") val potonganVoucher: Int,
    @SerializedName("kode_voucher") val kodeVoucher: String?,
    @SerializedName("biaya_ppn") val biayaPpn: Int,
    @SerializedName("biaya_layanan") val biayaLayanan: Int,
    @SerializedName("total_bayar") val totalBayar: Int
)

/** Biaya yang akan ditagih, dihitung server sebelum pesanan dibuat. */
data class HitungResponse(
    @SerializedName("rincian_biaya") val rincian: RincianBiaya,
    /** Voucher yang ikut dihitung. null bila tidak ada atau ditolak. */
    @SerializedName("kode_voucher") val kodeVoucher: String?,
    /** Alasan voucher ditolak. */
    @SerializedName("pesan_voucher") val pesanVoucher: String?,
    @SerializedName("poin_saya") val poinSaya: Int
)

/** Mode Midtrans yang dipakai server. */
data class InfoMidtrans(
    @SerializedName("client_key") val clientKey: String?,
    @SerializedName("is_production") val produksi: Boolean
)

/** Semua yang dibutuhkan untuk membuka halaman bayar, sama untuk pesanan dan top up. */
data class TagihanMidtrans(
    val snapToken: String,
    val redirectUrl: String?,
    val midtrans: InfoMidtrans?
) {
    companion object {
        /** @return null bila tidak ada tagihan yang bisa dibuka. */
        fun dari(snapToken: String?, redirectUrl: String?, midtrans: InfoMidtrans?): TagihanMidtrans? =
            if (snapToken.isNullOrBlank()) null else TagihanMidtrans(snapToken, redirectUrl, midtrans)
    }
}

data class CheckoutResponse(
    @SerializedName("message") val message: String?,
    @SerializedName("kode_transaksi") val kodeTransaksi: String?,
    @SerializedName("status") val status: String?,
    @SerializedName("total_bayar") val totalBayar: Int
)

data class StatusPesananResponse(
    @SerializedName("status") val status: String?,
    @SerializedName("kode_transaksi") val kodeTransaksi: String?,
    @SerializedName("total_harga") val totalHarga: Int,
    @SerializedName("alasan_batal") val alasanBatal: String?
)

data class DetailTransaksiResponse(
    @SerializedName("kode_transaksi") val kodeTransaksi: String,
    /** Kode yang ditunjukkan ke kasir. Hanya ada setelah pesanan lunas. */
    @SerializedName("kode_ambil") val kodeAmbil: String?,
    @SerializedName("status") val status: String,
    @SerializedName("metode_pembayaran") val metodePembayaran: String?,

    @SerializedName("mitra_id") val mitraId: Int,
    @SerializedName("mitra_nama") val mitraNama: String?,
    @SerializedName("alamat_mitra") val alamatMitra: String?,
    @SerializedName("telepon_mitra") val teleponMitra: String?,

    @SerializedName("tanggal") val tanggal: String?,
    @SerializedName("waktu_ambil_mulai") val waktuAmbilMulai: String?,
    @SerializedName("waktu_ambil_selesai") val waktuAmbilSelesai: String?,
    @SerializedName("waktu_diambil") val waktuDiambil: String?,
    @SerializedName("alasan_batal") val alasanBatal: String?,

    // Hanya terisi selama pesanan menunggu pembayaran Midtrans.
    @SerializedName("snap_token") val snapToken: String?,
    @SerializedName("redirect_url") val redirectUrl: String?,
    @SerializedName("midtrans") val midtrans: InfoMidtrans?,
    @SerializedName("batas_bayar") val batasBayar: String?,
    /** Dihitung server, jadi jam HP yang salah tidak berpengaruh. */
    @SerializedName("sisa_detik") val sisaDetik: Long?,
    @SerializedName("va_number") val vaNumber: String?,
    @SerializedName("bank") val bank: String?,
    /** Hanya untuk Mandiri: harus diisi bersama nomor tagihannya. */
    @SerializedName("kode_biller") val kodeBiller: String?,
    @SerializedName("payment_type") val paymentType: String?,

    @SerializedName("bisa_dibatalkan") val bisaDibatalkan: Boolean,
    @SerializedName("bisa_diulas") val bisaDiulas: Boolean,
    @SerializedName("ulasan") val ulasan: UlasanRequest?,

    @SerializedName("items") val items: List<DetailItem>,
    @SerializedName("rincian_biaya") val rincianBiaya: RincianBiaya
) {
    val menungguBayar: Boolean get() = status == StatusPesanan.PENDING
    val tagihan: TagihanMidtrans? get() = TagihanMidtrans.dari(snapToken, redirectUrl, midtrans)
}

data class DetailItem(
    @SerializedName("nama_produk") val namaProduk: String,
    @SerializedName("qty") val qty: Int,
    @SerializedName("harga") val harga: Int,
    @SerializedName("subtotal") val subtotal: Int,
    @SerializedName("gambar") val gambar: String?
)
