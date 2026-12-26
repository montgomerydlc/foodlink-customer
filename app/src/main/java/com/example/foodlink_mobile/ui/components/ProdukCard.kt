package com.example.foodlink_mobile.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.theme.ExpiryOrange
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.utils.Formatters

/**
 * Kartu produk — satu komponen untuk Flash Sale, Donasi, dan Detail Toko.
 *
 * MENGGANTIKAN: item_produk.xml + item_flashsale.xml + item_donation.xml beserta
 * ProdukAdapter, FlashSaleAdapter, dan DonationProductAdapter. Ketiga adapter itu
 * secara struktur identik — hanya nama layout dan susunan field yang berbeda —
 * jadi tiga salinan kode yang sama harus dipelihara bertiga.
 *
 * MASALAH YANG DIPERBAIKI:
 * 1. Ketiga adapter memanggil notifyDataSetChanged() di updateData(). Ini memberi
 *    tahu RecyclerView "semuanya berubah", sehingga SEMUA baris di-bind ulang dan
 *    SEMUA animasi item dimatikan — RecyclerView tidak tahu apa yang berpindah, jadi
 *    ia tidak menganimasikan apapun. Di Compose, key stabil membuat framework tahu
 *    persis item mana yang datang, pergi, dan pindah.
 * 2. NumberFormat/SimpleDateFormat dibuat ulang di setiap onBindViewHolder. Saat
 *    scroll cepat, ini puluhan alokasi per detik yang memicu GC — penyebab langsung
 *    frame drop. Sekarang lewat Formatters yang meng-cache instance-nya.
 * 3. Glide dengan placeholder ic_launcher_foreground: ikon aplikasi tampil sebagai
 *    placeholder foto makanan, lalu berganti mendadak tanpa crossfade.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProdukCard(
    produk: Produk,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    jarak: Float? = null,
    qty: Int? = null,
    onQtyChange: ((Int) -> Unit)? = null,
    onStokHabis: (() -> Unit)? = null
) {
    val stok = produk.stok
    val habis = stok <= 0

    Card(
        modifier = modifier
            .fillMaxWidth()
            // Kartu habis diredupkan, bukan disembunyikan — user tetap tahu produk
            // itu ada. Perilaku ini sama dengan ProdukAdapter lama (alpha 0.5f).
            .graphicsLayer { alpha = if (habis) 0.55f else 1f }
            .scaleOnlyClickable(scaleDown = 0.97f, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Box {
                SmoothAsyncImage(
                    imageSource = produk.fotoUrl,
                    contentDescription = produk.namaProduk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.35f)
                )

                LabelPenawaran(
                    tipe = produk.tipePenawaran,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )

                if (habis) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xCC000000),
                        modifier = Modifier
                            .align(Alignment.Center)
                    ) {
                        Text(
                            text = "HABIS",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = produk.namaProduk,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!produk.namaToko.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Row {
                        Text(
                            text = produk.namaToko,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (jarak != null) {
                            Text(
                                text = " · ${Formatters.jarak(jarak)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Harga lama turun ke baris berikutnya bila tidak muat, bukan terpotong di tengah angka.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (produk.harga == 0) "Gratis" else Formatters.rupiah(produk.harga),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (produk.hargaNormal > produk.harga) {
                        Text(
                            text = Formatters.rupiah(produk.hargaNormal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.Bottom).padding(bottom = 2.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Formatters.waktuAmbil(produk.waktuAmbilMulai, produk.waktuAmbilSelesai)?.let { waktu ->
                    Row {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = "Waktu pengambilan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = waktu,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = Formatters.expiry(produk.waktuKadaluarsa),
                    style = MaterialTheme.typography.labelSmall,
                    color = ExpiryOrange
                )

                Text(
                    text = "Stok: $stok · ${Formatters.terjual(produk.terjual)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Kontrol qty hanya muncul saat pemanggil memberi onQtyChange
                // (yaitu di ShopDetailActivity). Flash Sale dan Donasi memakai
                // kartu yang sama tanpa kontrol ini.
                if (onQtyChange != null) {
                    Spacer(Modifier.height(10.dp))
                    QtyControl(
                        qty = qty ?: 0,
                        stok = stok,
                        enabled = !habis,
                        onQtyChange = onQtyChange,
                        onStokHabis = onStokHabis
                    )
                }
            }
        }
    }
}

/**
 * Label penawaran.
 *
 * Pemetaan dipertahankan persis dari ProdukAdapter.kt:
 * "jual-cepat" -> FLASHSALE, "donasi" -> GRATIS, kosong -> PROMO,
 * lainnya -> huruf besar apa adanya.
 */
@Composable
fun LabelPenawaran(tipe: String?, modifier: Modifier = Modifier) {
    val (teks, warna) = when (tipe?.lowercase()) {
        "jual-cepat" -> "FLASHSALE" to Color(0xFFFF5722)
        "donasi" -> "GRATIS" to Color(0xFF4CAF50)
        null, "" -> "PROMO" to Color(0xFF9C27B0)
        else -> tipe.uppercase() to Color(0xFF9C27B0)
    }

    Surface(shape = RoundedCornerShape(6.dp), color = warna, modifier = modifier) {
        Text(
            text = teks,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Tombol "Tambah" yang berubah menjadi stepper − 1 +.
 *
 * PERILAKU DIPERTAHANKAN PERSIS dari ProdukAdapter.kt:
 * - qty 0 -> tombol "Tambah"; qty > 0 -> stepper
 * - tombol + di atas stok memanggil onStokHabis (dulu Toast "Stok maksimal")
 * - stok 0 -> tombol mati bertuliskan "Habis"
 *
 * YANG BERUBAH — kenapa terasa jauh lebih halus:
 * Kode lama menukar visibility dua view secara instan (View.GONE / View.VISIBLE).
 * Sekarang tombol "Tambah" menyusut secara horizontal sementara stepper mengembang
 * dari sisi kanan, jadi terbaca sebagai SATU kontrol yang berubah bentuk, bukan dua
 * kontrol yang saling menggantikan. Angka qty juga memantul kecil setiap berubah —
 * konfirmasi visual bahwa ketukan terdaftar, tanpa perlu Toast.
 */
@Composable
fun QtyControl(
    qty: Int,
    stok: Int,
    enabled: Boolean,
    onQtyChange: (Int) -> Unit,
    onStokHabis: (() -> Unit)?
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = qty == 0,
            // enterSpec/exitSpec generik, jadi tipe IntSize disimpulkan otomatis.
            // slideSpec() khusus IntOffset dan tidak cocok untuk perubahan UKURAN.
            enter = fadeIn(Motion.enterSpec()) + expandHorizontally(Motion.enterSpec()),
            exit = fadeOut(Motion.exitSpec()) + shrinkHorizontally(Motion.exitSpec())
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .bouncyClickable(enabled = enabled, scaleDown = 0.95f) { onQtyChange(1) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (enabled) "Tambah" else "Habis",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = qty > 0,
            enter = fadeIn(Motion.enterSpec()) + expandHorizontally(Motion.enterSpec()),
            exit = fadeOut(Motion.exitSpec()) + shrinkHorizontally(Motion.exitSpec())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StepperButton(
                    icon = Icons.Rounded.Remove,
                    desc = "Kurangi",
                    onClick = { onQtyChange(qty - 1) }
                )

                // Angka memantul setiap qty berubah. Animatable dipakai (bukan
                // animateFloatAsState) karena kita butuh MEMULAI ULANG animasi
                // pada nilai target yang sama — snapTo lalu animateTo. Dengan
                // animateFloatAsState, target 1f == nilai sekarang, jadi tidak
                // ada yang dianimasikan sama sekali.
                val pop = remember { Animatable(1f) }
                LaunchedEffect(qty) {
                    pop.snapTo(1.25f)
                    pop.animateTo(1f, Motion.springPress())
                }
                Text(
                    text = qty.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    }
                )

                StepperButton(
                    icon = Icons.Rounded.Add,
                    desc = "Tambah",
                    onClick = {
                        if (qty < stok) onQtyChange(qty + 1) else onStokHabis?.invoke()
                    }
                )
            }
        }
    }
}

@Composable
private fun StepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            // haptic = false: tombol ini ditekan berulang-ulang, getaran di tiap
            // ketukan justru mengganggu.
            .bouncyClickable(scaleDown = 0.88f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Skeleton berbentuk ProdukCard, dipakai saat grid produk masih memuat. */
@Composable
fun ProdukCardSkeleton(brush: androidx.compose.ui.graphics.Brush, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            ShimmerBox(
                brush,
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.35f)
            )
            Column(modifier = Modifier.padding(12.dp)) {
                ShimmerBox(brush, Modifier.fillMaxWidth().height(14.dp))
                Spacer(Modifier.height(6.dp))
                ShimmerBox(brush, Modifier.width(90.dp).height(11.dp))
                Spacer(Modifier.height(10.dp))
                ShimmerBox(brush, Modifier.width(70.dp).height(16.dp))
                Spacer(Modifier.height(8.dp))
                ShimmerBox(brush, Modifier.fillMaxWidth().height(30.dp))
            }
        }
    }
}
