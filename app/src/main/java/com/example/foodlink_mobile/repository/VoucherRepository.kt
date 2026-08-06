package com.example.foodlink_mobile.repository

import com.example.foodlink_mobile.api.ApiService
import com.example.foodlink_mobile.data.CekVoucherRequest
import com.example.foodlink_mobile.data.CekVoucherResponse
import com.example.foodlink_mobile.data.VoucherResponse
import com.example.foodlink_mobile.utils.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class VoucherRepository(private val apiService: ApiService) {

    suspend fun getVouchers(token: String, mitraId: Int? = null): Resource<VoucherResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getVouchersSuspend("Bearer $token", mitraId)
                if (response.isSuccessful) {
                    Resource.Success(response.body()!!)
                } else {
                    val errorMsg = JSONObject(response.errorBody()?.string() ?: "").optString("message", "Gagal mengambil data voucher")
                    Resource.Error(errorMsg, response.code())
                }
            } catch (e: Exception) {
                Resource.Error(e.message ?: "Terjadi kesalahan jaringan")
            }
        }
    }

    suspend fun cekVoucher(token: String, request: CekVoucherRequest): Resource<CekVoucherResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.cekVoucherSuspend("Bearer $token", request)
                if (response.isSuccessful) {
                    Resource.Success(response.body()!!)
                } else {
                    val errorMsg = JSONObject(response.errorBody()?.string() ?: "").optString("message", "Kode voucher tidak valid")
                    Resource.Error(errorMsg, response.code())
                }
            } catch (e: Exception) {
                Resource.Error(e.message ?: "Terjadi kesalahan jaringan")
            }
        }
    }
}
