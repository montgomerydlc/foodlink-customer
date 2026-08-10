package com.example.foodlink_mobile

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.akun.AkunViewModel
import com.example.foodlink_mobile.ui.screens.akun.EditProfileScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Edit Profil — sekarang Compose.
 *
 * MENGGANTIKAN: activity_edit_profile.xml.
 *
 * PERILAKU YANG DIPERTAHANKAN:
 * - Form diisi dari session saat dibuka.
 * - Endpoint dan argumen sama: updateProfile(token, nama, gender, email, phone,
 *   password, confirm) dengan password null saat kolomnya kosong.
 * - Setelah sukses: session diperbarui, pesan tampil, layar ditutup.
 */
class EditProfileActivity : ComponentActivity() {

    private val viewModel: AkunViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FoodLinkTheme {
                val form by viewModel.form.collectAsStateWithLifecycle()
                val sedangSimpan by viewModel.sedangSimpan.collectAsStateWithLifecycle()
                val galat by viewModel.galat.collectAsStateWithLifecycle()
                val aksi by viewModel.aksi.collectAsStateWithLifecycle()

                LaunchedEffect(aksi) {
                    val perintah = aksi
                    if (perintah is AkunViewModel.Aksi.Tersimpan) {
                        viewModel.aksiSelesai()
                        Toast.makeText(
                            this@EditProfileActivity,
                            perintah.pesan,
                            Toast.LENGTH_SHORT
                        ).show()
                        finishSmooth()
                    }
                }

                EditProfileScreen(
                    form = form,
                    sedangSimpan = sedangSimpan,
                    galat = galat,
                    onNamaBerubah = { viewModel.ubahNama(it) },
                    onEmailBerubah = { viewModel.ubahEmail(it) },
                    onTeleponBerubah = { viewModel.ubahTelepon(it) },
                    onGenderBerubah = { viewModel.ubahGender(it) },
                    onPasswordBerubah = { viewModel.ubahPassword(it) },
                    onSimpan = { viewModel.simpan() },
                    onKembali = { finishSmooth() }
                )
            }
        }
    }
}
