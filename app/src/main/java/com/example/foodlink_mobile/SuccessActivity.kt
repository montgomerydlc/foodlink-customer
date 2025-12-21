package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.foodlink_mobile.databinding.ActivitySuccessBinding

class SuccessActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySuccessBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Ambil Data dari Intent (Dikirim dari PaymentActivity)
        val total = intent.getIntExtra("TOTAL", 0)
        val trxId = intent.getStringExtra("TRX_ID") ?: "-"
        val date = intent.getStringExtra("DATE") ?: "-"

        binding.tvTotalBayar.text = "Rp $total" // Format rupiah sendiri ya
        binding.tvIdTransaksi.text = trxId
        binding.tvTanggal.text = date

        binding.btnKembali.setOnClickListener {
            val intent = Intent(this, DashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }

        binding.btnBagikan.setOnClickListener {
            // Logic share screen (optional)
        }
    }
}