package com.example.foodlink_mobile.ui.screens.ulasan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.Transaksi
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.IsiDaftar
import com.example.foodlink_mobile.ui.components.ListSkeleton
import com.example.foodlink_mobile.ui.components.PesanLayar
import com.example.foodlink_mobile.ui.components.StateContent
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.barisMuatLagi
import com.example.foodlink_mobile.ui.components.bouncyClickable
import com.example.foodlink_mobile.utils.Formatters

/** Memilih pesanan yang mau diulas. Dibuka dari menu Rating & Ulasan. */
@Composable
fun BelumDiulasScreen(
    state: UiState<IsiDaftar<Transaksi>>,
    onMuatUlang: () -> Unit,
    onMuatLagi: () -> Unit,
    onPilih: (Transaksi) -> Unit,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FoodLinkTopBar(title = "Rating & Ulasan", onBackClick = onKembali) }
    ) { padding ->
        StateContent(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            loading = { ListSkeleton() },
            error = { pesan -> PesanLayar(Icons.Rounded.CloudOff, pesan, onRetry = onMuatUlang) },
            empty = {
                PesanLayar(
                    Icons.Rounded.StarOutline,
                    "Belum ada pesanan yang bisa diulas. Pesanan bisa diulas setelah diambil di toko."
                )
            }
        ) { isi ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "petunjuk") {
                    Text(
                        text = "Pilih pesanan yang ingin Anda ulas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(isi.daftar, key = { it.kodeTransaksi }) { pesanan ->
                    BarisPesanan(pesanan, onClick = { onPilih(pesanan) }, modifier = Modifier.animateItem())
                }
                barisMuatLagi(isi, onMuatLagi)
            }
        }
    }
}

@Composable
private fun BarisPesanan(pesanan: Transaksi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(scaleDown = 0.98f, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pesanan.namaToko ?: "Toko",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = listOfNotNull(
                        pesanan.detailSingkat?.ifBlank { null },
                        Formatters.dateTime(pesanan.waktu, "d MMM yyyy, HH.mm")
                    ).joinToString("\n"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
