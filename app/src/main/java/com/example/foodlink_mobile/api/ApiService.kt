package com.example.foodlink_mobile.api

import com.example.foodlink_mobile.data.ApiResponse
import com.example.foodlink_mobile.data.HistoryResponse
import com.example.foodlink_mobile.data.Mitra
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.data.Transaksi
import com.example.foodlink_mobile.data.User
import com.example.foodlink_mobile.data.DetailTransaksiResponse
import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.http.*

interface ApiService {

    @FormUrlEncoded
    @POST("api/register")
    fun register(
        @Field("nama_lengkap") nama: String,
        @Field("email") email: String,
        @Field("password") pass: String,
        @Field("password_confirmation") passConfirm: String
    ): Call<ApiResponse>

    @FormUrlEncoded
    @POST("api/login")
    fun login(
        @Field("email") email: String,
        @Field("password") pass: String
    ): Call<ApiResponse>

    @GET("api/mitra") // Pastikan di Laravel route-nya: Route::get('/mitra', ...)
    fun getMitra(
        @Header("Authorization") token: String
    ): Call<List<Mitra>>

    @GET("api/produk")
    fun getAllProduk(): Call<List<Produk>>

    @GET("api/profile")
    fun getProfile(
        @Header("Authorization") token: String
    ): Call<ApiResponse>

    @FormUrlEncoded
    @PUT("api/profile/update") // Ganti POST menjadi PUT
    fun updateProfile(
        @Header("Authorization") token: String,
        @Field("nama_lengkap") nama: String,
        @Field("jenis_kelamin") gender: String,
        @Field("email") email: String,
        @Field("nomor_telepon") phone: String,
        @Field("password") password: String?,
        @Field("password_confirmation") confirm: String?
    ): Call<ApiResponse>

    @GET("api/mitra/{id}/produk")
    fun getProdukByMitra(
        @Header("Authorization") token: String,
        @Path("id") mitraId: Int
    ): Call<List<Produk>>

    @POST("api/transaksi/checkout")
    fun checkout(
        @Header("Authorization") token: String,
        @Body items: CheckoutRequest
    ): Call<Map<String, Any>>

    // Tambahkan endpoint ini di ApiService.kt
// (di bawah endpoint checkout yang sudah ada)

    @POST("api/transaksi/checkout-poin")
    fun checkoutPoin(
        @Header("Authorization") token: String,
        @Body items: CheckoutRequest
    ): Call<Map<String, Any>>

    // Cek status transaksi (polling manual dari PaymentActivity)
    @GET("api/transaksi/{kode_transaksi}/status")
    fun cekStatusTransaksi(
        @Header("Authorization") token: String,
        @Path("kode_transaksi") kode: String
    ): Call<Map<String, Any>>

    // Ganti metode bayar transaksi Pending ke Poin
    @POST("api/transaksi/{kode_transaksi}/bayar-poin")
    fun gantiMetodePoin(
        @Header("Authorization") token: String,
        @Path("kode_transaksi") kode: String
    ): Call<Map<String, Any>>

    // Batalkan transaksi
    @POST("api/transaksi/{kode_transaksi}/batal")
    fun batalkanTransaksi(
        @Header("Authorization") token: String,
        @Path("kode_transaksi") kode: String
    ): Call<Map<String, Any>>

    @GET("api/transaksi/history")
    fun getHistory(@Header("Authorization") token: String): Call<HistoryResponse>

    @GET("api/transaksi/{kode_transaksi}")
    fun getDetailTransaksi(
        @Header("Authorization") token: String,
        @Path("kode_transaksi") kode: String
    ): Call<DetailTransaksiResponse>

    @GET("api/produk/flashsale")
    fun getFlashSaleProduk(): Call<List<Produk>>

    @GET("api/produk/donasi")
    fun getDonationData(): Call<List<Produk>>
}

data class CheckoutRequest(val items: List<CheckoutItem>)
data class CheckoutItem(
    @SerializedName("produk_id") val produkId: Int,
    val jumlah: Int
)