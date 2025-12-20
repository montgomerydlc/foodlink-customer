package com.example.foodlink_mobile

import android.content.Context
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.api.CheckoutItem
import com.example.foodlink_mobile.api.CheckoutRequest
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.data.User
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ProdukActivity : AppCompatActivity() {

    private lateinit var produkAdapter: ProdukAdapter
    private lateinit var tvPoinUser: TextView
    private lateinit var tvSapaanUser: TextView // <-- 1. TAMBAHKAN VARIABEL INI
    private var authToken: String? = null
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_produk)

        tvSapaanUser = findViewById(R.id.tvSapaanUser) // <-- 2. TEMUKAN VIEW-NYA
        tvPoinUser = findViewById(R.id.tvPoinUser)
        val rvProduk = findViewById<RecyclerView>(R.id.rvProduk)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)

        loadToken()
        setupRecyclerView(rvProduk)

        swipeRefreshLayout.isRefreshing = true
        fetchProduk()
        fetchUserProfile()

        swipeRefreshLayout.setOnRefreshListener {
            fetchProduk()
            fetchUserProfile()
        }
    }

    private fun loadToken() {
        val sharedPref = getSharedPreferences("foodlink_prefs", Context.MODE_PRIVATE)
        authToken = sharedPref.getString("AUTH_TOKEN", null)
    }

    private fun setupRecyclerView(rv: RecyclerView) {
        produkAdapter = ProdukAdapter { produk ->
            beliProduk(produk)
        }
        rv.adapter = produkAdapter
        rv.layoutManager = LinearLayoutManager(this)
    }

    private fun fetchProduk() {
        ApiClient.instance.getAllProduk().enqueue(object : Callback<List<Produk>> {
            override fun onResponse(call: Call<List<Produk>>, response: Response<List<Produk>>) {
                if (response.isSuccessful) {
                    produkAdapter.setProduk(response.body() ?: emptyList())
                }
                swipeRefreshLayout.isRefreshing = false
            }

            override fun onFailure(call: Call<List<Produk>>, t: Throwable) {
                Toast.makeText(this@ProdukActivity, "Gagal memuat produk", Toast.LENGTH_SHORT).show()
                swipeRefreshLayout.isRefreshing = false
            }
        })
    }

    private fun fetchUserProfile() {
        if (authToken == null) {
            swipeRefreshLayout.isRefreshing = false
            return
        }

        ApiClient.instance.getProfile("Bearer $authToken").enqueue(object: Callback<User> {
            override fun onResponse(call: Call<User>, response: Response<User>) {
                if (response.isSuccessful) {
                    val user = response.body()

                    // --- 3. PERBARUI KEDUA TEXTVIEW ---
                    tvPoinUser.text = "Poin Anda: ${user?.poin ?: 0}"
                    // Ambil nama dari API (misal: "John Doe")
                    tvSapaanUser.text = "Halo, ${user?.namaLengkap ?: "User"}!"
                    // ---------------------------------
                }
            }
            override fun onFailure(call: Call<User>, t: Throwable) {
                // Jika gagal, tampilkan sapaan default
                tvSapaanUser.text = "Halo, User!"
            }
        })
    }

    private fun beliProduk(produk: Produk) {
        if (authToken == null) {
            Toast.makeText(this, "Silakan login ulang", Toast.LENGTH_SHORT).show()
            return
        }

        val item = CheckoutItem(produkId = produk.produkId, jumlah = 1)
        val requestBody = CheckoutRequest(items = listOf(item))

        swipeRefreshLayout.isRefreshing = true

        ApiClient.instance.checkout("Bearer $authToken", requestBody)
            .enqueue(object : Callback<Map<String, Any>> {
                override fun onResponse(call: Call<Map<String, Any>>, response: Response<Map<String, Any>>) {
                    if (response.isSuccessful) {
                        Toast.makeText(this@ProdukActivity, "Pembelian Berhasil!", Toast.LENGTH_LONG).show()
                        fetchUserProfile()
                        fetchProduk()
                    } else {
                        Toast.makeText(this@ProdukActivity, "Pembelian Gagal (Cek Poin/Stok)", Toast.LENGTH_SHORT).show()
                        swipeRefreshLayout.isRefreshing = false
                    }
                }
                override fun onFailure(call: Call<Map<String, Any>>, t: Throwable) {
                    Toast.makeText(this@ProdukActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    swipeRefreshLayout.isRefreshing = false
                }
            })
    }
}