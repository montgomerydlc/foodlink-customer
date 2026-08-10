package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.katalog.KatalogScreen
import com.example.foodlink_mobile.ui.screens.katalog.KatalogTipe
import com.example.foodlink_mobile.ui.screens.katalog.KatalogViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Produk Donasi — sekarang layar Compose.
 *
 * Memakai KatalogScreen dan KatalogViewModel yang sama dengan Flash Sale;
 * hanya tipe sumber datanya yang berbeda.
 */
class DonationProductActivity : ComponentActivity() {

    private val viewModel: KatalogViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.muat(KatalogTipe.Donasi)

        setContent {
            FoodLinkTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()

                KatalogScreen(
                    judul = "Produk Gratis",
                    state = state,
                    pesanKosong = "Belum ada produk Gratis",
                    onBack = { finishSmooth() },
                    onRetry = { viewModel.muatUlang() },
                    onItemClick = { produk ->
                        startActivity(
                            Intent(this, ShopDetailActivity::class.java)
                                .putExtra("MITRA_ID", produk.mitraId)
                                .putExtra("MITRA_NAME", produk.namaToko ?: "Detail Toko")
                        )
                    }
                )
            }
        }
    }
}
