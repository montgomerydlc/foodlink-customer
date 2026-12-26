package com.example.foodlink_mobile.ui.screens.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodlink_mobile.data.DetailItem
import com.example.foodlink_mobile.data.DetailTransaksiResponse
import com.example.foodlink_mobile.data.StatusPesanan
import com.example.foodlink_mobile.data.UlasanRequest
import com.example.foodlink_mobile.ui.components.BintangRating
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.PesanLayar
import com.example.foodlink_mobile.ui.components.ShimmerBox
import com.example.foodlink_mobile.ui.components.SmoothAsyncImage
import com.example.foodlink_mobile.ui.components.StateContent
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.bouncyClickable
import com.example.foodlink_mobile.ui.components.isScrolled
import com.example.foodlink_mobile.ui.screens.detail.DetailTransaksiViewModel.Proses
import com.example.foodlink_mobile.ui.components.shimmerBrush
import com.example.foodlink_mobile.ui.components.slideDownExit
import com.example.foodlink_mobile.ui.components.slideUpEnter
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.ui.theme.WarningAmber
import com.example.foodlink_mobile.utils.Formatters

/**
 * DETAIL TRANSAKSI — pengganti activity_detail_transaksi.xml + item_detail_produk.xml.
 *
 * MASALAH YANG DIPERBAIKI (dari audit):
 *
 * 1. LOOP INFLATE TANPA DAUR ULANG. Kode lama menghapus seluruh isi layoutItems lalu
 *    meng-inflate satu view per item ke dalam LinearLayout
 *    (DetailTransaksiActivity.kt:211-221). Tidak ada RecyclerView, jadi tidak ada
 *    daur ulang sama sekali: transaksi 12 item = 12 inflate + 12 request Glide
 *    sekaligus di thread utama. Dan setiap refresh — termasuk tiap kali hitung
 *    mundur habis — mengulangi seluruh proses dari nol. Sekarang satu LazyColumn:
 *    hanya baris yang terlihat yang dibangun, dan yang sudah ada dipakai ulang.
 *
 * 2. LoadingDialog MODAL. "Memuat detail..." menutupi seluruh layar setiap kali data
 *    disegarkan, termasuk saat refresh otomatis dari hitung mundur — layar tiba-tiba
 *    terkunci tanpa user melakukan apa pun. Sekarang: skeleton shimmer pada pemuatan
 *    pertama, garis progres tipis di bawah top bar saat menyegarkan.
 *
 * 3. PERUBAHAN STATUS TANPA TRANSISI. Status, kartu pending dan nomor VA berpindah
 *    lewat View.VISIBLE/GONE — potong, tanpa animasi. Sekarang lewat StateContent
 *    dan AnimatedVisibility.
 *
 * 4. ic_launcher_foreground SEBAGAI PLACEHOLDER FOTO MAKANAN (lewat ImageHelper).
 *    Diganti shimmer melalui SmoothAsyncImage.
 *
 * 5. HITUNG MUNDUR YANG MELOMPAT. tvCountdown lama hanya menulis ulang teks tiap
 *    detik. Sekarang angkanya juga berdenyut halus saat masuk lima menit terakhir —
 *    urgensi tersampaikan tanpa perlu membaca angkanya.
 */
@Composable
fun DetailTransaksiScreen(
    state: UiState<DetailTransaksiResponse>,
    hitungMundur: DetailTransaksiViewModel.HitungMundur?,
    sedangMenyegarkan: Boolean,
    proses: Proses?,
    pesan: String?,
    onPesanDitampilkan: () -> Unit,
    onBack: () -> Unit,
    onMuatUlang: () -> Unit,
    onBayar: () -> Unit,
    onCekStatus: () -> Unit,
    onGantiMetode: () -> Unit,
    onBatalkan: () -> Unit,
    onSalin: (label: String, isi: String) -> Unit,
    onTelepon: (String) -> Unit,
    onBeriUlasan: (DetailTransaksiResponse) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pesan) {
        val teks = pesan ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(teks)
        onPesanDitampilkan()
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                FoodLinkTopBar(
                    title = "Detail Transaksi",
                    onBackClick = onBack,
                    scrolled = listState.isScrolled(),
                    actions = {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .bouncyClickable(onClick = onMuatUlang),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Muat ulang",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
                // Umpan balik refresh yang TIDAK memblokir: user tetap bisa
                // menggulir dan membaca data lama sementara data baru datang.
                AnimatedVisibility(
                    visible = sedangMenyegarkan,
                    enter = fadeIn(Motion.enterSpec()),
                    exit = fadeOut(Motion.exitSpec())
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                }
            }
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState, modifier = Modifier.navigationBarsPadding()) {
                Snackbar(snackbarData = it, shape = RoundedCornerShape(12.dp))
            }
        }
    ) { padding ->
        StateContent(
            state = state,
            modifier = Modifier.padding(padding),
            loading = { DetailSkeleton() },
            error = { pesanError ->
                PesanLayar(
                    icon = Icons.Rounded.WifiOff,
                    pesan = pesanError,
                    onRetry = onMuatUlang
                )
            },
            success = { data ->
                IsiDetail(
                    data = data,
                    hitungMundur = hitungMundur,
                    proses = proses,
                    listState = listState,
                    onBayar = onBayar,
                    onCekStatus = onCekStatus,
                    onGantiMetode = onGantiMetode,
                    onBatalkan = onBatalkan,
                    onSalin = onSalin,
                    onTelepon = onTelepon,
                    onBeriUlasan = onBeriUlasan
                )
            }
        )
    }
}

@Composable
private fun IsiDetail(
    data: DetailTransaksiResponse,
    hitungMundur: DetailTransaksiViewModel.HitungMundur?,
    proses: Proses?,
    listState: LazyListState,
    onBayar: () -> Unit,
    onCekStatus: () -> Unit,
    onGantiMetode: () -> Unit,
    onBatalkan: () -> Unit,
    onSalin: (label: String, isi: String) -> Unit,
    onTelepon: (String) -> Unit,
    onBeriUlasan: (DetailTransaksiResponse) -> Unit
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "status") { KartuStatus(data) }

        if (data.menungguBayar) {
            item(key = "pending") {
                KartuPending(
                    data = data,
                    hitungMundur = hitungMundur,
                    proses = proses,
                    onBayar = onBayar,
                    onCekStatus = onCekStatus,
                    onGantiMetode = onGantiMetode,
                    onBatalkan = onBatalkan,
                    onSalin = onSalin
                )
            }
        }

        if (data.bisaDiulas || data.ulasan != null) {
            item(key = "ulasan") {
                KartuUlasan(ulasan = data.ulasan, onBeriUlasan = { onBeriUlasan(data) })
            }
        }

        item(key = "toko") { KartuToko(data, onTelepon) }

        item(key = "judul-item") {
            Text(
                text = "Rincian Pesanan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Kunci gabungan indeks: satu transaksi bisa memuat nama produk yang sama
        // dua kali (mis. dibeli dari dua batch), jadi nama saja bukan kunci unik.
        itemsIndexed(
            items = data.items,
            key = { indeks, item -> "${item.namaProduk}-$indeks" }
        ) { _, item ->
            BarisItem(item)
        }

        item(key = "biaya") { KartuRincianBiaya(data) }
    }
}

// ------------------------------------------------------------------- STATUS

/** Warna + ikon per status. */
private data class TampilanStatus(
    val teks: String,
    val warna: Color,
    val ikon: ImageVector
)

@Composable
private fun tampilanStatus(status: String): TampilanStatus = when (status) {
    StatusPesanan.PAID, StatusPesanan.SIAP_DIAMBIL ->
        TampilanStatus("PEMBAYARAN SUKSES", MaterialTheme.colorScheme.primary, Icons.Rounded.CheckCircle)
    StatusPesanan.SELESAI ->
        TampilanStatus("SELESAI", MaterialTheme.colorScheme.primary, Icons.Rounded.CheckCircle)
    StatusPesanan.PENDING -> TampilanStatus("MENUNGGU PEMBAYARAN", WarningAmber, Icons.Rounded.HourglassEmpty)
    StatusPesanan.BATAL -> TampilanStatus("DIBATALKAN", MaterialTheme.colorScheme.error, Icons.Rounded.Cancel)
    else -> TampilanStatus(
        status.uppercase(), MaterialTheme.colorScheme.onSurfaceVariant, Icons.Rounded.AccessTime
    )
}

@Composable
private fun KartuStatus(data: DetailTransaksiResponse) {
    val tampilan = tampilanStatus(data.status)

    // Warna dianimasikan: saat pembayaran terverifikasi dan layar disegarkan,
    // oranye berubah menjadi hijau secara bertahap. Perubahan warna yang
    // dianimasikan terbaca sebagai "sesuatu baru saja terjadi" — potong instan
    // sering tidak tertangkap mata sama sekali.
    val warna by animateColorAsState(
        targetValue = tampilan.warna,
        animationSpec = Motion.fadeSpec(),
        label = "warnaStatus"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 22.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(warna.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tampilan.ikon,
                    contentDescription = null,
                    tint = warna,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = tampilan.teks,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = warna,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = data.tanggal.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "ID: ${data.kodeTransaksi}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            when (data.status) {
                StatusPesanan.PENDING -> KeteranganStatus(
                    "Transaksi Anda belum lunas, silakan lunasi terlebih dahulu",
                    MaterialTheme.colorScheme.error
                )

                StatusPesanan.BATAL -> KeteranganStatus(
                    data.alasanBatal ?: "Pesanan ini sudah dibatalkan."
                )

                StatusPesanan.SELESAI -> KeteranganStatus(
                    if (data.waktuDiambil == null) "Pesanan sudah diambil."
                    else "Diambil pada ${Formatters.dateTime(data.waktuDiambil, "d MMM yyyy, HH.mm")}"
                )

                else -> KodeAmbil(data)
            }
        }
    }
}

@Composable
private fun KeteranganStatus(teks: String, warna: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text = teks,
        style = MaterialTheme.typography.bodyMedium,
        color = warna,
        textAlign = TextAlign.Center
    )
}

/**
 * Kode yang ditunjukkan ke kasir, elemen paling menonjol di layar. Hanya untuk pesanan yang sudah
 * lunas dan belum diambil: server memang belum mengirim kodenya sebelum itu.
 */
@Composable
private fun KodeAmbil(data: DetailTransaksiResponse) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = data.kodeAmbil ?: data.kodeTransaksi,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp)
        )
    }

    Spacer(Modifier.height(8.dp))

    Text(
        text = "Tunjukkan kode ini ke kasir",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Formatters.waktuAmbil(data.waktuAmbilMulai, data.waktuAmbilSelesai)?.let { waktu ->
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.AccessTime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Ambil $waktu",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ------------------------------------------------------------------ PENDING

@Composable
private fun KartuPending(
    data: DetailTransaksiResponse,
    hitungMundur: DetailTransaksiViewModel.HitungMundur?,
    proses: Proses?,
    onBayar: () -> Unit,
    onCekStatus: () -> Unit,
    onGantiMetode: () -> Unit,
    onBatalkan: () -> Unit,
    onSalin: (label: String, isi: String) -> Unit
) {
    val masihBisaDibayar = hitungMundur?.habis != true
    val sedangCekStatus = proses == Proses.CEK_STATUS
    val sedangBatalkan = proses == Proses.MEMBATALKAN

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = WarningAmber.copy(alpha = 0.08f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            PenghitungWaktu(hitungMundur, data.batasBayar)

            if (masihBisaDibayar && !data.vaNumber.isNullOrEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Metode: ${DetailTransaksiViewModel.labelMetode(data)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                data.kodeBiller?.let { kode ->
                    Spacer(Modifier.height(10.dp))
                    BarisNomor("Kode Perusahaan", kode, onSalin)
                }
                Spacer(Modifier.height(10.dp))
                BarisNomor(
                    label = if (data.kodeBiller == null) "Nomor Virtual Account / Kode Bayar" else "Nomor Tagihan",
                    nomor = data.vaNumber,
                    onSalin = onSalin
                )
            }

            Spacer(Modifier.height(18.dp))

            if (masihBisaDibayar && data.tagihan != null) {
                Button(
                    onClick = onBayar,
                    enabled = proses == null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Bayar Sekarang", fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (masihBisaDibayar) {
                    OutlinedButton(
                        onClick = onGantiMetode,
                        enabled = proses == null,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ganti Metode", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = onCekStatus,
                    enabled = proses == null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Indikator DI DALAM tombol, bukan dialog yang menutup layar:
                    // aksi yang dijalankan tetap terlihat menempel pada tombolnya.
                    if (sedangCekStatus) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (sedangCekStatus) "Mengecek" else "Cek Status",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            TextButton(
                onClick = onBatalkan,
                enabled = proses == null && data.bisaDibatalkan,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (sedangBatalkan) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (sedangBatalkan) "Membatalkan..." else "Batalkan Transaksi")
            }
        }
    }
}

/**
 * Hitung mundur dengan denyut saat mendesak.
 *
 * Denyutnya sengaja sangat halus (1.0 -> 1.04) dan hanya aktif di lima menit
 * terakhir. Animasi terus-menerus pada teks yang tidak mendesak justru merusak
 * keterbacaan; di sini gerakan MENYAMPAIKAN sesuatu, bukan sekadar hiasan.
 */
@Composable
private fun PenghitungWaktu(hitungMundur: DetailTransaksiViewModel.HitungMundur?, batasBayar: String?) {
    if (hitungMundur == null) return

    val warna by animateColorAsState(
        targetValue = when {
            hitungMundur.mendesak -> MaterialTheme.colorScheme.error
            isSystemInDarkTheme() -> WarningAmber
            else -> Color(0xFFBF360C)
        },
        animationSpec = Motion.fadeSpec(),
        label = "warnaCountdown"
    )

    val denyut = rememberInfiniteTransition(label = "denyut")
    val skala by denyut.animateFloat(
        initialValue = 1f,
        targetValue = if (hitungMundur.mendesak && !hitungMundur.habis) 1.04f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = Motion.Standard),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skalaDenyut"
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.AccessTime,
            contentDescription = null,
            tint = warna,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = when {
                    hitungMundur.habis -> "Pesanan ini akan dibatalkan otomatis"
                    batasBayar != null -> "Bayar sebelum $batasBayar WIB"
                    else -> "Sisa waktu pembayaran"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (hitungMundur.habis) "Waktu pembayaran habis" else hitungMundur.teks,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = warna,
                // graphicsLayer: skala diterapkan di fase DRAW, jadi denyut per
                // detik tidak memicu relayout kartu di sekelilingnya.
                modifier = Modifier.graphicsLayer {
                    scaleX = skala
                    scaleY = skala
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
            )
        }
    }
}

@Composable
private fun BarisNomor(label: String, nomor: String, onSalin: (label: String, isi: String) -> Unit) {
    Text(
        text = "$label:",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(6.dp))
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = nomor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .bouncyClickable(haptic = true, onClick = { onSalin(label, nomor) }),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Salin $label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// --------------------------------------------------------------------- TOKO

@Composable
private fun KartuToko(data: DetailTransaksiResponse, onTelepon: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = data.mitraNama ?: "Toko",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = data.alamatMitra ?: "-",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!data.teleponMitra.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .bouncyClickable(onClick = { onTelepon(data.teleponMitra) }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = "Telepon toko",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------- ULASAN

@Composable
private fun KartuUlasan(ulasan: UlasanRequest?, onBeriUlasan: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = if (ulasan == null) "Bagaimana pesanan Anda?" else "Ulasan Anda",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))

            if (ulasan == null) {
                Button(
                    onClick = onBeriUlasan,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Beri Ulasan", fontWeight = FontWeight.SemiBold)
                }
            } else {
                BintangRating(rating = ulasan.rating, ukuran = 20.dp)
                if (!ulasan.komentar.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = ulasan.komentar,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// --------------------------------------------------------------------- ITEM

@Composable
private fun BarisItem(item: DetailItem) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmoothAsyncImage(
                imageSource = item.gambar,
                contentDescription = item.namaProduk,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(56.dp)
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.namaProduk,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${item.qty} × ${Formatters.rupiah(item.harga)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.width(8.dp))

            Text(
                text = Formatters.rupiah(item.subtotal),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// -------------------------------------------------------------- RINCIAN BIAYA

@Composable
private fun KartuRincianBiaya(data: DetailTransaksiResponse) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Rincian Biaya",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))

            BarisBiaya("Total Produk", data.rincianBiaya.totalProduk)
            if (data.rincianBiaya.potonganVoucher > 0) {
                BarisBiaya(
                    label = listOfNotNull("Voucher", data.rincianBiaya.kodeVoucher).joinToString(" "),
                    nilai = -data.rincianBiaya.potonganVoucher
                )
            }
            BarisBiaya("PPN", data.rincianBiaya.biayaPpn)
            BarisBiaya("Biaya Layanan", data.rincianBiaya.biayaLayanan)

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(Modifier.height(12.dp))

            // Total dianimasikan: kalau angkanya berubah setelah refresh
            // (mis. pembayaran parsial diverifikasi), perubahan itu terlihat
            // bergerak alih-alih diam-diam berganti.
            val total by animateIntAsState(
                targetValue = data.rincianBiaya.totalBayar,
                animationSpec = Motion.enterSpec(),
                label = "totalBayar"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Bayar",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = Formatters.rupiah(total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Metode: ${DetailTransaksiViewModel.labelMetode(data)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BarisBiaya(label: String, nilai: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = Formatters.rupiah(nilai),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

// ----------------------------------------------------------------- SKELETON

/**
 * Skeleton yang meniru BENTUK layar sesungguhnya.
 *
 * Kalau skeleton tidak sebangun dengan hasil akhirnya, layout tetap melompat saat
 * data tiba — dan lompatan itu persis yang ingin dihindari. Satu brush dibagi ke
 * semua kotak supaya kilaunya melintas sebagai satu gelombang.
 */
@Composable
private fun DetailSkeleton() {
    val brush = shimmerBrush()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ShimmerBox(brush, Modifier.fillMaxWidth().height(190.dp), RoundedCornerShape(20.dp))
        ShimmerBox(brush, Modifier.fillMaxWidth().height(76.dp), RoundedCornerShape(18.dp))
        ShimmerBox(brush, Modifier.fillMaxWidth(0.4f).height(18.dp))
        repeat(3) {
            ShimmerBox(brush, Modifier.fillMaxWidth().height(80.dp), RoundedCornerShape(16.dp))
        }
        ShimmerBox(brush, Modifier.fillMaxWidth().height(160.dp), RoundedCornerShape(18.dp))
    }
}

// ------------------------------------------------------------------ DIALOG

/**
 * Panel ganti metode — pengganti dialog_ganti_metode.xml.
 *
 * AlertDialog Material 3 sudah memakai animasi buka-tutup berbasis kurva
 * (fade + scale), sementara AlertDialog AppCompat lama muncul dengan potongan
 * keras. Ini menjawab bagian "bottom sheet/dialog: animasi natural" dari brief.
 */
@Composable
fun DialogGantiMetode(
    saldoPoin: Int?,
    gagalMuat: Boolean,
    totalBayar: Int,
    onPilihPoin: () -> Unit,
    onPilihMidtrans: () -> Unit,
    onTutup: () -> Unit
) {
    val cukup = saldoPoin != null && saldoPoin >= totalBayar

    AlertDialog(
        onDismissRequest = onTutup,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Pilih Metode Pembayaran", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OpsiMetode(
                    ikon = Icons.Rounded.Stars,
                    judul = "Saldo Poin",
                    keterangan = when {
                        gagalMuat -> "Gagal memuat saldo"
                        saldoPoin == null -> "Memuat saldo..."
                        else -> "Saldo poin: ${Formatters.number(saldoPoin)}"
                    },
                    aktif = cukup,
                    onClick = onPilihPoin
                )

                AnimatedVisibility(
                    visible = saldoPoin != null && !cukup,
                    enter = slideUpEnter,
                    exit = slideDownExit
                ) {
                    Text(
                        text = "Poin tidak cukup (butuh ${Formatters.rupiah(totalBayar)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OpsiMetode(
                    ikon = Icons.Rounded.CreditCard,
                    judul = "Midtrans",
                    keterangan = "Transfer bank, e-wallet, QRIS",
                    aktif = true,
                    onClick = onPilihMidtrans
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onTutup) { Text("Batal") }
        }
    )
}

@Composable
private fun OpsiMetode(
    ikon: ImageVector,
    judul: String,
    keterangan: String,
    aktif: Boolean,
    onClick: () -> Unit
) {
    // Opsi nonaktif diredupkan lewat animasi, bukan alpha statis: saat saldo
    // selesai dimuat dan ternyata cukup, opsi "menyala" — perubahannya terbaca.
    val alpha by animateFloatAsState(
        targetValue = if (aktif) 1f else 0.45f,
        animationSpec = Motion.fadeSpec(),
        label = "alphaOpsi"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha }
            .bouncyClickable(enabled = aktif, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = ikon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(judul, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    text = keterangan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun DialogKonfirmasi(
    judul: String,
    isi: String,
    labelYa: String,
    onYa: () -> Unit,
    onTutup: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onTutup,
        shape = RoundedCornerShape(24.dp),
        title = { Text(judul, fontWeight = FontWeight.SemiBold) },
        text = { Text(isi) },
        confirmButton = {
            TextButton(
                onClick = onYa,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(labelYa) }
        },
        dismissButton = {
            TextButton(onClick = onTutup) { Text("Tidak") }
        }
    )
}

@Composable
fun DialogInfo(judul: String, isi: String, onTutup: () -> Unit) {
    AlertDialog(
        onDismissRequest = onTutup,
        shape = RoundedCornerShape(24.dp),
        title = { Text(judul, fontWeight = FontWeight.SemiBold) },
        text = { Text(isi) },
        confirmButton = {
            TextButton(onClick = onTutup) { Text("Mengerti") }
        }
    )
}
