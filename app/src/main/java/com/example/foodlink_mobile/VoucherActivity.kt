package com.example.foodlink_mobile

import android.os.Bundle
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
// Sesuaikan package adapter dan data di bawah ini dengan project Anda
import com.example.foodlink_mobile.adapter.VoucherAdapter
import com.example.foodlink_mobile.data.Voucher

class VoucherActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Gunakan layout XML secara langsung
        setContentView(R.layout.activity_voucher)

        // Hubungkan ID dari XML menggunakan findViewById
        val btnBack = findViewById<CardView>(R.id.btnBack)
        val rvVoucher = findViewById<RecyclerView>(R.id.rvVoucher)

        // Tombol Kembali
        btnBack.setOnClickListener {
            finish()
        }

        // Data Dummy
        val dataDummy = listOf(
            Voucher("Voucher Pengguna Baru", "20%", "Maksimal diskon Rp 10.000", "Berlaku 7 hari"),
            Voucher("Promo Gajian", "50%", "Min. belanja Rp 100.000", "Berlaku s/d 30 Jan"),
            Voucher("Gratis Ongkir", "Free", "Tanpa minimum belanja", "Hanya hari ini")
        )

        // Setup RecyclerView
        rvVoucher.layoutManager = LinearLayoutManager(this)
        rvVoucher.adapter = VoucherAdapter(dataDummy)
    }
}