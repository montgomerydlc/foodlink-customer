package com.example.foodlink_mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.auth.AuthViewModel
import com.example.foodlink_mobile.ui.screens.auth.LoginScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.SessionManager

/**
 * Form Masuk — sekarang Compose.
 *
 * MENGGANTIKAN: activity_login2.xml.
 *
 * PERILAKU YANG DIPERTAHANKAN:
 * - Pengecekan sesi di awal (user yang sudah login langsung ke Dashboard).
 * - Setelah login sukses: Dashboard dengan FLAG_ACTIVITY_NEW_TASK |
 *   FLAG_ACTIVITY_CLEAR_TASK, persis seperti sebelumnya.
 *
 * YANG HILANG DENGAN SENGAJA: LoadingDialog yang memblokir seluruh layar.
 */
class LoginActivity2 : AppCompatActivity() {

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (SessionManager(this).isLogin()) {
            startActivity(DashboardActivity.intentSetelahMasuk(this))
            return
        }

        if (savedInstanceState == null) {
            intent.getStringExtra(EXTRA_PESAN)?.let { viewModel.tampilkanGalat(it) }
        }

        setContent {
            FoodLinkTheme {
                val form by viewModel.masuk.collectAsStateWithLifecycle()
                val sedangProses by viewModel.sedangProses.collectAsStateWithLifecycle()
                val galat by viewModel.galat.collectAsStateWithLifecycle()
                val sudahMasuk by viewModel.sudahMasuk.collectAsStateWithLifecycle()

                LaunchedEffect(sudahMasuk) {
                    if (sudahMasuk) startActivity(DashboardActivity.intentSetelahMasuk(this@LoginActivity2))
                }

                LoginScreen(
                    form = form,
                    sedangProses = sedangProses,
                    galat = galat,
                    onEmailBerubah = { viewModel.ubahEmailMasuk(it) },
                    onPasswordBerubah = { viewModel.ubahPasswordMasuk(it) },
                    onMasuk = { viewModel.kirimMasuk() },
                    onLupaSandi = { buka(LupaSandiActivity::class.java) },
                    onKeDaftar = { buka(RegisterActivity::class.java) },
                    onBantuan = { buka(CustomerServiceActivity::class.java) }
                )
            }
        }
    }

    private fun buka(target: Class<*>) = startActivity(Intent(this, target))

    companion object {
        private const val EXTRA_PESAN = "PESAN"

        /** Kembali ke halaman masuk dari layar mana pun, dengan alasannya. */
        fun intentMasukUlang(context: Context, pesan: String): Intent =
            Intent(context, LoginActivity2::class.java)
                .putExtra(EXTRA_PESAN, pesan)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }
}
