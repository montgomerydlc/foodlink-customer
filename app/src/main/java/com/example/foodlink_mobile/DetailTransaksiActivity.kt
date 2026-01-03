package com.example.foodlink_mobile

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.model.DetailTransaksiResponse
import com.example.foodlink_mobile.utils.SessionManager // Pastikan import ini ada
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.util.Locale

class DetailTransaksiActivity : AppCompatActivity() {

    // --- Deklarasi View ---
    private lateinit var tvStatus: TextView
    private lateinit var imgStatus: ImageView
    private lateinit var tvTanggal: TextView
    private lateinit var tvKodeUnik: TextView
    private lateinit var tvNamaToko: TextView
    private lateinit var tvAlamatToko: TextView

    private lateinit var layoutItems: LinearLayout

    private lateinit var tvTotalProduk: TextView
    private lateinit var tvBiayaLayanan: TextView
    private lateinit var tvTotalBayar: TextView

    private var kodeTransaksi: String = ""

    // Tambahkan SessionManager
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_transaksi)

        // Inisialisasi SessionManager
        sessionManager = SessionManager(this)

        initViews()

        // Ambil data dari Intent (Pastikan kuncinya sama dengan Adapter)
        kodeTransaksi = intent.getStringExtra("KODE_TRANSAKSI") ?: ""

        if (kodeTransaksi.isEmpty()) {
            Toast.makeText(this, "Kode Transaksi tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        getDetailTransaksi()
    }

    private fun initViews() {
        tvStatus = findViewById(R.id.tvStatus)
        imgStatus = findViewById(R.id.imgStatus)
        tvTanggal = findViewById(R.id.tvTanggal)
        tvKodeUnik = findViewById(R.id.tvKodeUnik)
        tvNamaToko = findViewById(R.id.tvNamaToko)
        tvAlamatToko = findViewById(R.id.tvAlamatToko)
        layoutItems = findViewById(R.id.layoutItems)
        tvTotalProduk = findViewById(R.id.tvTotalProduk)
        tvBiayaLayanan = findViewById(R.id.tvBiayaLayanan)
        tvTotalBayar = findViewById(R.id.tvTotalBayar)
    }

    private fun getDetailTransaksi() {
        // PERBAIKAN: Ambil token dari SessionManager
        // Periksa apakah fungsi di SessionManager Anda namanya getToken() atau fetchToken()
        val token = sessionManager.getToken()

        if (token.isNullOrEmpty()) {
            Toast.makeText(this, "Sesi habis, silakan login ulang", Toast.LENGTH_LONG).show()
            // Opsional: Arahkan ke LoginActivity
            return
        }

        val apiService = ApiClient.instance
        val call = apiService.getDetailTransaksi("Bearer $token", kodeTransaksi)

        call.enqueue(object : Callback<DetailTransaksiResponse> {
            override fun onResponse(
                call: Call<DetailTransaksiResponse>,
                response: Response<DetailTransaksiResponse>
            ) {
                if (response.isSuccessful) {
                    val data = response.body()
                    if (data != null) {
                        updateUI(data)
                    } else {
                        Toast.makeText(this@DetailTransaksiActivity, "Data Kosong", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val errorCode = response.code()
                    val errorBody = response.errorBody()?.string()
                    Log.e("API_ERROR", "Kode: $errorCode | Body: $errorBody")

                    // Pesan user friendly
                    val pesan = if (errorCode == 401) "Sesi tidak valid" else "Gagal memuat data"
                    Toast.makeText(this@DetailTransaksiActivity, pesan, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<DetailTransaksiResponse>, t: Throwable) {
                Toast.makeText(this@DetailTransaksiActivity, "Koneksi Gagal: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun updateUI(data: DetailTransaksiResponse) {
        tvStatus.text = if (data.status == "Paid") "PEMBAYARAN SUKSES" else data.status.uppercase()
        tvTanggal.text = data.tanggal
        tvKodeUnik.text = data.kodeTransaksi
        tvNamaToko.text = data.mitraNama
        tvAlamatToko.text = data.alamatMitra

        tvTotalProduk.text = formatRupiah(data.rincianBiaya.totalProduk)
        tvBiayaLayanan.text = formatRupiah(data.rincianBiaya.biayaLayanan)
        tvTotalBayar.text = formatRupiah(data.rincianBiaya.totalBayar)

        layoutItems.removeAllViews()

        for (item in data.items) {
            val itemView = layoutInflater.inflate(R.layout.item_detail_produk, layoutItems, false)

            val tvNamaProduk = itemView.findViewById<TextView>(R.id.tvDetailNama)
            val tvHargaProduk = itemView.findViewById<TextView>(R.id.tvDetailQtyHarga)
            val tvStok = itemView.findViewById<TextView>(R.id.tvQtyProduct)
            val imgProduk = itemView.findViewById<ImageView>(R.id.imgDetailProduk)
//            val btnTambah = itemView.findViewById<View>(R.id.btnTambah)
//            val layoutQty = itemView.findViewById<View>(R.id.layoutQty)
            val subTotal = itemView.findViewById<TextView>(R.id.tvDetailSubtotal)

            tvNamaProduk.text = item.namaProduk
            tvHargaProduk.text = formatRupiah(item.harga)
            tvStok.text = "Jumlah: ${item.qty}"
            subTotal.text = formatRupiah(item.harga * item.qty)

            val urlGambar = ApiClient.BASE_URL + "storage/" + item.gambar
            if (!item.gambar.isNullOrEmpty()) {
                Glide.with(this)
                    .load(urlGambar)
                    .placeholder(R.drawable.ic_launcher_foreground)
                    .into(imgProduk)
            }

//            btnTambah.visibility = View.GONE
//            layoutQty.visibility = View.GONE

            layoutItems.addView(itemView)
        }

        when (data.status) {
            "Paid", "Siap Diambil" -> {
                tvStatus.setTextColor(Color.parseColor("#FFB74D"))
                imgStatus.setColorFilter(Color.parseColor("#FFB74D"))
            }
            "Batal" -> {
                tvStatus.setTextColor(Color.parseColor("#F44336"))
                imgStatus.setColorFilter(Color.parseColor("#F44336"))
            }
            else -> {
                tvStatus.setTextColor(Color.parseColor("#4CAF50"))
                imgStatus.setColorFilter(Color.parseColor("#4CAF50"))
            }
        }
    }

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        format.maximumFractionDigits = 0
        return format.format(number).replace("Rp", "Rp ")
    }
}