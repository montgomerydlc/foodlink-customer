package com.example.foodlink_mobile.ui.screens.voucher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.VoucherModel
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.ListSkeleton
import com.example.foodlink_mobile.ui.components.PesanLayar
import com.example.foodlink_mobile.ui.components.StateContent
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.bouncyClickable
import com.example.foodlink_mobile.ui.components.isScrolled
import com.example.foodlink_mobile.utils.Formatters

/**
 * Layar Voucher.
 *
 * PENGGANTI: activity_voucher.xml + VoucherAdapter + item_voucher_card.xml.
 *
 * MASALAH LAMA YANG DIPERBAIKI:
 * 1. VoucherAdapter.setData() memanggil notifyDataSetChanged(). Setiap swipe-refresh
 *    membangun ulang SELURUH daftar tanpa animasi apa pun — daftar berkedip.
 *    LazyColumn dengan key = voucher.id tahu persis item mana yang berubah.
 * 2. NumberFormat dibuat baru di setiap onBindViewHolder (VoucherAdapter.kt:73-77).
 *    Sekarang lewat Formatters yang memakai instance ter-cache.
 * 3. `nilaiPotongan.replace(".00", "").toInt()` — toInt() melempar
 *    NumberFormatException dan MEMATIKAN aplikasi kalau server mengirim nilai
 *    seperti "5000.50" atau "5,000". Sekarang di-parse aman dengan fallback 0.
 * 4. Tombol "Salin" memunculkan Toast yang menutupi konten. Diganti Snackbar yang
 *    meluncur dari bawah dan tidak menghalangi daftar.
 * 5. Progress bar dan teks kosong di-toggle secara potong lewat View.VISIBLE/GONE.
 *    Sekarang skeleton -> daftar dengan transisi StateContent.
 *
 * ATURAN TAMPILAN:
 * - "persentase" -> "50%", selain itu ditampilkan sebagai rupiah
 * - kuota == 0 -> "Tidak Terbatas", selain itu yang ditampilkan adalah sisanya
 */
@Composable
fun VoucherScreen(
    state: UiState<List<VoucherModel>>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onUse: (VoucherModel) -> Unit,
    onCopy: (VoucherModel) -> Unit,
    pesan: String?,
    onPesanDitampilkan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pesan) {
        pesan?.let {
            snackbarHostState.showSnackbar(it)
            onPesanDitampilkan()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            FoodLinkTopBar(
                title = "Voucher Tersedia",
                onBackClick = onBack,
                scrolled = listState.isScrolled()
            )
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState, modifier = Modifier.navigationBarsPadding())
        }
    ) { innerPadding ->
        StateContent(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            loading = { ListSkeleton(jumlah = 5, tinggiBaris = 110) },
            error = { msg -> PesanLayar(Icons.Rounded.WifiOff, msg, onRefresh) },
            empty = {
                PesanLayar(
                    Icons.Rounded.ConfirmationNumber,
                    "Belum ada voucher tersedia",
                    onRefresh
                )
            }
        ) { list ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items = list, key = { it.id }) { voucher ->
                    VoucherCard(
                        voucher = voucher,
                        onUse = { onUse(voucher) },
                        onCopy = { onCopy(voucher) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

/**
 * Kartu voucher bergaya kupon.
 *
 * Panel diskon di kiri memakai warna primer penuh dan dipisahkan takik bulat —
 * bentuk yang langsung terbaca sebagai "kupon" tanpa perlu label. item_voucher_card.xml
 * lama hanya dua kotak persegi bersebelahan dengan warna hardcode #5CAB56, yang
 * tidak mengikuti tema dan tidak punya reaksi sentuh sama sekali.
 */
@Composable
private fun VoucherCard(
    voucher: VoucherModel,
    onUse: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            PanelDiskon(voucher)

            // Takik: dua setengah lingkaran berwarna latar yang "menggigit" kartu
            // di garis potong, meniru kupon sungguhan.
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(14.dp)
                        .graphicsLayer { translationY = -7.dp.toPx() }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(14.dp)
                        .graphicsLayer { translationY = 7.dp.toPx() }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                )
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = voucher.namaVoucher,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "Min. belanja ${Formatters.rupiah(voucher.minimalBelanja)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (voucher.kuota == 0) "Kuota: Tidak Terbatas"
                    else "Sisa kuota: ${voucher.sisaKuota ?: voucher.kuota}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                voucher.tanggalSelesai?.let { selesai ->
                    Text(
                        text = "Berlaku s.d. ${Formatters.dateReadable(selesai)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                voucher.produk?.nama?.let { produk ->
                    Text(
                        text = "Khusus: $produk",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                voucher.mitra?.nama?.let { nama ->
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = nama,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    KodeChip(kode = voucher.kodeVoucher, onCopy = onCopy)
                    Spacer(Modifier.width(8.dp))
                    TombolGunakan(onClick = onUse, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Panel kiri: besaran potongan. */
@Composable
private fun PanelDiskon(voucher: VoucherModel) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(92.dp)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = teksPotongan(voucher),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1
            )
            Text(
                text = "POTONGAN",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
            )
        }
    }
}

private fun teksPotongan(voucher: VoucherModel): String =
    if (voucher.tipePotongan == "persentase") "${Formatters.persen(voucher.nilaiPotongan)}%"
    else Formatters.rupiah(voucher.nilaiPotongan?.toDoubleOrNull()?.toInt() ?: 0)

/** Kode voucher; ditekan untuk menyalin. */
@Composable
private fun KodeChip(kode: String, onCopy: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.bouncyClickable(scaleDown = 0.94f, onClick = onCopy)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = kode,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Salin kode",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun TombolGunakan(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .height(34.dp)
            .bouncyClickable(scaleDown = 0.95f, haptic = true, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "Gunakan",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}
