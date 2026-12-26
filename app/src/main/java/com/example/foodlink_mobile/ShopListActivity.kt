package com.example.foodlink_mobile

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.components.rememberInfoLokasi
import com.example.foodlink_mobile.ui.screens.shoplist.ShopListScreen
import com.example.foodlink_mobile.ui.screens.shoplist.ShopListViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.LokasiPembeli
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Daftar Toko — sekarang layar Compose.
 */
class ShopListActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: ShopListViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.muat()

        setContent {
            FoodLinkTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val kueri by viewModel.kueri.collectAsStateWithLifecycle()
                val pembeli by LokasiPembeli.titik.collectAsStateWithLifecycle()

                ShopListScreen(
                    state = state,
                    kueri = kueri,
                    pembeli = pembeli,
                    infoLokasi = rememberInfoLokasi(),
                    onKueriChange = viewModel::cari,
                    onRetry = { viewModel.muat(paksa = true) },
                    onBack = { finishSmooth() },
                    onItemClick = { mitra ->
                        startActivity(ShopDetailActivity.intent(this, mitra.id.toInt(), mitra.nama))
                    }
                )
            }
        }
    }
}
