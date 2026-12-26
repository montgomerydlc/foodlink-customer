package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.akun.AccountSettingsScreen
import com.example.foodlink_mobile.ui.screens.akun.AkunViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.ModeTema
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Pengaturan Akun — sekarang Compose.
 *
 * MENGGANTIKAN: activity_account_settings.xml.
 *
 * PERILAKU YANG DIPERTAHANKAN:
 * - Tampilkan data session lebih dulu, lalu sinkronkan dari /api/profile.
 * - Menu Edit Profil membuka EditProfileActivity.
 * - Logout menghapus session dan kembali ke layar masuk dengan
 *   FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK, sama seperti sebelumnya.
 *
 * YANG DIPERBAIKI: data tidak lagi basi setelah kembali dari Edit Profil —
 * onResume membaca ulang session (lihat catatan di AkunViewModel).
 */
class AccountSettingsActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: AkunViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.sinkron()

        setContent {
            FoodLinkTheme {
                val profil by viewModel.profil.collectAsStateWithLifecycle()
                val sedangSinkron by viewModel.sedangSinkron.collectAsStateWithLifecycle()
                val dialogKeluar by viewModel.dialogKeluar.collectAsStateWithLifecycle()
                val aksi by viewModel.aksi.collectAsStateWithLifecycle()
                var tema by remember { mutableStateOf(ModeTema.tersimpan(this)) }

                LaunchedEffect(aksi) {
                    if (aksi is AkunViewModel.Aksi.KeLogin) {
                        viewModel.aksiSelesai()
                        val intent = Intent(this@AccountSettingsActivity, LoginActivity::class.java)
                        intent.flags =
                            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }
                }

                AccountSettingsScreen(
                    profil = profil,
                    sedangSinkron = sedangSinkron,
                    dialogKeluar = dialogKeluar,
                    tema = tema,
                    onPilihTema = {
                        tema = it
                        ModeTema.pilih(this, it)
                    },
                    onKembali = { finishSmooth() },
                    onEditProfil = {
                        startActivity(
                            Intent(this@AccountSettingsActivity, EditProfileActivity::class.java)
                        )
                    },
                    onMintaKeluar = { viewModel.mintaKeluar() },
                    onBatalKeluar = { viewModel.batalKeluar() },
                    onKonfirmasiKeluar = { viewModel.konfirmasiKeluar() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Baca ulang session supaya profil yang baru diubah di layar Edit
        // langsung tampil. Versi XML lama hanya membaca di onCreate, jadi nama
        // lama tetap terpampang sampai layar ini benar-benar dibuat ulang.
        viewModel.segarkanDariSession()
    }
}
