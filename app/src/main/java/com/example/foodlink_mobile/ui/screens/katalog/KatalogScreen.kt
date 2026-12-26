package com.example.foodlink_mobile.ui.screens.katalog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.components.BannerLokasi
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.InfoLokasi
import com.example.foodlink_mobile.ui.components.ProdukGrid
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.isScrolled
import com.example.foodlink_mobile.ui.components.rememberInfoLokasi
import com.example.foodlink_mobile.ui.screens.laporan.DialogLapor
import com.example.foodlink_mobile.ui.screens.laporan.LaporViewModel
import com.example.foodlink_mobile.ui.screens.produk.ProdukDetailViewModel
import com.example.foodlink_mobile.ui.screens.produk.ProdukSheet
import com.example.foodlink_mobile.utils.LokasiPembeli
import com.example.foodlink_mobile.utils.Titik

/**
 * Katalog lengkap dengan detail produk dan formulir laporannya — isi FlashSaleActivity dan
 * DonationProductActivity.
 *
 * @param onBeli membuka toko produknya, dengan produk itu sudah di keranjang
 */
@Composable
fun Katalog(
    viewModel: KatalogViewModel,
    judul: String,
    pesanKosong: String,
    onBack: () -> Unit,
    onBeli: (Produk) -> Unit,
    detail: ProdukDetailViewModel = viewModel(),
    lapor: LaporViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pembeli by LokasiPembeli.titik.collectAsStateWithLifecycle()

    KatalogScreen(
        judul = judul,
        state = state,
        pesanKosong = pesanKosong,
        pembeli = pembeli,
        infoLokasi = rememberInfoLokasi(),
        onBack = onBack,
        onRetry = { viewModel.muatUlang() },
        onItemClick = detail::buka
    )

    ProdukSheet(detail, pembeli, onLapor = { lapor.laporkanProduk(it.produkId, it.namaProduk) }) { produk ->
        Button(
            onClick = {
                detail.tutup()
                onBeli(produk)
            },
            enabled = produk.stok > 0,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = if (produk.stok > 0) "Pesan di ${produk.namaToko ?: "tokonya"}" else "Stok habis",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    DialogLapor(lapor)
}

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
    pembeli: Titik?,
    infoLokasi: InfoLokasi?,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            BannerLokasi(infoLokasi, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            ProdukGrid(
                state = state,
                onRetry = onRetry,
                onItemClick = onItemClick,
                gridState = gridState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                pesanKosong = pesanKosong,
                pembeli = pembeli
            )
        }
    }
}
