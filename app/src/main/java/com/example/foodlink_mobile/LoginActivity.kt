package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login) // <-- Menunjuk ke XML Selamat Datang

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Temukan tombol "Masuk"
        // Kita beri ID baru agar tidak bentrok
        val btnPergiKeLogin = findViewById<Button>(R.id.btnPergiKeLogin)

        // Atur listener
        btnPergiKeLogin.setOnClickListener {
            // Pindah ke Login2 (Form Login) saat diklik
            startActivity(Intent(this, LoginActivity2::class.java))
        }
    }
}