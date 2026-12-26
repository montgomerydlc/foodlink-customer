package com.example.foodlink_mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.ulasan.UlasanTokoScreen
import com.example.foodlink_mobile.ui.screens.ulasan.UlasanTokoViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/** Ulasan pembeli untuk sebuah toko. */
class UlasanTokoActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: UlasanTokoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.mulai(intent.getIntExtra(EXTRA_MITRA, 0))

        setContent {
            FoodLinkTheme {
                val ringkasan by viewModel.ringkasan.collectAsStateWithLifecycle()
                val state by viewModel.ulasan.state.collectAsStateWithLifecycle()

                UlasanTokoScreen(
                    namaToko = intent.getStringExtra(EXTRA_NAMA) ?: "Toko",
                    ringkasan = ringkasan,
                    state = state,
                    onMuatUlang = { viewModel.ulasan.muat() },
                    onMuatLagi = { viewModel.ulasan.muatLagi() },
                    onKembali = { finishSmooth() }
                )
            }
        }
    }

    companion object {
        private const val EXTRA_MITRA = "MITRA_ID"
        private const val EXTRA_NAMA = "NAMA_TOKO"

        fun intent(context: Context, mitraId: Int, namaToko: String): Intent =
            Intent(context, UlasanTokoActivity::class.java)
                .putExtra(EXTRA_MITRA, mitraId)
                .putExtra(EXTRA_NAMA, namaToko)
    }
}
