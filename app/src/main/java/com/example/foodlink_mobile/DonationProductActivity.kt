package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk

import com.example.foodlink_mobile.ui.donation.DonationProductAdapter
import com.example.foodlink_mobile.utils.LoadingDialog
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.collections.isNotEmpty

class DonationProductActivity : AppCompatActivity() {

    private lateinit var rvDonationProduct: RecyclerView
    private lateinit var btnBack: ImageView
    private lateinit var adapter: DonationProductAdapter
    private lateinit var loadingDialog: LoadingDialog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_donation_product)

        loadingDialog = LoadingDialog(this)
        rvDonationProduct = findViewById(R.id.rvDonationProduct)
        val btnBack = findViewById<CardView>(R.id.btnBack)

        setupRecyclerView()
        getDonationData()

        btnBack.setOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        // PERUBAHAN: Menambahkan logika klik di sini
        adapter = DonationProductAdapter(this, arrayListOf()) { produk ->

            // 1. Buat Intent ke ShopDetailActivity
            val intent = Intent(this, ShopDetailActivity::class.java)

            // 2. Masukkan Data yang dibutuhkan oleh ShopDetailActivity
            // Pastikan key-nya SAMA PERSIS dengan di ShopDetailActivity ("MITRA_ID", "MITRA_NAME")
            intent.putExtra("MITRA_ID", produk.mitraId)
            intent.putExtra("MITRA_NAME", produk.namaToko ?: "Detail Toko")

            // 3. Jalankan
            startActivity(intent)
        }

        rvDonationProduct.layoutManager = GridLayoutManager(this, 2)
        rvDonationProduct.adapter = adapter
    }

    private fun getDonationData() {
        loadingDialog.show("Memuat data...")
        ApiClient.instance.getDonationData().enqueue(object : Callback<List<Produk>> {
            override fun onResponse(call: Call<List<Produk>>, response: Response<List<Produk>>) {
                loadingDialog.hide()
                if (response.isSuccessful) {
                    val listProduk = response.body()
                    if (listProduk != null && listProduk.isNotEmpty()) {
                        adapter.updateData(listProduk)
                    } else {
                        Toast.makeText(this@DonationProductActivity, "Belum ada produk Gratis", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@DonationProductActivity, "Gagal memuat data", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<List<Produk>>, t: Throwable) {
                loadingDialog.hide()
                Toast.makeText(this@DonationProductActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}