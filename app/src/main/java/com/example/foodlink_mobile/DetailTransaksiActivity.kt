package com.example.foodlink_mobile

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.foodlink.data.DetailTransaksiResponse
import com.example.foodlink.data.DetailWrapper
import com.example.foodlink_mobile.api.ApiClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.util.Locale

class DetailTransaksiActivity : AppCompatActivity() {

    // Deklarasi Variabel View
    private lateinit var tvStatus: TextView
    private lateinit var tvKodeUnik: TextView
    private lateinit var tvNamaToko: TextView
    private lateinit var tvAlamatToko: TextView
    private lateinit var tvTanggal: TextView
    private lateinit var layoutItems: LinearLayout
    private lateinit var tvTotalProduk: TextView
    private lateinit var tvBiayaLayanan: TextView
    private lateinit var tvTotalBayar: TextView
    private lateinit var imgStatus: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_transaksi)

        // 1. Inisialisasi View
        initViews()

        // 2. Ambil Kode Transaksi dari Intent
        val kodeTransaksi = intent.getStringExtra("KODE_TRX")

        if (kodeTransaksi != null) {
            tvKodeUnik.text = "Loading..."
            loadDataDetail(kodeTransaksi)
        } else {
            Toast.makeText(this, "Kode transaksi tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun initViews() {
        tvStatus = findViewById(R.id.tvStatus)
        tvKodeUnik = findViewById(R.id.tvKodeUnik)
        tvNamaToko = findViewById(R.id.tvNamaToko)
        tvAlamatToko = findViewById(R.id.tvAlamatToko)
        tvTanggal = findViewById(R.id.tvTanggal)
        layoutItems = findViewById(R.id.layoutItems)
        tvTotalProduk = findViewById(R.id.tvTotalProduk)
        tvBiayaLayanan = findViewById(R.id.tvBiayaLayanan)
        tvTotalBayar = findViewById(R.id.tvTotalBayar)
        imgStatus = findViewById(R.id.imgStatus)
    }

    private fun loadDataDetail(kode: String) {
        val sharedPreferences = getSharedPreferences("user_prefs", MODE_PRIVATE)
        val token = sharedPreferences.getString("token", null)

        if (token == null) {
            Toast.makeText(this, "Silakan login kembali", Toast.LENGTH_SHORT).show()
            return
        }

        // Panggil API menggunakan Wrapper
        ApiClient.instance.getDetailTransaksi("Bearer $token", kode)
            .enqueue(object : Callback<DetailWrapper> {
                override fun onResponse(
                    call: Call<DetailWrapper>,
                    response: Response<DetailWrapper>
                ) {
                    if (response.isSuccessful) {
                        val wrapper = response.body()
                        val dataAsli = wrapper?.data // Buka bungkus 'data'

                        if (dataAsli != null) {
                            // Panggil fungsi updateUI disini
                            updateUI(dataAsli)
                        } else {
                            Toast.makeText(this@DetailTransaksiActivity, "Data kosong", Toast.LENGTH_SHORT).show()
                            tvKodeUnik.text = "-"
                        }
                    } else {
                        Toast.makeText(this@DetailTransaksiActivity, "Gagal memuat: ${response.code()}", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<DetailWrapper>, t: Throwable) {
                    Toast.makeText(this@DetailTransaksiActivity, "Error koneksi: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    // --- INI FUNGSI YANG SEBELUMNYA HILANG ---
    private fun updateUI(data: DetailTransaksiResponse) {
        // Isi data ke TextView
        tvKodeUnik.text = data.kodeTransaksi
        tvNamaToko.text = data.namaToko
        tvAlamatToko.text = data.alamatToko ?: "-"
        tvTanggal.text = data.tanggal

        // Format Uang
        tvTotalProduk.text = formatRupiah(data.rincian.totalProduk)
        tvBiayaLayanan.text = formatRupiah(data.rincian.biayaLayanan)
        tvTotalBayar.text = formatRupiah(data.rincian.totalBayar)

        // Logika Warna Status
        val statusUpper = data.status.uppercase()
        var statusText = "MENUNGGU PEMBAYARAN"
        var color = Color.parseColor("#FF9800") // Orange

        if (statusUpper == "PAID" || statusUpper == "SUKSES" || statusUpper == "SIAP DIAMBIL" || statusUpper == "SELESAI") {
            statusText = "PEMBAYARAN BERHASIL"
            color = Color.parseColor("#4CAF50") // Hijau
        } else if (statusUpper == "BATAL" || statusUpper == "GAGAL") {
            statusText = "TRANSAKSI DIBATALKAN"
            color = Color.RED
        }

        tvStatus.text = statusText
        tvStatus.setTextColor(color)
        imgStatus.setColorFilter(color)

        // Render List Barang (Looping)
        layoutItems.removeAllViews() // Hapus list lama agar tidak duplikat
        val inflater = LayoutInflater.from(this)

        for (item in data.items) {
            // Load layout kecil item_detail_simple.xml
            val itemView = inflater.inflate(R.layout.item_detail_simple, layoutItems, false)

            val tvNama = itemView.findViewById<TextView>(R.id.tvItemNama)
            val tvQtyHarga = itemView.findViewById<TextView>(R.id.tvItemQtyHarga)
            val tvSubtotal = itemView.findViewById<TextView>(R.id.tvItemSubtotal)

            tvNama.text = item.namaProduk
            tvQtyHarga.text = "${item.qty} x ${formatRupiah(item.harga)}"
            tvSubtotal.text = formatRupiah(item.subtotal)

            layoutItems.addView(itemView)
        }
    }

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        return format.format(number).replace("Rp", "Rp ")
    }
}