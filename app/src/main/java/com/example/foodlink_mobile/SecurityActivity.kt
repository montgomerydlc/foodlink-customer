package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.foodlink_mobile.ui.screens.bantuan.SecurityScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Keamanan Akun — sekarang Compose.
 *
 * MENGGANTIKAN: activity_security.xml.
 *
 * PERBAIKAN FUNGSI (bukan sekadar tampilan):
 * Dua kartu di layout lama — btnChangePassword dan btnDeleteAccount — tidak
 * pernah dipasangi listener di SecurityActivity.kt. Keduanya tombol mati.
 * Sekarang keduanya benar-benar mengarah ke suatu tempat.
 */
class SecurityActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FoodLinkTheme {
                SecurityScreen(
                    onKembali = { finishSmooth() },
                    onUbahPassword = {
                        startActivity(
                            Intent(this@SecurityActivity, EditProfileActivity::class.java)
                        )
                    },
                    onHubungiCs = {
                        startActivity(
                            Intent(this@SecurityActivity, CustomerServiceActivity::class.java)
                        )
                    }
                )
            }
        }
    }
}
