package com.example.foodlink_mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.Produk

/**
 * Grid produk 2 kolom dengan state loading/kosong/error yang teranimasi.
 *
 * SATU komponen ini menggantikan tiga RecyclerView + GridLayoutManager di
 * FlashSaleActivity, DonationProductActivity, dan ShopDetailActivity.
 *
 * KENAPA GRID INI LEBIH RINGAN DARI RecyclerView SEBELUMNYA:
 * Ketiga Activity membuat instance adapter BARU setiap kali data datang
 * (`adapter = FlashSaleAdapter(...)` lalu `rv.adapter = adapter`). Mengganti
 * adapter memaksa RecyclerView membuang seluruh view pool — semua ViewHolder yang
 * sudah dibangun dibuang dan dibuat ulang dari nol. Recycling, yang merupakan satu-
 * satunya alasan memakai RecyclerView, jadi tidak terpakai. LazyVerticalGrid
 * mendaur ulang berdasarkan key, jadi data baru hanya mengubah yang memang berubah.
 *
 * key = produkId: tanpa ini Compose mencocokkan item berdasarkan posisi, sehingga
 * satu produk habis di tengah list membuat semua item di bawahnya dianggap berubah.
 */
@Composable
fun ProdukGrid(
    state: UiState<List<Produk>>,
    onRetry: () -> Unit,
    onItemClick: (Produk) -> Unit,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    pesanKosong: String = "Belum ada produk di sini",
    qtyOf: ((Produk) -> Int)? = null,
    onQtyChange: ((Produk, Int) -> Unit)? = null,
    onStokHabis: (() -> Unit)? = null
) {
    StateContent(
        state = state,
        modifier = modifier.fillMaxSize(),
        loading = { ProdukGridSkeleton(contentPadding) },
        error = { msg -> PesanLayar(Icons.Rounded.CloudOff, msg, onRetry) },
        empty = { PesanLayar(Icons.Rounded.Inventory2, pesanKosong, onRetry) }
    ) { list ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = list,
                key = { it.produkId }
            ) { produk ->
                ProdukCard(
                    produk = produk,
                    onClick = { onItemClick(produk) },
                    qty = qtyOf?.invoke(produk),
                    onQtyChange = onQtyChange?.let { ubah -> { baru -> ubah(produk, baru) } },
                    onStokHabis = onStokHabis,
                    // animateItem: item yang hilang menyusut keluar dan sisanya
                    // bergeser mengisi tempatnya. Ini yang dulu tidak mungkin
                    // dilakukan karena notifyDataSetChanged mematikan animasi item.
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

/**
 * Skeleton grid: 6 kartu berkilau serempak.
 *
 * Satu brush dibagi ke semua kartu supaya kilau melintas sebagai SATU gelombang.
 * Kalau tiap kartu punya brush sendiri, kilaunya tidak sefase dan layar terlihat
 * berkedip berantakan.
 */
@Composable
private fun ProdukGridSkeleton(contentPadding: PaddingValues) {
    val brush = shimmerBrush()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        // Skeleton tidak boleh bisa di-scroll: belum ada isi untuk dijelajahi,
        // dan scroll pada konten palsu terasa seperti bug.
        userScrollEnabled = false
    ) {
        items(6) { ProdukCardSkeleton(brush) }
    }
}

/** Pesan kosong/error yang dipakai bersama oleh grid dan list. */
@Composable
fun PesanLayar(
    icon: ImageVector,
    pesan: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = pesan,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                Spacer(Modifier.height(20.dp))
                OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(20.dp)) {
                    Text("Coba lagi")
                }
            }
        }
    }
}

/** Skeleton daftar vertikal (dipakai layar daftar toko). */
@Composable
fun ListSkeleton(
    jumlah: Int = 6,
    tinggiBaris: Int = 88,
    modifier: Modifier = Modifier
) {
    val brush = shimmerBrush()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(jumlah) {
            ShimmerBox(
                brush,
                Modifier
                    .fillMaxWidth()
                    .height(tinggiBaris.dp),
                RoundedCornerShape(14.dp)
            )
        }
    }
}
