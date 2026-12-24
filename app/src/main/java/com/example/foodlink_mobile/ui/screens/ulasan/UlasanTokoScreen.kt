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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.UlasanToko
import com.example.foodlink_mobile.data.UlasanTokoResponse
import com.example.foodlink_mobile.ui.components.BintangRating
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.IsiDaftar
import com.example.foodlink_mobile.ui.components.ListSkeleton
import com.example.foodlink_mobile.ui.components.PesanLayar
import com.example.foodlink_mobile.ui.components.StateContent
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.barisMuatLagi
import com.example.foodlink_mobile.ui.theme.WarningAmber
import com.example.foodlink_mobile.utils.Formatters

/** Rata-rata dan daftar ulasan sebuah toko, dibuka dari halaman toko. */
@Composable
fun UlasanTokoScreen(
    namaToko: String,
    ringkasan: UlasanTokoResponse?,
    state: UiState<IsiDaftar<UlasanToko>>,
    onMuatUlang: () -> Unit,
    onMuatLagi: () -> Unit,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FoodLinkTopBar(title = "Ulasan $namaToko", onBackClick = onKembali) }
    ) { padding ->
        StateContent(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            loading = { ListSkeleton() },
            error = { pesan -> PesanLayar(Icons.Rounded.CloudOff, pesan, onRetry = onMuatUlang) },
            empty = { PesanLayar(Icons.Rounded.StarOutline, "Toko ini belum punya ulasan.") }
        ) { isi ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (ringkasan?.rating != null) {
                    item(key = "ringkasan") { KartuRingkasan(ringkasan.rating, ringkasan) }
                }
                items(isi.daftar, key = { it.id }) { KartuUlasan(it) }
                barisMuatLagi(isi, onMuatLagi)
            }
        }
    }
}

@Composable
private fun Kartu(isi: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        isi()
    }
}

@Composable
private fun KartuRingkasan(rating: Double, ringkasan: UlasanTokoResponse) {
    Kartu {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = Formatters.rating(rating),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${Formatters.number(ringkasan.jumlahUlasan)} ulasan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.width(24.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ringkasan.perBintang.orEmpty().forEach { baris ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = baris.bintang.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(16.dp)
                        )
                        LinearProgressIndicator(
                            progress = { baris.jumlah.toFloat() / ringkasan.jumlahUlasan.coerceAtLeast(1) },
                            color = WarningAmber,
                            trackColor = MaterialTheme.colorScheme.outlineVariant,
                            drawStopIndicator = {},
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KartuUlasan(ulasan: UlasanToko) {
    Kartu {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ulasan.nama ?: "Pengguna",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ulasan.waktu.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            BintangRating(rating = ulasan.rating)
            if (!ulasan.komentar.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = ulasan.komentar,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
