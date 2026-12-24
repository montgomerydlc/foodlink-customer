package com.example.foodlink_mobile.api

import com.example.foodlink_mobile.data.PesanResponse
import com.example.foodlink_mobile.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/**
 * Keluar dari akun: tokennya dicabut di server, lalu datanya dihapus dari HP.
 *
 * Jawaban server tidak ditunggu, karena pengguna harus tetap bisa keluar saat tidak ada internet.
 */
fun SessionManager.keluar() {
    ApiClient.instance.logout(bearer()).enqueue(object : Callback<PesanResponse> {
        override fun onResponse(call: Call<PesanResponse>, response: Response<PesanResponse>) = Unit
        override fun onFailure(call: Call<PesanResponse>, t: Throwable) = Unit
    })
    logout()
}
