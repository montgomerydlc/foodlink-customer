package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.foodlink_mobile.ui.screens.auth.WelcomeScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.SessionManager

/**
 * Layar pembuka — sekarang Compose.
 *
 * MENGGANTIKAN: activity_login.xml.
 *
 * PERBAIKAN ALUR:
 * Sebelumnya pengecekan sesi ada di LoginActivity2, jadi user yang sudah login
 * tetap melihat layar Selamat Datang dulu, menekan "Masuk", baru dialihkan ke
 * Dashboard. Sekarang pengecekan dilakukan di titik masuk aplikasi — user yang
 * sudah login langsung mendarat di Dashboard tanpa kedipan layar perantara.
 */
class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Ikon aplikasi diketuk saat aplikasinya masih terbuka, misalnya sepulang dari halaman bayar
        // di browser. Android menaruh layar ini di atas layar terakhir, jadi cukup ditutup lagi.
        if (!isTaskRoot && intent.action == Intent.ACTION_MAIN) {
            finish()
            return
        }

        if (SessionManager(this).isLogin()) {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
            return
        }

        setContent {
            FoodLinkTheme {
                WelcomeScreen(
                    onMasuk = { startActivity(Intent(this, LoginActivity2::class.java)) },
                    onDaftar = { startActivity(Intent(this, RegisterActivity::class.java)) },
                    onBantuan = { startActivity(Intent(this, CustomerServiceActivity::class.java)) }
                )
            }
        }
    }
}
