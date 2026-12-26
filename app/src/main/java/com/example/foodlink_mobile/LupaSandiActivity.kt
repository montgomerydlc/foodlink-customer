package com.example.foodlink_mobile

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.auth.AuthViewModel
import com.example.foodlink_mobile.ui.screens.auth.LupaSandiScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/** Meminta tautan untuk mengatur ulang kata sandi. Kata sandi barunya diisi di halaman web. */
class LupaSandiActivity : AppCompatActivity() {

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FoodLinkTheme {
                val form by viewModel.lupaSandi.collectAsStateWithLifecycle()
                val sedangProses by viewModel.sedangProses.collectAsStateWithLifecycle()
                val galat by viewModel.galat.collectAsStateWithLifecycle()

                LupaSandiScreen(
                    form = form,
                    sedangProses = sedangProses,
                    galat = galat,
                    onEmailBerubah = { viewModel.ubahEmailLupaSandi(it) },
                    onKirim = { viewModel.kirimLupaSandi() },
                    onKembali = { finishSmooth() }
                )
            }
        }
    }
}
