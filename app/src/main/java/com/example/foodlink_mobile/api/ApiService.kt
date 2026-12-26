package com.example.foodlink_mobile.api

import com.example.foodlink_mobile.data.ApiResponse
import com.example.foodlink_mobile.data.ChatRequest
import com.example.foodlink_mobile.data.ChatResponse
import com.example.foodlink_mobile.data.CheckoutRequest
import com.example.foodlink_mobile.data.CheckoutResponse
import com.example.foodlink_mobile.data.DetailTransaksiResponse
import com.example.foodlink_mobile.data.Halaman
import com.example.foodlink_mobile.data.HitungResponse
import com.example.foodlink_mobile.data.LaporanRequest
import com.example.foodlink_mobile.data.Mitra
import com.example.foodlink_mobile.data.MutasiPoin
import com.example.foodlink_mobile.data.PesanResponse
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.data.Siaran
import com.example.foodlink_mobile.data.Slide
import com.example.foodlink_mobile.data.StatusPesananResponse
import com.example.foodlink_mobile.data.TopUp
import com.example.foodlink_mobile.data.TopUpRequest
import com.example.foodlink_mobile.data.Transaksi
import com.example.foodlink_mobile.data.UlasanRequest
import com.example.foodlink_mobile.data.UlasanTokoResponse
import com.example.foodlink_mobile.data.VoucherResponse
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Isi parameter `token` dengan SessionManager.bearer(). */
interface ApiService {

    // --- AKUN ---

    @FormUrlEncoded
    @POST("api/register")
    fun register(
        @Field("nama_lengkap") nama: String,
        @Field("email") email: String,
        @Field("nomor_telepon") telepon: String?,
        @Field("jenis_kelamin") jenisKelamin: String?,
        @Field("password") pass: String,
        @Field("password_confirmation") passConfirm: String
    ): Call<ApiResponse>

    @FormUrlEncoded
    @POST("api/login")
    fun login(
        @Field("email") email: String,
        @Field("password") pass: String
    ): Call<ApiResponse>

    @FormUrlEncoded
    @POST("api/forgot-password")
    fun lupaSandi(@Field("email") email: String): Call<PesanResponse>

    @POST("api/logout")
    fun logout(@Header("Authorization") token: String): Call<PesanResponse>

    @GET("api/profile")
    fun getProfile(@Header("Authorization") token: String): Call<ApiResponse>

    /** Kolom yang null tidak dikirim, jadi server membiarkan nilainya. */
    @FormUrlEncoded
    @PUT("api/profile/update")
    fun updateProfile(
        @Header("Authorization") token: String,
        @Field("nama_lengkap") nama: String,
        @Field("jenis_kelamin") gender: String?,
        @Field("email") email: String,
        @Field("nomor_telepon") phone: String?,
        @Field("current_password") sandiSaatIni: String?,
        @Field("password") password: String?,
        @Field("password_confirmation") confirm: String?
    ): Call<ApiResponse>

    @FormUrlEncoded
    @POST("api/profile/hapus")
    fun hapusAkun(
        @Header("Authorization") token: String,
        @Field("password") password: String
    ): Call<PesanResponse>

    // --- BERANDA & NOTIFIKASI ---
    // Isinya sama untuk semua pembeli dan disimpan sebentar di jaringan server. Jangan kirim token
    // di sini: permintaan yang membawa token tidak dilayani dari simpanan itu.

    @GET("api/slider")
    fun getSlider(): Call<List<Slide>>

    @GET("api/notifikasi")
    fun getNotifikasi(): Call<List<Siaran>>

    // --- TOKO & PRODUK ---

    @GET("api/mitra")
    fun getMitra(@Header("Authorization") token: String): Call<List<Mitra>>

    @GET("api/mitra/{id}")
    fun getDetailMitra(
        @Header("Authorization") token: String,
        @Path("id") mitraId: Int
    ): Call<Mitra>

    @GET("api/mitra/{id}/produk")
    fun getProdukByMitra(
        @Header("Authorization") token: String,
        @Path("id") mitraId: Int
    ): Call<List<Produk>>

    @GET("api/mitra/{id}/ulasan")
    fun getUlasanToko(
        @Header("Authorization") token: String,
        @Path("id") mitraId: Int,
        @Query("page") halaman: Int
    ): Call<UlasanTokoResponse>

    @GET("api/produk/flashsale")
    fun getFlashSaleProduk(): Call<List<Produk>>

    @GET("api/produk/donasi")
    fun getDonationData(): Call<List<Produk>>

    @GET("api/produk/{id}")
    fun getProduk(@Path("id") produkId: Int): Call<Produk>

    @GET("api/produk/{id}/ulasan")
    fun getUlasanProduk(@Path("id") produkId: Int, @Query("page") halaman: Int): Call<UlasanTokoResponse>

    @POST("api/laporan")
    fun laporkan(@Header("Authorization") token: String, @Body isi: LaporanRequest): Call<PesanResponse>

    @GET("api/vouchers")
    fun getVouchers(
        @Header("Authorization") token: String,
        @Query("mitra_id") mitraId: Int?
    ): Call<VoucherResponse>

    // --- PESANAN ---

    /** Total yang akan ditagih, termasuk voucher, PPN, dan biaya layanan. */
    @POST("api/transaksi/hitung")
    fun hitungBiaya(
        @Header("Authorization") token: String,
        @Body isi: CheckoutRequest
    ): Call<HitungResponse>

    @POST("api/transaksi/checkout")
    fun checkout(
        @Header("Authorization") token: String,
        @Body isi: CheckoutRequest
    ): Call<CheckoutResponse>

    @POST("api/transaksi/checkout-poin")
    fun checkoutPoin(
        @Header("Authorization") token: String,
        @Body isi: CheckoutRequest
    ): Call<CheckoutResponse>

    /** @param belumDiulas isi 1 untuk pesanan yang sudah diambil tetapi belum diulas saja */
    @GET("api/transaksi/history")
    fun getHistory(
        @Header("Authorization") token: String,
        @Query("page") halaman: Int,
        @Query("belum_diulas") belumDiulas: Int? = null
    ): Call<Halaman<Transaksi>>

    @GET("api/transaksi/{kode_transaksi}")
    fun getDetailTransaksi(
        @Header("Authorization") token: String,
        @Path("kode_transaksi") kode: String
    ): Call<DetailTransaksiResponse>

    /** Server ikut menanyakan statusnya ke Midtrans. */
    @GET("api/transaksi/{kode_transaksi}/status")
    fun cekStatusTransaksi(
        @Header("Authorization") token: String,
        @Path("kode_transaksi") kode: String
    ): Call<StatusPesananResponse>

    @POST("api/transaksi/{kode_transaksi}/bayar-poin")
    fun gantiMetodePoin(
        @Header("Authorization") token: String,
        @Path("kode_transaksi") kode: String
    ): Call<PesanResponse>

    @POST("api/transaksi/{kode_transaksi}/batal")
    fun batalkanTransaksi(
        @Header("Authorization") token: String,
        @Path("kode_transaksi") kode: String
    ): Call<PesanResponse>

    @POST("api/transaksi/{kode_transaksi}/ulasan")
    fun kirimUlasan(
        @Header("Authorization") token: String,
        @Path("kode_transaksi") kode: String,
        @Body isi: UlasanRequest
    ): Call<PesanResponse>

    // --- DOMPET ---

    @POST("api/wallet/topup")
    fun buatTopUp(
        @Header("Authorization") token: String,
        @Body isi: TopUpRequest
    ): Call<TopUp>

    @GET("api/wallet/topup")
    fun getTopUp(
        @Header("Authorization") token: String,
        @Query("page") halaman: Int
    ): Call<Halaman<TopUp>>

    /** Server ikut menanyakan statusnya ke Midtrans. */
    @GET("api/wallet/topup/{id}")
    fun cekTopUp(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Call<TopUp>

    @GET("api/wallet/mutasi")
    fun getMutasiPoin(
        @Header("Authorization") token: String,
        @Query("page") halaman: Int
    ): Call<Halaman<MutasiPoin>>

    // --- CHAT AI ---

    @POST("api/chat")
    fun chatWithAi(
        @Header("Authorization") token: String,
        @Body request: ChatRequest
    ): Call<ChatResponse>
}
