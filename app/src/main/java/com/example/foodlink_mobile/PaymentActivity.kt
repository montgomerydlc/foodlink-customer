package com.example.foodlink_mobile.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.foodlink_mobile.SuccessActivity
import com.example.foodlink_mobile.adapter.CartAdapter
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.api.CheckoutItem
import com.example.foodlink_mobile.api.CheckoutRequest
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.databinding.ActivityPaymentBinding
import com.example.foodlink_mobile.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PaymentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPaymentBinding

    // Data yang diterima dari ShopDetail
    private var listProduk = ArrayList<Produk>()
    private var listQty = ArrayList<Int>()
    private var totalHarga: Int = 0

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        // 1. TERIMA DATA DARI INTENT (Format Baru)
        listProduk = intent.getParcelableArrayListExtra("LIST_PRODUK") ?: ArrayList()
        listQty = intent.getIntegerArrayListExtra("LIST_QTY") ?: ArrayList()
        totalHarga = intent.getIntExtra("TOTAL_HARGA", 0)

        // Validasi Data
        if (listProduk.isEmpty() || listQty.isEmpty() || listProduk.size != listQty.size) {
            Toast.makeText(this, "Data transaksi tidak valid", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // 2. SETUP RECYCLERVIEW
        binding.rvCheckoutItems.layoutManager = LinearLayoutManager(this)
        // Kirim dua list (Produk & Qty) ke Adapter
        val adapter = CartAdapter(listProduk, listQty)
        binding.rvCheckoutItems.adapter = adapter

        // 3. TAMPILKAN TOTAL HARGA
        binding.tvFinalTotal.text = formatRupiah(totalHarga)

        // 4. TOMBOL BACK
        binding.btnBackPayment.setOnClickListener { finish() }

        // 5. TOMBOL BAYAR SEKARANG
        binding.btnPayNow.setOnClickListener {
            prosesPembayaran()
        }
    }

    private fun prosesPembayaran() {
        val token = sessionManager.getToken()
        if (token == null) {
            Toast.makeText(this, "Sesi habis, login ulang", Toast.LENGTH_SHORT).show()
            return
        }

        // Tampilkan Loading
        binding.btnPayNow.isEnabled = false
        binding.btnPayNow.text = "Memproses..."

        // A. SIAPKAN DATA UNTUK DIKIRIM KE API
        // Kita perlu mengubah List Produk & Qty Android menjadi List CheckoutItem (Format API)
        val itemsToSend = ArrayList<CheckoutItem>()

        for (i in listProduk.indices) {
            val produkId = listProduk[i].produkId
            val jumlah = listQty[i]
            itemsToSend.add(CheckoutItem(produkId, jumlah))
        }

        val requestBody = CheckoutRequest(itemsToSend)

        // B. PANGGIL API CHECKOUT
        ApiClient.instance.checkout("Bearer $token", requestBody).enqueue(object : Callback<Map<String, Any>> {
            override fun onResponse(call: Call<Map<String, Any>>, response: Response<Map<String, Any>>) {
                binding.btnPayNow.isEnabled = true
                binding.btnPayNow.text = "Bayar Sekarang"

                if (response.isSuccessful) {
                    // C. JIKA SUKSES (Code 200/201)
                    // Server Laravel sudah otomatis mengurangi Stok & Poin user

                    val responseBody = response.body()
                    // Ambil ID Transaksi dari response server (jika ada), kalau tidak generate dummy
                    val trxId = responseBody?.get("transaksi_id")?.toString() ?: "TRX-${System.currentTimeMillis()}"

                    pindahKeHalamanSukses(trxId)

                } else {
                    // JIKA GAGAL (Misal Saldo Kurang / Stok Habis)
                    // Code 400 atau 422
                    val errorMsg = if (response.code() == 400) {
                        "Saldo Poin tidak cukup!"
                    } else {
                        "Gagal: ${response.message()}"
                    }
                    Toast.makeText(this@PaymentActivity, errorMsg, Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<Map<String, Any>>, t: Throwable) {
                binding.btnPayNow.isEnabled = true
                binding.btnPayNow.text = "Bayar Sekarang"
                Toast.makeText(this@PaymentActivity, "Koneksi Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun pindahKeHalamanSukses(trxId: String) {
        val intent = Intent(this, SuccessActivity::class.java)

        // Kirim data untuk ditampilkan di struk
        intent.putExtra("TOTAL", totalHarga)
        intent.putExtra("TRX_ID", trxId)

        // Buat Tanggal Hari Ini
        val sdf = SimpleDateFormat("dd MMM yyyy - HH.mm", Locale.getDefault())
        val tanggalSekarang = sdf.format(Date())
        intent.putExtra("DATE", tanggalSekarang)

        startActivity(intent)
        finish() // Tutup PaymentActivity agar user tidak bisa back ke sini
    }

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val formatRupiah = NumberFormat.getCurrencyInstance(localeID)
        return formatRupiah.format(number).replace("Rp", "Rp ")
    }
}