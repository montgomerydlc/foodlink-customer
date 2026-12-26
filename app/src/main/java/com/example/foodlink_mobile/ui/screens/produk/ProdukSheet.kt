package com.example.foodlink_mobile.ui.screens.produk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.data.UlasanToko
import com.example.foodlink_mobile.data.UlasanTokoResponse
import com.example.foodlink_mobile.ui.components.IsiDaftar
import com.example.foodlink_mobile.ui.components.LabelPenawaran
import com.example.foodlink_mobile.ui.components.ShimmerBox
import com.example.foodlink_mobile.ui.components.SmoothAsyncImage
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.barisMuatLagi
import com.example.foodlink_mobile.ui.screens.ulasan.KartuRingkasan
import com.example.foodlink_mobile.ui.screens.ulasan.KartuUlasan
import com.example.foodlink_mobile.ui.theme.ExpiryOrange
import com.example.foodlink_mobile.ui.theme.WarningAmber
import com.example.foodlink_mobile.utils.Formatters
import com.example.foodlink_mobile.utils.Titik

/**
 * Detail sebuah produk beserta ulasannya. Berupa lembar di atas daftarnya, supaya keranjang dan
 * posisi gulir pembeli tidak hilang.
 *
 * @param tombol yang selalu terlihat di bawah: jumlah pesanan di halaman toko, atau tombol ke
 *   tokonya di katalog
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProdukSheet(
    viewModel: ProdukDetailViewModel,
    pembeli: Titik?,
    onLapor: (Produk) -> Unit,
    tombol: @Composable (Produk) -> Unit
) {
    val terbuka = viewModel.terbuka.collectAsStateWithLifecycle().value ?: return
    val produk by terbuka.produk.collectAsStateWithLifecycle()
    val ringkasan by terbuka.ringkasan.collectAsStateWithLifecycle()
    val ulasan by terbuka.ulasan.state.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = viewModel::tutup,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        // Ruang untuk tombol navigasi ponsel diberikan oleh bilah di bawah, supaya warnanya sampai ke tepi.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "foto") { Foto(produk) }
            item(key = "info") { Info(produk, ringkasan, produk.jarakDari(pembeli)) }
            if (!produk.deskripsi.isNullOrBlank()) {
                item(key = "deskripsi") { Deskripsi(produk.deskripsi.orEmpty()) }
            }
            item(key = "lapor") {
                TextButton(
                    onClick = { onLapor(produk) },
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Icon(Icons.Rounded.Flag, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Laporkan produk ini")
                }
            }
            bagianUlasan(ulasan, ringkasan, onMuatUlang = terbuka.ulasan::muat, onMuatLagi = terbuka.ulasan::muatLagi)
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 12.dp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                tombol(produk)
            }
        }
    }
}

@Composable
private fun Foto(produk: Produk) {
    Box {
        SmoothAsyncImage(
            imageSource = produk.fotoUrl,
            contentDescription = produk.namaProduk,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f),
            shape = RoundedCornerShape(20.dp)
        )
        LabelPenawaran(
            tipe = produk.tipePenawaran,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Info(produk: Produk, ringkasan: UlasanTokoResponse?, jarak: Float?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!produk.kategori.isNullOrBlank()) {
            Text(
                text = produk.kategori,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = produk.namaProduk,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (produk.harga == 0) "Gratis" else Formatters.rupiah(produk.harga),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (produk.hargaNormal > produk.harga) {
                Text(
                    text = Formatters.rupiah(produk.hargaNormal),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = TextDecoration.LineThrough,
                    modifier = Modifier
                        .align(Alignment.Bottom)
                        .padding(bottom = 4.dp)
                )
            }
        }

        BarisIkon(
            ikon = Icons.Rounded.Star,
            warna = WarningAmber,
            teks = listOfNotNull(
                // Selama ulasannya dimuat atau gagal dimuat, belum tentu tidak ada.
                ringkasan?.let { r ->
                    r.rating?.let { "${Formatters.rating(it)} (${Formatters.number(r.jumlahUlasan)} ulasan)" } ?: "Belum ada ulasan"
                },
                Formatters.terjual(produk.terjual),
                if (produk.stok > 0) "Stok ${Formatters.number(produk.stok)}" else "Stok habis"
            ).joinToString(" · ")
        )
        if (!produk.namaToko.isNullOrBlank()) {
            BarisIkon(
                ikon = Icons.Rounded.Storefront,
                teks = listOfNotNull(produk.namaToko, jarak?.let { Formatters.jarak(it) }).joinToString(" · ")
            )
        }
        Formatters.waktuAmbil(produk.waktuAmbilMulai, produk.waktuAmbilSelesai)?.let {
            BarisIkon(ikon = Icons.Rounded.AccessTime, teks = "Diambil $it")
        }
        if (!produk.waktuKadaluarsa.isNullOrEmpty()) {
            BarisIkon(
                ikon = Icons.Rounded.EventBusy,
                warna = ExpiryOrange,
                teks = "Kedaluwarsa ${Formatters.dateTime(produk.waktuKadaluarsa, "d MMM yyyy, HH.mm")}"
            )
        }
    }
}

@Composable
private fun BarisIkon(
    ikon: ImageVector,
    teks: String,
    warna: Color = MaterialTheme.colorScheme.primary
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(ikon, null, tint = warna, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = teks,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun Deskripsi(teks: String) {
    Column {
        JudulBagian("Deskripsi")
        Spacer(Modifier.height(4.dp))
        Text(
            text = teks,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun JudulBagian(teks: String) {
    Text(
        text = teks,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
}

private fun LazyListScope.bagianUlasan(
    state: UiState<IsiDaftar<UlasanToko>>,
    ringkasan: UlasanTokoResponse?,
    onMuatUlang: () -> Unit,
    onMuatLagi: () -> Unit
) {
    item(key = "judul-ulasan") { JudulBagian("Ulasan pembeli") }

    when (state) {
        is UiState.Loading -> item(key = "ulasan-dimuat") {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                shape = RoundedCornerShape(16.dp)
            )
        }

        is UiState.Empty -> item(key = "ulasan-kosong") { Keterangan("Produk ini belum punya ulasan.") }

        is UiState.Error -> item(key = "ulasan-galat") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Keterangan(state.message, Modifier.weight(1f))
                TextButton(onClick = onMuatUlang) { Text("Coba lagi") }
            }
        }

        is UiState.Success -> {
            ringkasan?.rating?.let { rating ->
                item(key = "ringkasan") { KartuRingkasan(rating, ringkasan) }
            }
            items(state.data.daftar, key = { "ulasan-${it.id}" }) { KartuUlasan(it) }
            barisMuatLagi(state.data, onMuatLagi)
        }
    }
}

@Composable
private fun Keterangan(teks: String, modifier: Modifier = Modifier) {
    Text(
        text = teks,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}
