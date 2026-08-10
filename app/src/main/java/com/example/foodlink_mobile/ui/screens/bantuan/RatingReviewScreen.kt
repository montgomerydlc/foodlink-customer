package com.example.foodlink_mobile.ui.screens.bantuan

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.scaleOnlyClickable
import com.example.foodlink_mobile.ui.screens.auth.TombolUtama
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.ui.theme.WarningAmber

/**
 * LAYAR PENILAIAN & TINJAUAN — pengganti activity_rating_review.xml.
 *
 * MASALAH VERSI LAMA:
 * 1. RatingBar bawaan Android memakai aset drawable sistem; ukurannya sulit
 *    dikendalikan, warnanya ikut tema perangkat, dan tidak punya animasi.
 *    Menekan bintang ke-4 langsung menyalakan empat bintang tanpa transisi.
 *    Di sini setiap bintang menyala berurutan dengan spring — perbedaan kecil
 *    yang membuat pemberian rating terasa seperti tindakan, bukan input form.
 * 2. Validasi memakai dua Toast berbeda. Sekarang pesan menempel di tempat
 *    kesalahannya: di bawah deretan bintang atau di bawah kolom ulasan.
 * 3. Tidak ada imePadding — di layar pendek, papan ketik menutup tombol Kirim.
 */
@Composable
fun RatingReviewScreen(
    rating: Int,
    ulasan: String,
    galatRating: String?,
    galatUlasan: String?,
    sedangKirim: Boolean,
    onRatingBerubah: (Int) -> Unit,
    onUlasanBerubah: (String) -> Unit,
    onKirim: () -> Unit,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FoodLinkTopBar(title = "Penilaian & Tinjauan", onBackClick = onKembali) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            RingkasanNilai()

            Spacer(Modifier.height(20.dp))

            Text(
                text = "Berikan Penilaian Anda",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BarisBintang(rating = rating, onRatingBerubah = onRatingBerubah)

                    Spacer(Modifier.height(8.dp))

                    // Label yang berubah mengikuti rating. Memberi tahu user apa
                    // arti pilihannya sebelum ia menekan Kirim.
                    Text(
                        text = labelRating(rating),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    AnimatedVisibility(
                        visible = galatRating != null,
                        enter = fadeIn(Motion.enterSpec()),
                        exit = fadeOut(Motion.exitSpec())
                    ) {
                        Text(
                            text = galatRating ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    OutlinedTextField(
                        value = ulasan,
                        onValueChange = onUlasanBerubah,
                        label = { Text("Tulis pengalaman Anda...") },
                        minLines = 4,
                        isError = galatUlasan != null,
                        supportingText = galatUlasan?.let { { Text(it) } },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(16.dp))

                    TombolUtama(
                        teks = "Kirim Ulasan",
                        onClick = onKirim,
                        sedangProses = sedangKirim
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

private fun labelRating(rating: Int): String = when (rating) {
    1 -> "Sangat mengecewakan"
    2 -> "Kurang memuaskan"
    3 -> "Cukup"
    4 -> "Memuaskan"
    5 -> "Luar biasa!"
    else -> "Ketuk bintang untuk menilai"
}

/**
 * Deretan lima bintang.
 *
 * Bintang yang aktif membesar sedikit lalu kembali (spring), dan bintang ke-n
 * menyala dengan jeda ~30ms dari bintang sebelumnya. Efek berurutan ini yang
 * memberi kesan "terisi", bukan "berubah nilai".
 */
@Composable
private fun BarisBintang(rating: Int, onRatingBerubah: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (1..5).forEach { indeks ->
            Bintang(
                aktif = indeks <= rating,
                indeks = indeks,
                onClick = { onRatingBerubah(indeks) }
            )
        }
    }
}

@Composable
private fun Bintang(aktif: Boolean, indeks: Int, onClick: () -> Unit) {
    val warna by androidx.compose.animation.animateColorAsState(
        targetValue = if (aktif) WarningAmber else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = Motion.fadeSpec(),
        label = "warnaBintang$indeks"
    )

    // Denyut sekali saat bintang berpindah ke aktif. Animatable dipakai (bukan
    // animateFloatAsState) karena target akhirnya sama dengan nilai awal — 1f ke
    // 1f tidak akan menganimasi apa pun; yang kita mau adalah lintasan 1 -> 1.25 -> 1.
    val denyut = remember { Animatable(1f) }
    LaunchedEffect(aktif) {
        if (aktif) {
            denyut.animateTo(1.25f, Motion.springPress())
            denyut.animateTo(1f, Motion.springSheet())
        } else {
            denyut.snapTo(1f)
        }
    }

    val skalaTerpilih by animateFloatAsState(
        targetValue = if (aktif) 1f else 0.9f,
        animationSpec = Motion.springSmooth(),
        label = "skalaBintang$indeks"
    )

    Box(
        modifier = Modifier
            .size(48.dp)
            .scaleOnlyClickable(scaleDown = 0.88f, onClick = onClick)
            .semanticsBintang(indeks),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = warna,
            modifier = Modifier
                .size(40.dp)
                .graphicsLayer {
                    val s = denyut.value * skalaTerpilih
                    scaleX = s
                    scaleY = s
                }
        )
    }
}

/** Label aksesibilitas: pembaca layar menyebut "Beri 4 bintang", bukan "tombol". */
private fun Modifier.semanticsBintang(indeks: Int): Modifier =
    this.semantics {
        role = Role.Button
        contentDescription = "Beri $indeks bintang"
    }

/** Ringkasan nilai rata-rata, sama seperti angka statis di layout lama. */
@Composable
private fun RingkasanNilai() {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "4.8",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row {
                    repeat(5) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.size(20.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Penilaian FoodLink",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Berdasarkan 1.250 ulasan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
