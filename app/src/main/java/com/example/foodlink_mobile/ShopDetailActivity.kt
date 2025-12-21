package com.example.foodlink_mobile.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.example.foodlink_mobile.adapter.ProdukAdapter
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.databinding.ActivityShopDetailBinding
import com.example.foodlink_mobile.utils.SessionManager // <--- 1. PENTING: Import SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.util.Locale

class ShopDetailActivity : AppCompatActivity() {

    // Setup ViewBinding
    private lateinit var binding: ActivityShopDetailBinding

    // Variabel untuk menyimpan data keranjang sementara
    private val cartList = mutableListOf<Produk>()

    // Variabel ID Mitra
    private var mitraId: Int = 0

    // 2. Tambahkan variabel SessionManager
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityShopDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 3. Inisialisasi SessionManager
        sessionManager = SessionManager(this)

        // --- A. AMBIL DATA DARI INTENT ---
        mitraId = intent.getIntExtra("MITRA_ID", 0)
        val mitraName = intent.getStringExtra("MITRA_NAME") ?: "Detail Toko"

        // Set UI Header
        binding.tvNamaToko.text = mitraName
        binding.btnBack.setOnClickListener { finish() }

        // --- B. SETUP RECYCLERVIEW ---
        binding.rvProduk.layoutManager = GridLayoutManager(this, 2)

        // --- C. PANGGIL API (Hanya jika ID valid) ---
        if (mitraId != 0) {
            loadProducts()
        } else {
            Toast.makeText(this, "ID Toko tidak ditemukan", Toast.LENGTH_SHORT).show()
        }

        // --- D. KLIK TOMBOL KERANJANG (Checkout) ---
        binding.layoutCartBar.setOnClickListener {
            val intent = Intent(this, PaymentActivity::class.java)
            intent.putParcelableArrayListExtra("DATA_KERANJANG", ArrayList(cartList))
            startActivity(intent)
        }
    }

    private fun loadProducts() {
        // 4. AMBIL TOKEN DARI SESSION
        val token = sessionManager.getToken()

        // Cek Token
        if (token == null) {
            Toast.makeText(this, "Sesi habis, silakan login kembali", Toast.LENGTH_SHORT).show()
            // Opsional: Redirect ke LoginActivity
            return
        }

        // Tampilkan Loading (Jika ada ProgressBar di XML)
        // binding.progressBar.visibility = View.VISIBLE

        // 5. PANGGIL API DENGAN TOKEN
        // Pastikan di ApiService fun getProdukByMitra menerima 2 parameter: (@Header token, @Path id)
        ApiClient.instance.getProdukByMitra("Bearer $token", mitraId).enqueue(object : Callback<List<Produk>> {
            override fun onResponse(call: Call<List<Produk>>, response: Response<List<Produk>>) {
                // binding.progressBar.visibility = View.GONE

                if (response.isSuccessful) {
                    val listProduk = response.body() ?: emptyList()

                    if (listProduk.isEmpty()) {
                        Toast.makeText(this@ShopDetailActivity, "Toko ini belum memiliki produk", Toast.LENGTH_SHORT).show()
                    }

                    // Pasang Adapter
                    val adapter = ProdukAdapter(listProduk) { produkTerpilih ->
                        addToCart(produkTerpilih)
                    }
                    binding.rvProduk.adapter = adapter
                } else {
                    // Jika error 401 muncul disini, berarti token expired/salah
                    Toast.makeText(this@ShopDetailActivity, "Gagal memuat: ${response.code()} ${response.message()}", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<List<Produk>>, t: Throwable) {
                // binding.progressBar.visibility = View.GONE
                Toast.makeText(this@ShopDetailActivity, "Error koneksi: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // --- LOGIKA KERANJANG (TIDAK BERUBAH) ---

    private fun addToCart(produk: Produk) {
        cartList.add(produk)
        Toast.makeText(this, "${produk.namaProduk} ditambahkan (+)", Toast.LENGTH_SHORT).show()
        updateCartUI()
    }

    private fun updateCartUI() {
        if (cartList.isNotEmpty()) {
            binding.layoutCartBar.visibility = View.VISIBLE
            binding.tvTotalItem.text = "${cartList.size} Item"

            val totalHarga = cartList.sumOf { it.hargaPoin }
            binding.tvTotalPrice.text = formatRupiah(totalHarga)

            val namaBarang = cartList.map { it.namaProduk }.distinct().joinToString(", ")
            binding.tvDetailItem.text = if (namaBarang.length > 30) {
                namaBarang.take(30) + "..."
            } else {
                namaBarang
            }
        } else {
            binding.layoutCartBar.visibility = View.GONE
        }
    }

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val formatRupiah = NumberFormat.getCurrencyInstance(localeID)
        return formatRupiah.format(number).replace("Rp", "Rp ")
    }
}