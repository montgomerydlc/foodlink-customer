package com.example.foodlink_mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.data.CekVoucherRequest
import com.example.foodlink_mobile.data.CekVoucherResponse
import com.example.foodlink_mobile.data.VoucherResponse
import com.example.foodlink_mobile.repository.VoucherRepository
import com.example.foodlink_mobile.utils.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class VoucherViewModel(private val repository: VoucherRepository) : ViewModel() {

    private val _vouchers = MutableStateFlow<Resource<VoucherResponse>>(Resource.Loading)
    val vouchers: StateFlow<Resource<VoucherResponse>> = _vouchers

    private val _cekVoucherResult = MutableStateFlow<Resource<CekVoucherResponse>?>(null)
    val cekVoucherResult: StateFlow<Resource<CekVoucherResponse>?> = _cekVoucherResult

    fun getVouchers(token: String, mitraId: Int? = null) {
        viewModelScope.launch {
            _vouchers.value = Resource.Loading
            _vouchers.value = repository.getVouchers(token, mitraId)
        }
    }

    fun cekVoucher(token: String, request: CekVoucherRequest) {
        viewModelScope.launch {
            _cekVoucherResult.value = Resource.Loading
            _cekVoucherResult.value = repository.cekVoucher(token, request)
        }
    }
    
    fun resetCekVoucher() {
        _cekVoucherResult.value = null
    }
}
