package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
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
 * - Session disimpan dengan field yang sama (lihat AuthViewModel.kirimMasuk).
 *
 * YANG HILANG DENGAN SENGAJA: LoadingDialog yang memblokir seluruh layar.
 */
class LoginActivity2 : ComponentActivity() {

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (SessionManager(this).isLogin()) {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
            return
        }

        setContent {
            FoodLinkTheme {
                val form by viewModel.masuk.collectAsStateWithLifecycle()
                val sedangProses by viewModel.sedangProses.collectAsStateWithLifecycle()
                val galat by viewModel.galat.collectAsStateWithLifecycle()
                val pesan by viewModel.pesan.collectAsStateWithLifecycle()
                val aksi by viewModel.aksi.collectAsStateWithLifecycle()

                LaunchedEffect(aksi) {
                    if (aksi is AuthViewModel.Aksi.KeDashboard) {
                        viewModel.aksiSelesai()
                        val intent = Intent(this@LoginActivity2, DashboardActivity::class.java)
                        intent.flags =
                            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }
                }

                LoginScreen(
                    form = form,
                    sedangProses = sedangProses,
                    galat = galat,
                    pesan = pesan,
                    onPesanDitampilkan = { viewModel.pesanDitampilkan() },
                    onEmailBerubah = { viewModel.ubahEmailMasuk(it) },
                    onPasswordBerubah = { viewModel.ubahPasswordMasuk(it) },
                    onMasuk = { viewModel.kirimMasuk() },
                    onKeDaftar = {
                        startActivity(Intent(this@LoginActivity2, RegisterActivity::class.java))
                    }
                )
            }
        }
    }
}
