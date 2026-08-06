package com.example.foodlink_mobile.ui.flashsale

import android.content.Intent // Import Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ShopDetailActivity
import com.example.foodlink_mobile.utils.LoadingDialog

import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FlashSaleActivity : AppCompatActivity() {

    private lateinit var rvFlashSale: RecyclerView
    private lateinit var btnBack: ImageView
    private lateinit var adapter: FlashSaleAdapter
    private lateinit var loadingDialog: LoadingDialog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_flash_sale)

        loadingDialog = LoadingDialog(this)
        rvFlashSale = findViewById(R.id.rvFlashSale)
        val btnBack = findViewById<CardView>(R.id.btnBack)

        setupRecyclerView()
        getFlashSaleData()

        btnBack.setOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        // PERUBAHAN: Menambahkan logika klik di sini
        adapter = FlashSaleAdapter(this, arrayListOf()) { produk ->

            // 1. Buat Intent ke ShopDetailActivity
            val intent = Intent(this, ShopDetailActivity::class.java)

            // 2. Masukkan Data yang dibutuhkan oleh ShopDetailActivity
            // Pastikan key-nya SAMA PERSIS dengan di ShopDetailActivity ("MITRA_ID", "MITRA_NAME")
            intent.putExtra("MITRA_ID", produk.mitraId)
            intent.putExtra("MITRA_NAME", produk.namaToko ?: "Detail Toko")

            // 3. Jalankan
            startActivity(intent)
        }

        rvFlashSale.layoutManager = GridLayoutManager(this, 2)
        rvFlashSale.adapter = adapter
    }

    private fun getFlashSaleData() {
        loadingDialog.show("Memuat Flash Sale...")
        ApiClient.instance.getFlashSaleProduk().enqueue(object : Callback<List<Produk>> {
            override fun onResponse(call: Call<List<Produk>>, response: Response<List<Produk>>) {
                loadingDialog.hide()
                if (response.isSuccessful) {
                    val listProduk = response.body()
                    if (listProduk != null && listProduk.isNotEmpty()) {
                        adapter.updateData(listProduk)
                    } else {
                        Toast.makeText(this@FlashSaleActivity, "Belum ada produk Flash Sale", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@FlashSaleActivity, "Gagal memuat data", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<List<Produk>>, t: Throwable) {
                loadingDialog.hide()
                Toast.makeText(this@FlashSaleActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}