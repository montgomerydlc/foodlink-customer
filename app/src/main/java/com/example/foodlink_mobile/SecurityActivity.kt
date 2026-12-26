package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.akun.AkunViewModel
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
 * Sekarang keduanya benar-benar bekerja.
 */
class SecurityActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: AkunViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FoodLinkTheme {
                val hapusAkun by viewModel.hapusAkun.collectAsStateWithLifecycle()
                val aksi by viewModel.aksi.collectAsStateWithLifecycle()

                LaunchedEffect(aksi) {
                    val perintah = aksi
                    if (perintah is AkunViewModel.Aksi.KeLogin) {
                        viewModel.aksiSelesai()
                        perintah.pesan?.let {
                            Toast.makeText(this@SecurityActivity, it, Toast.LENGTH_LONG).show()
                        }
                        startActivity(
                            Intent(this@SecurityActivity, LoginActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                        finish()
                    }
                }

                SecurityScreen(
                    onKembali = { finishSmooth() },
                    onUbahPassword = {
                        startActivity(
                            Intent(this@SecurityActivity, EditProfileActivity::class.java)
                        )
                    },
                    hapusAkun = hapusAkun,
                    onMintaHapus = { viewModel.mintaHapusAkun() },
                    onSandiBerubah = { viewModel.ubahSandiHapusAkun(it) },
                    onKonfirmasiHapus = { viewModel.konfirmasiHapusAkun() },
                    onBatalHapus = { viewModel.batalHapusAkun() }
                )
            }
        }
    }
}
