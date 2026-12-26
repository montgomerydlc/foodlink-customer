package com.example.foodlink_mobile

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.foodlink_mobile.ui.screens.bantuan.PrivacyPolicyScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Privasi & Keamanan — sekarang Compose.
 *
 * MENGGANTIKAN: activity_privacy_policy.xml.
 */
class PrivacyPolicyActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FoodLinkTheme {
                PrivacyPolicyScreen(onKembali = { finishSmooth() })
            }
        }
    }
}
