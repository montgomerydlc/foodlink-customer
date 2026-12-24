package com.example.foodlink_mobile.ui.screens.payment

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.HitungResponse
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.ShimmerBox
import com.example.foodlink_mobile.ui.components.SmoothAsyncImage
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.bouncyClickable
import com.example.foodlink_mobile.ui.components.isScrolled
import com.example.foodlink_mobile.ui.components.shimmerBrush
import com.example.foodlink_mobile.ui.components.slideDownExit
import com.example.foodlink_mobile.ui.components.slideUpEnter
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.utils.Formatters

/** Satu baris rincian pesanan. */
data class ItemCheckout(val produk: Produk, val qty: Int)

/**
 * Layar Pembayaran.
 *
 * PENGGANTI: activity_payment.xml + CartAdapter + item_cart_simple.xml.
 *
 * MASALAH LAMA YANG DIPERBAIKI:
 *
 * 1. RECYCLING MATI TOTAL. rvCheckoutItems berada di dalam NestedScrollView dengan
 *    android:nestedScrollingEnabled="false" (activity_payment.xml:59). Kombinasi itu
 *    memaksa RecyclerView memakai tinggi wrap_content tak terbatas, jadi ia meng-inflate
 *    SEMUA baris sekaligus saat layar dibuka — daur ulang view tidak pernah terjadi.
 *    Untuk 15 item berarti 15 layout + 15 request Glide dijalankan serentak sebelum
 *    frame pertama tampil, yang membuat pembukaan layar terasa tersendat.
 *    Sekarang seluruh isi layar berada dalam SATU LazyColumn: hanya baris yang terlihat
 *    yang dikomposisi, dan scroll-nya tunggal (tidak ada scroll di dalam scroll).
 *
 * 2. DUA LIST PARALEL. CartAdapter menerima listCart dan listQty terpisah lalu
 *    mengindeks keduanya dengan posisi yang sama (CartAdapter.kt:31-32). Kalau panjang
 *    keduanya pernah berbeda, hasilnya IndexOutOfBoundsException. Sekarang keduanya
 *    dipasangkan lebih awal menjadi ItemCheckout, jadi ketidaksesuaian panjang tidak
 *    mungkin lolos ke tahap penggambaran.
 *
 * 3. NumberFormat dibuat ulang di setiap onBindViewHolder (CartAdapter.kt:67-71) dan
 *    formatRupiah() di PaymentActivity.kt:323 adalah salinan ketiga dari fungsi yang
 *    sama. Semua sekarang memakai Formatters yang meng-cache instance-nya.
 *
 * 4. Placeholder gambar memakai ic_launcher_foreground (CartAdapter.kt:57-61) — ikon
 *    aplikasi tampil sebagai foto makanan. Sekarang shimmer lewat SmoothAsyncImage.
 *
 * 5. layoutDiscount di-toggle View.VISIBLE/GONE (PaymentActivity.kt:136-139) sehingga
 *    baris potongan MELOMPAT masuk dan mendorong total ke bawah secara mendadak.
 *    Sekarang baris itu meluncur turun + fade, dan angka totalnya BERHITUNG dari nilai
 *    lama ke nilai baru — perubahan harga jadi terbaca sebagai akibat dari voucher,
 *    bukan sebagai layar yang tiba-tiba berbeda.
 *
 * 6. LoadingDialog memblokir seluruh layar saat memvalidasi voucher
 *    (PaymentActivity.kt:147). Sekarang indikator berada DI DALAM tombol "Pakai";
 *    user masih bisa menggulir dan membaca rincian pesanan sambil menunggu.
 *
 * 7. Tombol back memakai @drawable/ic_launcher_foreground (activity_payment.xml:21).
 *
 * Metode bawaannya Saldo Poin; Midtrans hanya dipakai kalau pengguna memilihnya. Semua angka
 * biaya datang dari server, layar ini tidak menghitung apa pun sendiri.
 */
@Composable
fun PaymentScreen(
    items: List<ItemCheckout>,
    biaya: UiState<HitungResponse>,
    kodeVoucher: String,
    onKodeVoucherChange: (String) -> Unit,
    sedangMenghitung: Boolean,
    sedangValidasiVoucher: Boolean,
    sedangMemproses: Boolean,
    metodeMidtrans: Boolean,
    onMetodeChange: (Boolean) -> Unit,
    onApplyVoucher: () -> Unit,
    onCariVoucher: () -> Unit,
    onHapusVoucher: () -> Unit,
    onTopUp: () -> Unit,
    onHitungUlang: () -> Unit,
    onBayar: () -> Unit,
    onBack: () -> Unit,
    pesan: String?,
    onPesanDitampilkan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    val hitungan = (biaya as? UiState.Success)?.data
    val total = hitungan?.rincian?.totalBayar
    val gratis = total == 0
    val poinKurang = if (hitungan == null) 0 else hitungan.rincian.totalBayar - hitungan.poinSaya

    LaunchedEffect(pesan) {
        pesan?.let {
            snackbarHostState.showSnackbar(
                message = it,
                duration = if (it.length > 70) SnackbarDuration.Long else SnackbarDuration.Short
            )
            onPesanDitampilkan()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            FoodLinkTopBar(
                title = "Pembayaran",
                onBackClick = onBack,
                scrolled = listState.isScrolled()
            )
        },
        bottomBar = {
            FooterPembayaran(
                totalBayar = total,
                sedangMemproses = sedangMemproses,
                aktif = total != null && !sedangMenghitung && (gratis || metodeMidtrans || poinKurang <= 0),
                labelTombol = when {
                    gratis -> "Pesan Gratis"
                    metodeMidtrans -> "Lanjut ke Pembayaran"
                    else -> "Bayar dengan Poin"
                },
                onBayar = onBayar
            )
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState, modifier = Modifier.navigationBarsPadding())
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "judul-rincian") {
                JudulBagian("Rincian Pesanan", "${items.size} item")
            }

            itemsIndexed(
                items = items,
                key = { index, item -> "${item.produk.produkId}-$index" }
            ) { _, item ->
                BarisItemCheckout(item, modifier = Modifier.animateItem())
            }

            item(key = "biaya") {
                RincianBiaya(biaya = biaya, onCobaLagi = onHitungUlang)
            }

            // Pesanan gratis tidak ditagih, jadi tidak ada metode yang perlu dipilih.
            if (!gratis) {
                item(key = "judul-metode") {
                    Spacer(Modifier.height(6.dp))
                    JudulBagian("Metode Pembayaran")
                }

                item(key = "metode") {
                    PilihanMetode(
                        metodeMidtrans = metodeMidtrans,
                        onMetodeChange = onMetodeChange,
                        saldoPoin = hitungan?.poinSaya,
                        poinKurang = poinKurang,
                        onTopUp = onTopUp
                    )
                }
            }

            item(key = "judul-voucher") {
                Spacer(Modifier.height(6.dp))
                JudulBagian("Voucher Diskon")
            }

            item(key = "voucher") {
                BagianVoucher(
                    kodeVoucher = kodeVoucher,
                    onKodeVoucherChange = onKodeVoucherChange,
                    voucherTerpasang = hitungan?.kodeVoucher,
                    potongan = hitungan?.rincian?.potonganVoucher ?: 0,
                    sedangValidasi = sedangValidasiVoucher,
                    onApply = onApplyVoucher,
                    onCari = onCariVoucher,
                    onHapus = onHapusVoucher
                )
            }
        }
    }
}

@Composable
private fun JudulBagian(teks: String, keterangan: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = teks,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (keterangan != null) {
            Text(
                text = keterangan,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Satu baris pesanan, lengkap dengan waktu pengambilannya. */
@Composable
private fun BarisItemCheckout(item: ItemCheckout, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmoothAsyncImage(
                imageSource = item.produk.fotoUrl,
                contentDescription = item.produk.namaProduk,
                modifier = Modifier.size(54.dp),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.produk.namaProduk,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${Formatters.rupiah(item.produk.harga)} × ${item.qty}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Formatters.waktuAmbil(item.produk.waktuAmbilMulai, item.produk.waktuAmbilSelesai)?.let { waktu ->
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Ambil $waktu",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Text(
                text = Formatters.rupiah(item.produk.harga * item.qty),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** Semua yang membentuk total, supaya tidak ada biaya yang baru terlihat setelah membayar. */
@Composable
private fun RincianBiaya(biaya: UiState<HitungResponse>, onCobaLagi: () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (biaya) {
            is UiState.Success -> {
                val rincian = biaya.data.rincian
                BarisBiaya("Subtotal", rincian.totalProduk)
                AnimatedVisibility(
                    visible = rincian.potonganVoucher > 0,
                    enter = slideUpEnter,
                    exit = slideDownExit
                ) {
                    BarisBiaya("Potongan Voucher", -rincian.potonganVoucher, MaterialTheme.colorScheme.error)
                }
                BarisBiaya("PPN", rincian.biayaPpn)
                BarisBiaya("Biaya Layanan", rincian.biayaLayanan)
            }

            is UiState.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = biaya.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                TautanTeks("Coba lagi", onCobaLagi)
            }

            else -> {
                val brush = shimmerBrush()
                repeat(3) { ShimmerBox(brush, Modifier.fillMaxWidth().height(18.dp)) }
            }
        }
    }
}

@Composable
private fun BarisBiaya(
    label: String,
    nilai: Int,
    warna: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    // Angkanya bergerak ke nilai baru, sehingga terbaca sebagai akibat dari voucher yang dipasang.
    val nilaiAnimasi by animateIntAsState(
        targetValue = nilai,
        animationSpec = Motion.springSmooth(),
        label = label
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = warna,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = Formatters.rupiah(nilaiAnimasi),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (nilai < 0) warna else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TautanTeks(teks: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = teks,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .bouncyClickable(scaleDown = 0.96f, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

/**
 * Pemilih metode pembayaran.
 *
 * RadioGroup lama tidak punya reaksi sentuh selain titik radio yang berubah instan.
 * Di sini kartu terpilih ikut berubah warna & border dengan animasi, dan ditekan
 * memberi umpan balik skala — pilihan terasa "dikunci", bukan sekadar tercatat.
 * Semantik dipertahankan: default Poin, Midtrans hanya jika dipilih.
 */
@Composable
private fun PilihanMetode(
    metodeMidtrans: Boolean,
    onMetodeChange: (Boolean) -> Unit,
    saldoPoin: Int?,
    poinKurang: Int,
    onTopUp: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KartuMetode(
            terpilih = !metodeMidtrans,
            ikon = Icons.Rounded.AccountBalanceWallet,
            judul = "Saldo Poin",
            keterangan = if (saldoPoin == null) "Dipotong otomatis dari poin Anda"
            else "Saldo Anda: ${Formatters.number(saldoPoin)} poin",
            onClick = { onMetodeChange(false) }
        )
        AnimatedVisibility(
            visible = !metodeMidtrans && poinKurang > 0,
            enter = slideUpEnter,
            exit = slideDownExit
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Poin Anda kurang ${Formatters.number(poinKurang.coerceAtLeast(0))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                )
                TautanTeks("Top Up", onTopUp)
            }
        }
        KartuMetode(
            terpilih = metodeMidtrans,
            ikon = Icons.Rounded.CreditCard,
            judul = "Metode Lain",
            keterangan = "Transfer, E-Wallet, QRIS",
            onClick = { onMetodeChange(true) }
        )
    }
}

@Composable
private fun KartuMetode(
    terpilih: Boolean,
    ikon: androidx.compose.ui.graphics.vector.ImageVector,
    judul: String,
    keterangan: String,
    onClick: () -> Unit
) {
    val warnaBorder by animateColorAsState(
        targetValue = if (terpilih) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = Motion.fadeSpec(),
        label = "borderMetode"
    )
    val warnaLatar by animateColorAsState(
        targetValue = if (terpilih) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = Motion.fadeSpec(),
        label = "latarMetode"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(warnaLatar)
            .border(
                width = if (terpilih) 1.5.dp else 1.dp,
                color = warnaBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .bouncyClickable(scaleDown = 0.98f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = ikon,
            contentDescription = null,
            tint = if (terpilih) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(22.dp)
        )

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = judul,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = keterangan,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Tanda centang muncul dengan skala, bukan langsung ada — mata mengikuti
        // gerakannya ke pilihan yang baru.
        AnimatedVisibility(
            visible = terpilih,
            enter = fadeIn(Motion.enterSpec()) +
                androidx.compose.animation.scaleIn(Motion.springPress(), initialScale = 0.6f),
            exit = fadeOut(Motion.exitSpec())
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun BagianVoucher(
    kodeVoucher: String,
    onKodeVoucherChange: (String) -> Unit,
    voucherTerpasang: String?,
    potongan: Int,
    sedangValidasi: Boolean,
    onApply: () -> Unit,
    onCari: () -> Unit,
    onHapus: () -> Unit
) {
    Column {
        // Kalau voucher sudah terpasang, field input diganti chip hijau — user
        // langsung melihat voucher mana yang aktif dan bisa mencabutnya. Kode lama
        // hanya mengisi ulang EditText, jadi tidak ada cara membatalkan voucher
        // selain menutup layar pembayaran.
        AnimatedVisibility(
            visible = voucherTerpasang != null,
            enter = slideUpEnter,
            exit = slideDownExit
        ) {
            voucherTerpasang?.let { kode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ConfirmationNumber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = kode,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Hemat ${Formatters.rupiah(potongan)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .bouncyClickable(scaleDown = 0.9f, onClick = onHapus),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Lepas voucher",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = voucherTerpasang == null,
            enter = fadeIn(Motion.enterSpec()),
            exit = fadeOut(Motion.exitSpec()) + shrinkVertically(Motion.exitSpec())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = kodeVoucher,
                    onValueChange = onKodeVoucherChange,
                    modifier = Modifier.weight(1f),
                    label = { Text("Kode Voucher") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                Spacer(Modifier.width(8.dp))

                TombolPakaiVoucher(
                    aktif = kodeVoucher.isNotBlank() && !sedangValidasi,
                    sedangValidasi = sedangValidasi,
                    onClick = onApply
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        TautanTeks("Lihat Voucher Tersedia", onCari, Modifier.align(Alignment.End))
    }
}

/**
 * Tombol "Pakai" dengan indikator DI DALAM tombol.
 *
 * Ini pengganti LoadingDialog yang memblokir seluruh layar. Prinsipnya: umpan balik
 * ditempatkan pada elemen yang ditekan, bukan pada seluruh layar — user tetap bisa
 * menggulir dan tahu pasti bagian mana yang sedang bekerja.
 */
@Composable
private fun TombolPakaiVoucher(aktif: Boolean, sedangValidasi: Boolean, onClick: () -> Unit) {
    val warna by animateColorAsState(
        targetValue = if (aktif) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = Motion.fadeSpec(),
        label = "warnaPakai"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = warna,
        modifier = Modifier
            .height(52.dp)
            .width(84.dp)
            .bouncyClickable(enabled = aktif, scaleDown = 0.95f, haptic = true, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (sedangValidasi) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(
                    text = "Pakai",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (aktif) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

/**
 * Footer total + tombol bayar.
 *
 * ANGKA TOTAL BERHITUNG (animateIntAsState). Ini bukan hiasan: saat voucher dipasang,
 * angka yang meluncur dari harga lama ke harga baru menunjukkan HUBUNGAN SEBAB-AKIBAT.
 * Angka yang berganti seketika memaksa user membandingkan dengan ingatan; angka yang
 * bergerak menunjukkan perubahannya sendiri.
 */
@Composable
private fun FooterPembayaran(
    totalBayar: Int?,
    sedangMemproses: Boolean,
    aktif: Boolean,
    labelTombol: String,
    onBayar: () -> Unit
) {
    val totalAnimasi by animateIntAsState(
        targetValue = totalBayar ?: 0,
        animationSpec = Motion.springSmooth(),
        label = "totalBayar"
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Total Pembayaran",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (totalBayar == null) "-" else Formatters.rupiah(totalAnimasi),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(12.dp))

            TombolBayar(
                sedangMemproses = sedangMemproses,
                aktif = aktif,
                label = labelTombol,
                onClick = onBayar
            )
        }
    }
}

/**
 * Tombol bayar.
 *
 * Kode lama mengganti label menjadi "Memproses..." lalu MENUMPUKNYA dengan
 * LoadingDialog di atas seluruh layar (PaymentActivity.kt:228-230) — dua indikator
 * untuk satu proses, dan yang kedua membekukan UI. Di sini hanya tombolnya yang
 * berubah: spinner masuk di dalam tombol dan tombol dinonaktifkan, jadi tidak ada
 * kemungkinan double-submit tapi layar tetap hidup.
 */
@Composable
private fun TombolBayar(
    sedangMemproses: Boolean,
    aktif: Boolean,
    label: String,
    onClick: () -> Unit
) {
    val warna by animateColorAsState(
        targetValue = if (sedangMemproses || !aktif) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = Motion.fadeSpec(),
        label = "warnaBayar"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = warna,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .bouncyClickable(
                enabled = aktif && !sedangMemproses,
                scaleDown = 0.97f,
                haptic = true,
                onClick = onClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedVisibility(
                    visible = sedangMemproses,
                    enter = fadeIn(Motion.enterSpec()),
                    exit = fadeOut(Motion.exitSpec())
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                }
                Text(
                    text = if (sedangMemproses) "Memproses..." else label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}
