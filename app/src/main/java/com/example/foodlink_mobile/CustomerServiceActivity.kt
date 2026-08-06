package com.example.foodlink_mobile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView

class CustomerServiceActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_customer_service)

        // Penanganan Edge-to-Edge agar tidak crash
        val mainLayout = findViewById<androidx.coordinatorlayout.widget.CoordinatorLayout>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(mainLayout) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val btnBack = findViewById<MaterialCardView>(R.id.btnBack)
        val btnWA = findViewById<MaterialCardView>(R.id.btnWhatsApp)
        val btnEmail = findViewById<MaterialCardView>(R.id.btnEmail)
        val btnAi = findViewById<MaterialCardView>(R.id.btnAiAssistant)

        btnBack.setOnClickListener { finish() }

        btnAi.setOnClickListener {
            startActivity(Intent(this, AiChatActivity::class.java))
        }

        // Buka WhatsApp
        btnWA.setOnClickListener {
            val phoneNumber = "6283844092580" // Ganti dengan nomor CS Anda
            val url = "https://api.whatsapp.com/send?phone=$phoneNumber&text=Halo FoodLink, saya butuh bantuan."
            val i = Intent(Intent.ACTION_VIEW)
            i.data = Uri.parse(url)
            startActivity(i)
        }

        // Buka Email
        // Buka Email
        btnEmail.setOnClickListener {
            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:foodlinkmeal@gmail.com")
                putExtra(Intent.EXTRA_SUBJECT, "Bantuan Aplikasi FoodLink")
            }

            try {
                // Gunakan createChooser agar pengguna bisa memilih aplikasi email yang tersedia
                startActivity(Intent.createChooser(emailIntent, "Pilih Aplikasi Email"))
            } catch (e: Exception) {
                // Jika tidak ada aplikasi email sama sekali (biasanya di emulator)
                Toast.makeText(this, "Tidak ada aplikasi email yang terpasang", Toast.LENGTH_SHORT).show()
            }
        }

        // Contoh Klik FAQ
        findViewById<TextView>(R.id.faq1).setOnClickListener {
            Toast.makeText(this, "Pesanan hanya bisa dibatalkan sebelum diproses resto.", Toast.LENGTH_SHORT).show()
        }
    }
}