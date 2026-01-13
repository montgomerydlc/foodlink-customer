package com.example.foodlink_mobile

import android.os.Bundle
import android.widget.RatingBar
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText

class RatingReviewActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_rating_review)

        // Penanganan ID 'main' agar tidak force close
        val mainLayout = findViewById<androidx.coordinatorlayout.widget.CoordinatorLayout>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(mainLayout) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val btnBack = findViewById<MaterialCardView>(R.id.btnBack)
        val btnSubmit = findViewById<MaterialButton>(R.id.btnSubmitReview)
        val ratingBar = findViewById<RatingBar>(R.id.ratingBarInput)
        val etReview = findViewById<TextInputEditText>(R.id.etReview)

        btnBack.setOnClickListener { finish() }

        btnSubmit.setOnClickListener {
            val rating = ratingBar.rating
            val reviewText = etReview.text.toString()

            if (rating == 0f) {
                Toast.makeText(this, "Mohon berikan rating bintang terlebih dahulu", Toast.LENGTH_SHORT).show()
            } else if (reviewText.isEmpty()) {
                Toast.makeText(this, "Mohon tuliskan sedikit ulasan", Toast.LENGTH_SHORT).show()
            } else {
                // Proses simpan data (Contoh: kirim ke database)
                Toast.makeText(this, "Terima kasih! Ulasan bintang $rating berhasil dikirim", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }
}