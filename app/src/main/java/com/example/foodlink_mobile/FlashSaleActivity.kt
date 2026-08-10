package com.example.foodlink_mobile.ui.flashsale

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ShopDetailActivity
import com.example.foodlink_mobile.ui.screens.katalog.KatalogScreen
import com.example.foodlink_mobile.ui.screens.katalog.KatalogTipe
import com.example.foodlink_mobile.ui.screens.katalog.KatalogViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Flash Sale — sekarang layar Compose.
 *
 * Paket tetap `ui.flashsale` supaya entri di AndroidManifest.xml dan import di
 * DashboardActivity tidak perlu diubah.
 *
 * Perilaku klik item dipertahankan: membuka ShopDetailActivity dengan MITRA_ID
 * dan MITRA_NAME dari produk yang diklik.
 */
class FlashSaleActivity : ComponentActivity() {

    private val viewModel: KatalogViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.muat(KatalogTipe.FlashSale)

        setContent {
            FoodLinkTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()

                KatalogScreen(
                    judul = "Flash Sale",
                    state = state,
                    pesanKosong = "Belum ada produk Flash Sale",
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
