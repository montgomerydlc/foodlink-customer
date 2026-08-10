package com.example.foodlink_mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.foodlink_mobile.ui.screens.bantuan.PrivacyPolicyScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Privasi & Keamanan — sekarang Compose.
 *
 * MENGGANTIKAN: activity_privacy_policy.xml.
 *
 * PERILAKU DIPERTAHANKAN: tombol kembali dan "Selesaikan & Setuju" sama-sama
 * menutup layar, persis seperti sebelumnya (versi lama menyisakan komentar
 * "Logika simpan persetujuan jika diperlukan" — tidak ada logika yang hilang).
 */
class PrivacyPolicyActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FoodLinkTheme {
                PrivacyPolicyScreen(
                    onKembali = { finishSmooth() },
                    onSetuju = { finishSmooth() }
                )
            }
        }
    }
}
