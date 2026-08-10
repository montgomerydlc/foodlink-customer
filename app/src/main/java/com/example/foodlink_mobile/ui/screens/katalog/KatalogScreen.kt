package com.example.foodlink_mobile.ui.screens.katalog

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.ProdukGrid
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.isScrolled

/**
 * Layar katalog produk — dipakai Flash Sale dan Donasi.
 *
 * PENGGANTI: activity_flash_sale.xml + activity_donation_product.xml beserta
 * FlashSaleAdapter dan DonationProductAdapter.
 *
 * PERBAIKAN DARI AUDIT:
 * 1. Kedua Activity memakai LoadingDialog — dialog modal yang MEMBLOKIR layar
 *    selama pemuatan. User hanya melihat kotak abu-abu di atas layar kosong.
 *    Sekarang skeleton shimmer berbentuk kartu produk tampil di tempatnya, jadi
 *    user langsung melihat struktur halaman sebelum datanya tiba.
 * 2. Adapter dibuat ulang setiap kali data datang -> view pool dibuang.
 * 3. Glide tanpa crossfade -> gambar pop-in. Sekarang lewat SmoothAsyncImage.
 */
@Composable
fun KatalogScreen(
    judul: String,
    state: UiState<List<Produk>>,
    pesanKosong: String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onItemClick: (Produk) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            FoodLinkTopBar(
                title = judul,
                onBackClick = onBack,
                scrolled = gridState.isScrolled()
            )
        }
    ) { innerPadding ->
        ProdukGrid(
            state = state,
            onRetry = onRetry,
            onItemClick = onItemClick,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            gridState = gridState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            pesanKosong = pesanKosong
        )
    }
}
