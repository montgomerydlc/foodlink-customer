package com.example.foodlink_mobile

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.foodlink_mobile.adapter.VoucherAdapter
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.repository.VoucherRepository
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.viewmodel.VoucherViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class VoucherActivity : AppCompatActivity() {

    private lateinit var rvVoucher: RecyclerView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmpty: TextView
    private lateinit var sessionManager: SessionManager
    private lateinit var viewModel: VoucherViewModel
    private lateinit var adapter: VoucherAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_voucher)

        sessionManager = SessionManager(this)
        setupViewModel()
        setupUI()
        observeData()

        val token = sessionManager.getToken()
        if (token != null) {
            val mitraId = intent.getIntExtra("MITRA_ID", -1).takeIf { it != -1 }
            viewModel.getVouchers(token, mitraId)
        } else {
            Toast.makeText(this, "Sesi berakhir, silakan login kembali", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun setupViewModel() {
        val repository = VoucherRepository(ApiClient.instance)
        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return VoucherViewModel(repository) as T
            }
        }
        viewModel = ViewModelProvider(this, factory)[VoucherViewModel::class.java]
    }

    private fun setupUI() {
        val btnBack = findViewById<CardView>(R.id.btnBack)
        rvVoucher = findViewById(R.id.rvVoucher)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        progressBar = findViewById(R.id.progressBar)
        tvEmpty = findViewById(R.id.tvEmpty)

        btnBack.setOnClickListener { finish() }

        adapter = VoucherAdapter(emptyList()) { voucher ->
            // Logic saat tombol "Gunakan" diklik
            Toast.makeText(this, "Voucher ${voucher.kodeVoucher} dipilih", Toast.LENGTH_SHORT).show()
            // Anda bisa mengirim balik ke PaymentActivity menggunakan setResult
            intent.putExtra("SELECTED_VOUCHER_CODE", voucher.kodeVoucher)
            setResult(RESULT_OK, intent)
            finish()
        }

        rvVoucher.layoutManager = LinearLayoutManager(this)
        rvVoucher.adapter = adapter

        swipeRefresh.setOnRefreshListener {
            val token = sessionManager.getToken()
            if (token != null) {
                val mitraId = intent.getIntExtra("MITRA_ID", -1).takeIf { it != -1 }
                viewModel.getVouchers(token, mitraId)
            }
            swipeRefresh.isRefreshing = false
        }
    }

    private fun observeData() {
        lifecycleScope.launch {
            viewModel.vouchers.collectLatest { resource ->
                when (resource) {
                    is Resource.Loading -> {
                        progressBar.visibility = View.VISIBLE
                        tvEmpty.visibility = View.GONE
                    }
                    is Resource.Success -> {
                        progressBar.visibility = View.GONE
                        val data = resource.data.data ?: emptyList()
                        if (data.isEmpty()) {
                            tvEmpty.visibility = View.VISIBLE
                            adapter.setData(emptyList())
                        } else {
                            tvEmpty.visibility = View.GONE
                            adapter.setData(data)
                        }
                    }
                    is Resource.Error -> {
                        progressBar.visibility = View.GONE
                        Toast.makeText(this@VoucherActivity, resource.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}
