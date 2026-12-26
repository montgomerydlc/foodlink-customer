package com.example.foodlink_mobile.ui.flashsale

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.foodlink_mobile.PerluLogin
import com.example.foodlink_mobile.ShopDetailActivity
import com.example.foodlink_mobile.ui.screens.katalog.Katalog
import com.example.foodlink_mobile.ui.screens.katalog.KatalogTipe
import com.example.foodlink_mobile.ui.screens.katalog.KatalogViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Flash Sale — sekarang layar Compose.
 *
 * Paket tetap `ui.flashsale` supaya entri di AndroidManifest.xml dan import di
 * DashboardActivity tidak perlu diubah.
 */
class FlashSaleActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: KatalogViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.muat(KatalogTipe.FlashSale)

        setContent {
            FoodLinkTheme {
                Katalog(
                    viewModel = viewModel,
                    judul = "Flash Sale",
                    pesanKosong = "Belum ada produk Flash Sale",
                    onBack = { finishSmooth() },
                    onBeli = { produk ->
                        startActivity(
                            ShopDetailActivity.intent(
                                this, produk.mitraId, produk.namaToko, produkId = produk.produkId
                            )
                        )
                    }
                )
            }
        }
    }
}
