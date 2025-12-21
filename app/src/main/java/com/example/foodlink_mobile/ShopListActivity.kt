package com.example.foodlink_mobile

import android.content.Intent // <--- Pastikan import ini ada
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.foodlink_mobile.adapter.MitraAdapter
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Mitra
import com.example.foodlink_mobile.ui.ShopDetailActivity // <--- Pastikan import ke ShopDetailActivity benar
import com.example.foodlink_mobile.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ShopListActivity : AppCompatActivity() {

    // View Components
    private lateinit var btnBack: CardView
    private lateinit var btnFilter: CardView
    private lateinit var etSearch: EditText
    private lateinit var rvShopList: RecyclerView
    private lateinit var progressBar: ProgressBar

    // Logic Components
    private lateinit var adapter: MitraAdapter
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shop_list)

        // 1. Inisialisasi Session Manager
        sessionManager = SessionManager(this)

        // 2. Inisialisasi View
        btnBack = findViewById(R.id.btnBack)
        btnFilter = findViewById(R.id.btnFilter)
        etSearch = findViewById(R.id.etSearchShop)
        rvShopList = findViewById(R.id.rvShopList)
        progressBar = findViewById(R.id.progressBarShop)

        // 3. Setup RecyclerView & Adapter (PERBAIKAN DISINI)
        rvShopList.layoutManager = LinearLayoutManager(this)

        // --- BAGIAN YANG DIUBAH ---
        // Kita tambahkan kurung kurawal { } untuk menangani klik
        adapter = MitraAdapter(arrayListOf()) { mitraTerpilih ->

            // Logika saat toko diklik -> Pindah ke ShopDetailActivity
            val intent = Intent(this@ShopListActivity, ShopDetailActivity::class.java)

            // Pastikan nama variabel 'mitraId' atau 'id' sesuai dengan Model Mitra.kt Anda
            // Contoh: mitraTerpilih.mitraId atau mitraTerpilih.id
            intent.putExtra("MITRA_ID", mitraTerpilih.id.toInt())
            intent.putExtra("MITRA_NAME", mitraTerpilih.nama)

            startActivity(intent)
        }
        // ---------------------------

        rvShopList.adapter = adapter

        // 4. Logic Tombol Back
        btnBack.setOnClickListener {
            finish()
        }

        // 5. Logic Tombol Filter
        btnFilter.setOnClickListener {
            Toast.makeText(this, "Fitur filter belum tersedia", Toast.LENGTH_SHORT).show()
        }

        // 6. Ambil Data dari API
        fetchMitraData()
    }

    // ... (Fungsi fetchMitraData di bawahnya TIDAK PERLU DIUBAH, sudah benar) ...

    private fun fetchMitraData() {
        val token = sessionManager.getToken()
        if (token == null) {
            Toast.makeText(this, "Silakan login kembali", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = View.VISIBLE

        ApiClient.instance.getMitra("Bearer $token").enqueue(object : Callback<List<Mitra>> {
            override fun onResponse(call: Call<List<Mitra>>, response: Response<List<Mitra>>) {
                progressBar.visibility = View.GONE

                if (response.isSuccessful) {
                    val listMitra = response.body()
                    if (!listMitra.isNullOrEmpty()) {
                        // Ini akan memanggil fun setData di adapter
                        adapter.setData(listMitra)
                    } else {
                        Toast.makeText(this@ShopListActivity, "Belum ada toko terdaftar", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val errorCode = response.code()
                    val errorMsg = response.message()
                    Toast.makeText(this@ShopListActivity, "Gagal: $errorCode - $errorMsg", Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<List<Mitra>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@ShopListActivity, "Koneksi error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}