package com.example.foodlink_mobile

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class PrivacyPolicyActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_privacy_policy)

        val btnBack = findViewById<MaterialCardView>(R.id.btnBack)
        val btnSelesai = findViewById<MaterialButton>(R.id.btnSelesai)

        btnBack.setOnClickListener {
            // Animasi transisi keluar
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.slide_out_right)
        }

        btnSelesai.setOnClickListener {
            // Logika simpan persetujuan jika diperlukan
            finish()
        }
    }
}