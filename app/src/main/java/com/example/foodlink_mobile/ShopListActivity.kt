package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.shoplist.ShopListScreen
import com.example.foodlink_mobile.ui.screens.shoplist.ShopListViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Daftar Toko — sekarang layar Compose.
 *
 * Ekstra intent ke ShopDetailActivity dipertahankan persis: MITRA_ID sebagai Int
 * (id di model Mitra bertipe Long, jadi .toInt() tetap dipakai seperti kode lama)
 * dan MITRA_NAME sebagai String.
 */
class ShopListActivity : ComponentActivity() {

    private val viewModel: ShopListViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.muat()

        setContent {
            FoodLinkTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val kueri by viewModel.kueri.collectAsStateWithLifecycle()

                ShopListScreen(
                    state = state,
                    kueri = kueri,
                    onKueriChange = viewModel::cari,
                    onRetry = { viewModel.muat(paksa = true) },
                    onBack = { finishSmooth() },
                    onItemClick = { mitra ->
                        startActivity(
                            Intent(this, ShopDetailActivity::class.java)
                                .putExtra("MITRA_ID", mitra.id.toInt())
                                .putExtra("MITRA_NAME", mitra.nama)
                        )
                    }
                )
            }
        }
    }
}
