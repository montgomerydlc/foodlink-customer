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
import com.example.foodlink_mobile.ui.screens.auth.AuthViewModel
import com.example.foodlink_mobile.ui.screens.auth.RegisterScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Form Daftar — sekarang Compose.
 *
 * MENGGANTIKAN: activity_register.xml.
 *
 * PERILAKU YANG DIPERTAHANKAN:
 * - Aturan validasi sama persis (wajib isi, password cocok, minimal 8 karakter).
 * - Endpoint dan argumen sama: register(nama, email, pass, passConfirm).
 * - Setelah sukses: pesan lalu finish(), kembali ke layar sebelumnya untuk masuk.
 *
 * YANG DIPERBAIKI:
 * - Galat server tidak lagi ditampilkan sebagai JSON mentah.
 * - Kesalahan validasi menempel di kolomnya, bukan satu Toast umum.
 * - Tidak ada lagi dialog yang menutupi form saat proses berjalan.
 */
class RegisterActivity : ComponentActivity() {

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FoodLinkTheme {
                val form by viewModel.daftar.collectAsStateWithLifecycle()
                val sedangProses by viewModel.sedangProses.collectAsStateWithLifecycle()
                val galat by viewModel.galat.collectAsStateWithLifecycle()
                val aksi by viewModel.aksi.collectAsStateWithLifecycle()

                LaunchedEffect(aksi) {
                    val perintah = aksi
                    if (perintah is AuthViewModel.Aksi.DaftarBerhasil) {
                        viewModel.aksiSelesai()
                        Toast.makeText(
                            this@RegisterActivity,
                            perintah.pesan,
                            Toast.LENGTH_LONG
                        ).show()
                        finishSmooth()
                    }
                }

                RegisterScreen(
                    form = form,
                    sedangProses = sedangProses,
                    galat = galat,
                    onNamaBerubah = { viewModel.ubahNamaDaftar(it) },
                    onEmailBerubah = { viewModel.ubahEmailDaftar(it) },
                    onPasswordBerubah = { viewModel.ubahPasswordDaftar(it) },
                    onKonfirmasiBerubah = { viewModel.ubahKonfirmasiDaftar(it) },
                    onDaftar = { viewModel.kirimDaftar() },
                    onKembali = { finishSmooth() }
                )
            }
        }
    }
}
