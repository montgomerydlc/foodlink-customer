package com.example.foodlink_mobile.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.foodlink_mobile.adapter.CartAdapter
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.databinding.ActivityPaymentBinding
import java.text.NumberFormat
import java.util.Locale

class PaymentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPaymentBinding
    private var cartList = ArrayList<Produk>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 1. TERIMA DATA DARI HALAMAN SEBELUMNYA
        // Menggunakan Parcelable
        // Note: getParcelableArrayListExtra mungkin deprecated di Android terbaru,
        // tapi ini cara standar yang masih luas digunakan.
        cartList = intent.getParcelableArrayListExtra<Produk>("DATA_KERANJANG") ?: ArrayList()

        // 2. SETUP RECYCLERVIEW
        binding.rvCheckoutItems.layoutManager = LinearLayoutManager(this)
        val adapter = CartAdapter(cartList)
        binding.rvCheckoutItems.adapter = adapter

        // 3. HITUNG TOTAL HARGA
        val totalHarga = cartList.sumOf { it.hargaPoin }
        binding.tvFinalTotal.text = formatRupiah(totalHarga)

        // 4. TOMBOL BACK
        binding.btnBackPayment.setOnClickListener { finish() }

        // 5. TOMBOL BAYAR SEKARANG
        binding.btnPayNow.setOnClickListener {
            if (cartList.isEmpty()) {
                Toast.makeText(this, "Keranjang kosong", Toast.LENGTH_SHORT).show()
            } else {
                prosesPembayaran()
            }
        }
    }

    private fun prosesPembayaran() {
        // Disini nanti logika kirim data transaksi ke API Laravel
        // Untuk sekarang kita buat dummy sukses dulu

        Toast.makeText(this, "Pembayaran Berhasil!", Toast.LENGTH_LONG).show()

        // Kembali ke menu utama atau halaman sukses
        // val intent = Intent(this, HomeActivity::class.java)
        // intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        // startActivity(intent)
        // finish()
    }

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val formatRupiah = NumberFormat.getCurrencyInstance(localeID)
        return formatRupiah.format(number).replace("Rp", "Rp ")
    }
}