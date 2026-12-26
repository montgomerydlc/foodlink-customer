package com.example.foodlink_mobile

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.foodlink_mobile.ui.screens.katalog.Katalog
import com.example.foodlink_mobile.ui.screens.katalog.KatalogTipe
import com.example.foodlink_mobile.ui.screens.katalog.KatalogViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Produk Donasi — sekarang layar Compose.
 *
 * Memakai Katalog dan KatalogViewModel yang sama dengan Flash Sale;
 * hanya tipe sumber datanya yang berbeda.
 */
class DonationProductActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: KatalogViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.muat(KatalogTipe.Donasi)

        setContent {
            FoodLinkTheme {
                Katalog(
                    viewModel = viewModel,
                    judul = "Produk Gratis",
                    pesanKosong = "Belum ada produk Gratis",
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
