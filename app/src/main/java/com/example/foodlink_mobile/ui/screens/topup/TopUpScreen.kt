package com.example.foodlink_mobile.ui.screens.topup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.MutasiPoin
import com.example.foodlink_mobile.data.TopUp
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.IsiDaftar
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.barisMuatLagi
import com.example.foodlink_mobile.ui.screens.auth.KolomIsian
import com.example.foodlink_mobile.ui.screens.auth.TombolUtama
import com.example.foodlink_mobile.ui.theme.NadaStatus
import com.example.foodlink_mobile.utils.Formatters

private val PILIHAN_JUMLAH = listOf(10_000, 20_000, 50_000, 100_000, 200_000, 500_000)

private const val POLA_WAKTU = "d MMM yyyy, HH.mm"

@Composable
fun TopUpScreen(
    poin: Int,
    form: TopUpViewModel.Form,
    sedangProses: Boolean,
    topUp: UiState<IsiDaftar<TopUp>>,
    mutasi: UiState<IsiDaftar<MutasiPoin>>,
    pesan: String?,
    onPesanDitampilkan: () -> Unit,
    onJumlahBerubah: (String) -> Unit,
    onTopUp: () -> Unit,
    onBayar: (TopUp) -> Unit,
    onCekStatus: (TopUp) -> Unit,
    onMuatUlang: () -> Unit,
    onMuatTopUpLagi: () -> Unit,
    onMuatMutasiLagi: () -> Unit,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(pesan) {
        if (pesan != null) {
            snackbar.showSnackbar(pesan)
            onPesanDitampilkan()
        }
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        modifier = modifier,
        topBar = { FoodLinkTopBar(title = "Top Up & Riwayat Poin", onBackClick = onKembali) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "saldo") { KartuSaldo(poin) }
            item(key = "form") { FormTopUp(form, sedangProses, onJumlahBerubah, onTopUp) }
            item(key = "tab") {
                TabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                    listOf("Riwayat Top Up", "Mutasi Poin").forEachIndexed { indeks, judul ->
                        Tab(selected = tab == indeks, onClick = { tab = indeks }, text = { Text(judul) })
                    }
                }
            }

            if (tab == 0) {
                daftar(topUp, "Belum ada top up.", onMuatUlang, onMuatTopUpLagi) { isi ->
                    items(isi, key = { "topup-${it.id}" }) {
                        BarisTopUp(it, onBayar = { onBayar(it) }, onCekStatus = { onCekStatus(it) })
                    }
                }
            } else {
                daftar(mutasi, "Belum ada poin yang masuk atau keluar.", onMuatUlang, onMuatMutasiLagi) { isi ->
                    items(isi, key = { "mutasi-${it.id}" }) { BarisMutasi(it) }
                }
            }
        }
    }
}

/** Isi tab di dalam daftar yang sama dengan formnya, supaya seluruh layar bergulir bersama. */
private fun <T> LazyListScope.daftar(
    state: UiState<IsiDaftar<T>>,
    kosong: String,
    onMuatUlang: () -> Unit,
    onMuatLagi: () -> Unit,
    baris: LazyListScope.(List<T>) -> Unit
) {
    when (state) {
        is UiState.Success -> {
            baris(state.data.daftar)
            barisMuatLagi(state.data, onMuatLagi)
        }

        UiState.Loading -> item(key = "memuat") {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        UiState.Empty -> item(key = "kosong") { Keterangan(kosong) }

        is UiState.Error -> item(key = "galat") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Keterangan(state.message)
                TextButton(onClick = onMuatUlang) { Text("Coba lagi") }
            }
        }
    }
}

@Composable
private fun Keterangan(teks: String) {
    Text(
        text = teks,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    )
}

@Composable
private fun KartuSaldo(poin: Int) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Foodlink Points",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = Formatters.number(poin),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = "1 poin = Rp 1 untuk membayar pesanan",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun FormTopUp(
    form: TopUpViewModel.Form,
    sedangProses: Boolean,
    onJumlahBerubah: (String) -> Unit,
    onTopUp: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PILIHAN_JUMLAH.chunked(3).forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                baris.forEach { jumlah ->
                    val terpilih = form.nilai == jumlah
                    OutlinedButton(
                        onClick = { onJumlahBerubah(jumlah.toString()) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
                        border = BorderStroke(
                            if (terpilih) 2.dp else 1.dp,
                            if (terpilih) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = Formatters.number(jumlah),
                            fontWeight = if (terpilih) FontWeight.Bold else FontWeight.Normal,
                            color = if (terpilih) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        KolomIsian(
            nilai = form.jumlah,
            onNilaiBerubah = onJumlahBerubah,
            label = "Jumlah lain (Rp)",
            ikon = Icons.Rounded.Payments,
            jenis = KeyboardType.Number,
            imeAction = ImeAction.Done,
            onSelesai = onTopUp,
            galat = form.galat
        )

        TombolUtama(
            teks = if (form.nilai > 0) "Top Up ${Formatters.rupiah(form.nilai)}" else "Top Up",
            onClick = onTopUp,
            sedangProses = sedangProses
        )
    }
}

@Composable
private fun KartuBaris(isi: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) { isi() }
    }
}

@Composable
private fun BarisTopUp(topUp: TopUp, onBayar: () -> Unit, onCekStatus: () -> Unit) {
    KartuBaris {
        BarisDuaSisi(
            judul = Formatters.rupiah(topUp.jumlah),
            keterangan = Formatters.dateTime(topUp.waktu, POLA_WAKTU),
            kanan = when {
                topUp.menunggu -> "Belum dibayar"
                topUp.berhasil -> "Berhasil"
                else -> "Gagal"
            },
            warnaKanan = when {
                topUp.menunggu -> NadaStatus.Menunggu.teks
                topUp.berhasil -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.error
            }
        )

        if (topUp.menunggu) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCekStatus, modifier = Modifier.weight(1f)) { Text("Cek Status") }
                if (topUp.tagihan != null) {
                    OutlinedButton(onClick = onBayar, modifier = Modifier.weight(1f)) { Text("Lanjut Bayar") }
                }
            }
        }
    }
}

@Composable
private fun BarisMutasi(mutasi: MutasiPoin) {
    val masuk = mutasi.jumlah >= 0
    KartuBaris {
        BarisDuaSisi(
            judul = mutasi.keterangan ?: "Perubahan poin",
            keterangan = "${Formatters.dateTime(mutasi.waktu, POLA_WAKTU)}\nSaldo ${Formatters.number(mutasi.saldoSesudah)}",
            kanan = (if (masuk) "+" else "") + Formatters.number(mutasi.jumlah),
            warnaKanan = if (masuk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun BarisDuaSisi(judul: String, keterangan: String, kanan: String, warnaKanan: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = judul,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = keterangan,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = kanan,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = warnaKanan
        )
    }
}
