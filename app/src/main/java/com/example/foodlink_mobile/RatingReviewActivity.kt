package com.example.foodlink_mobile

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.foodlink_mobile.ui.screens.bantuan.RatingReviewScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * PENILAIAN & TINJAUAN — layar lokal tanpa API (ulasan palsu, tidak dikirim
 * ke mana-mana), jadi validasi dan Toast lama dipertahankan apa adanya.
 * Satu-satunya yang berubah: RatingBar sistem diganti deretan bintang animasi.
 */
class RatingReviewActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FoodLinkTheme {
                var rating by remember { mutableIntStateOf(0) }
                var ulasan by remember { mutableStateOf("") }
                var galatRating by remember { mutableStateOf<String?>(null) }
                var galatUlasan by remember { mutableStateOf<String?>(null) }
                var sedangKirim by remember { mutableStateOf(false) }

                // Pesan sukses ditampilkan lewat LaunchedEffect, bukan di dalam
                // callback klik, supaya komposisi tidak terselip di antara mulai
                // "mengirim" dan selesai.
                var pesanSukses by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(pesanSukses) {
                    pesanSukses?.let {
                        Toast.makeText(this@RatingReviewActivity, it, Toast.LENGTH_LONG).show()
                        finishSmooth()
                    }
                }

                RatingReviewScreen(
                    rating = rating,
                    ulasan = ulasan,
                    galatRating = galatRating,
                    galatUlasan = galatUlasan,
                    sedangKirim = sedangKirim,
                    onRatingBerubah = { rating = it; galatRating = null },
                    onUlasanBerubah = { ulasan = it; galatUlasan = null },
                    onKirim = {
                        when {
                            rating == 0 -> galatRating = "Mohon berikan rating bintang terlebih dahulu"
                            ulasan.isBlank() -> galatUlasan = "Mohon tuliskan sedikit ulasan"
                            else -> {
                                sedangKirim = true
                                // Ulasan ini tidak punya backend; jeda singkat
                                // memberi waktu tombol menampilkan spinner sebelum layar ditutup.
                                pesanSukses = "Terima kasih! Ulasan bintang $rating berhasil dikirim"
                            }
                        }
                    },
                    onKembali = { finishSmooth() }
                )
            }
        }
    }
}
