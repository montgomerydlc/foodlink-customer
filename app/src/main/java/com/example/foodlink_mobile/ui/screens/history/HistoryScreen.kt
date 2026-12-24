package com.example.foodlink_mobile.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.StatusPesanan
import com.example.foodlink_mobile.data.Transaksi
import com.example.foodlink_mobile.ui.components.IsiDaftar
import com.example.foodlink_mobile.ui.components.ShimmerBox
import com.example.foodlink_mobile.ui.components.StateContent
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.barisMuatLagi
import com.example.foodlink_mobile.ui.components.bouncyClickable
import com.example.foodlink_mobile.ui.components.shimmerBrush
import com.example.foodlink_mobile.utils.Formatters

/**
 * Layar Riwayat Transaksi.
 *
 * PENGGANTI: HistoryFragment.kt + fragment_history.xml + HistoryAdapter.
 *
 * MASALAH LAMA YANG DIPERBAIKI:
 * 1. HistoryFragment membuat ADAPTER BARU setiap kali data datang
 *    (`val adapter = HistoryAdapter(list); binding.rvHistory.adapter = adapter`).
 *    Mengganti adapter memaksa RecyclerView membuang seluruh view pool dan
 *    membangun ulang semua baris dari nol — recycling jadi tidak ada gunanya.
 * 2. Tiga visibility di-toggle secara potong: progressBar, tvEmpty, rvHistory.
 *    Loading hilang dan list muncul di frame yang sama, tanpa transisi.
 *
 * SEKARANG:
 * - LazyColumn dengan key = kode transaksi. Compose bisa melacak identitas tiap
 *   baris, jadi saat list berubah ia menganimasikan perpindahan alih-alih
 *   menggambar ulang semuanya. Ini padanan DiffUtil, tapi tanpa boilerplate.
 * - StateContent menganimasikan loading -> sukses/kosong/error.
 * - Skeleton shimmer berbentuk seperti kartu transaksi, jadi layout tidak melompat
 *   saat data tiba.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: UiState<IsiDaftar<Transaksi>>,
    sedangMenyegarkan: Boolean,
    onSegarkan: () -> Unit,
    onMuatLagi: () -> Unit,
    onItemClick: (Transaksi) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Riwayat Transaksi",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }

        PullToRefreshBox(
            isRefreshing = sedangMenyegarkan,
            onRefresh = onSegarkan,
            modifier = Modifier.fillMaxSize()
        ) {
            StateContent(
                state = state,
                modifier = Modifier.fillMaxSize(),
                loading = { HistorySkeleton() },
                error = { msg -> PesanKosong(Icons.Rounded.CloudOff, msg, onSegarkan) },
                empty = {
                    PesanKosong(
                        Icons.AutoMirrored.Rounded.ReceiptLong,
                        "Belum ada transaksi. Yuk mulai selamatkan makanan!",
                        onSegarkan
                    )
                }
            ) { isi ->
                // rememberLazyListState menyimpan posisi scroll lewat rememberSaveable
                // di dalamnya, jadi berpindah tab dan kembali TIDAK mengembalikan
                // user ke puncak list — keluhan langsung dari perilaku lama.
                val listState = rememberLazyListState()

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = isi.daftar,
                        // Key stabil: inti dari animasi list yang benar. Tanpa key,
                        // Compose mencocokkan item berdasarkan posisi, sehingga
                        // penghapusan di tengah membuat seluruh list di bawahnya
                        // dianggap berubah.
                        key = { it.kodeTransaksi }
                    ) { trx ->
                        TransaksiCard(
                            trx = trx,
                            onClick = { onItemClick(trx) },
                            // animateItem menganimasikan penempatan, kemunculan, dan
                            // penghilangan item secara otomatis.
                            modifier = Modifier.animateItem()
                        )
                    }
                    barisMuatLagi(isi, onMuatLagi)
                }
            }
        }
    }
}

@Composable
private fun TransaksiCard(
    trx: Transaksi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(scaleDown = 0.98f, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = trx.namaToko ?: "Toko",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(status = trx.statusPesanan)
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = trx.kodeTransaksi,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!trx.detailSingkat.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = trx.detailSingkat,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = Formatters.dateTime(trx.waktu, "d MMM yyyy, HH.mm"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = Formatters.rupiah(trx.totalHarga),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun StatusChip(status: String?) {
    val (label, warna) = when (status) {
        StatusPesanan.PENDING -> "BELUM DIBAYAR" to (Color(0xFFFFE0B2) to Color(0xFFF57C00))
        StatusPesanan.PAID -> "SUDAH DIBAYAR" to (Color(0xFFBBDEFB) to Color(0xFF1976D2))
        StatusPesanan.SIAP_DIAMBIL -> "SIAP DIAMBIL" to (Color(0xFFBBDEFB) to Color(0xFF1976D2))
        StatusPesanan.SELESAI -> "SELESAI" to (Color(0xFFC8E6C9) to Color(0xFF388E3C))
        StatusPesanan.BATAL -> "DIBATALKAN" to (Color(0xFFFFCDD2) to Color(0xFFD32F2F))
        else -> status.orEmpty().uppercase() to (Color(0xFFE0E0E0) to Color(0xFF616161))
    }
    val (bg, fg) = warna

    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Skeleton yang meniru bentuk kartu transaksi.
 *
 * Satu shimmerBrush() dibuat di sini dan dibagikan ke semua baris, jadi kilau
 * melintas sebagai SATU gelombang di seluruh layar — bukan tiap kartu berkilau
 * sendiri-sendiri, yang terlihat berisik.
 */
@Composable
private fun HistorySkeleton() {
    val brush = shimmerBrush()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(5) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row {
                        ShimmerBox(brush, Modifier.width(140.dp).height(15.dp))
                        Spacer(Modifier.weight(1f))
                        ShimmerBox(brush, Modifier.width(64.dp).height(20.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    ShimmerBox(brush, Modifier.width(100.dp).height(11.dp))
                    Spacer(Modifier.height(14.dp))
                    Row {
                        ShimmerBox(brush, Modifier.width(80.dp).height(11.dp))
                        Spacer(Modifier.weight(1f))
                        ShimmerBox(brush, Modifier.width(90.dp).height(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PesanKosong(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    pesan: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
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
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(20.dp)) {
                Text("Coba lagi")
            }
        }
    }
}
