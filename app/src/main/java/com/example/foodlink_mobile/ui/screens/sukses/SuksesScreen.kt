package com.example.foodlink_mobile.ui.screens.sukses

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodlink_mobile.ui.components.slideUpEnter
import com.example.foodlink_mobile.ui.theme.GreenPrimary
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.utils.Formatters
import kotlinx.coroutines.delay

/**
 * HALAMAN SUKSES — pengganti activity_success.xml.
 *
 * KENAPA LAYAR INI PANTAS DIANIMASIKAN PALING KUAT:
 * Ini satu-satunya layar di aplikasi yang tugasnya BUKAN menyampaikan data,
 * melainkan menyampaikan perasaan: "berhasil". Versi lama hanya menampilkan
 * teks statis — layar paling penting secara emosional justru yang paling datar.
 *
 * KOREOGRAFI (berurutan, bukan serentak):
 *   0ms    lingkaran hijau membesar dari 0 dengan overshoot
 *   ~120ms centang digoreskan
 *   ~260ms nominal muncul sambil menghitung naik dari 0
 *   ~360ms kartu detail naik
 *   ~460ms tombol naik
 *
 * Urutan ini penting. Kalau semuanya muncul bersamaan, mata tidak tahu harus
 * melihat ke mana dan efeknya justru terasa berantakan. Menahapkan kemunculan
 * membuat perhatian dituntun: sukses -> berapa -> rinciannya -> apa selanjutnya.
 *
 * BIAYA RENDER:
 * Semua animasi berjalan di graphicsLayer (fase draw). Cincin denyut memakai satu
 * infinite transition. Tidak ada relayout sepanjang koreografi, jadi meski ramai
 * secara visual, layar ini termasuk yang paling murah di aplikasi.
 */
@Composable
fun SuksesScreen(
    total: Int,
    kodeTransaksi: String,
    tanggal: String,
    onLihatPesanan: () -> Unit,
    onKembali: () -> Unit,
    onBagikan: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Satu Animatable per elemen, dijalankan dari satu LaunchedEffect. Animatable
    // dipakai (bukan animateFloatAsState) karena nilai awal dan target berbeda
    // sejak komposisi pertama — inilah yang membuat animasi masuk benar-benar jalan.
    val skalaLingkaran = remember { Animatable(0f) }
    val skalaCentang = remember { Animatable(0f) }
    var tampilNominal by remember { mutableStateOf(false) }
    var tampilKartu by remember { mutableStateOf(false) }
    var tampilTombol by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        skalaLingkaran.animateTo(1f, Motion.springSheet()) // sedikit overshoot
    }
    LaunchedEffect(Unit) {
        delay(120)
        skalaCentang.animateTo(1f, Motion.springSheet())
    }
    LaunchedEffect(Unit) {
        delay(260); tampilNominal = true
        delay(100); tampilKartu = true
        delay(100); tampilTombol = true
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(56.dp))

            LencanaSukses(
                skalaLingkaran = skalaLingkaran.value,
                skalaCentang = skalaCentang.value
            )

            Spacer(Modifier.height(28.dp))

            AnimatedVisibility(visible = tampilNominal, enter = slideUpEnter) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (total > 0) "Pembayaran Berhasil" else "Pesanan Berhasil",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Terima kasih sudah ikut menyelamatkan makanan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    NominalMenghitung(total = total, mulai = tampilNominal)
                }
            }

            Spacer(Modifier.height(28.dp))

            AnimatedVisibility(visible = tampilKartu, enter = slideUpEnter) {
                KartuDetail(kodeTransaksi = kodeTransaksi, tanggal = tanggal)
            }

            Spacer(Modifier.height(28.dp))

            AnimatedVisibility(visible = tampilTombol, enter = slideUpEnter) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = onLihatPesanan,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Lihat Kode Pengambilan", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onKembali,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Kembali ke Beranda")
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onBagikan,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Bagikan Bukti")
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

/**
 * Lingkaran + centang, dengan dua cincin yang berdenyut keluar.
 *
 * Cincin memakai alpha yang mengecil seiring skala membesar, jadi ia terbaca
 * sebagai gelombang yang menyebar lalu memudar — bukan lingkaran yang membesar
 * begitu saja.
 */
@Composable
private fun LencanaSukses(skalaLingkaran: Float, skalaCentang: Float) {
    val gelombang = rememberInfiniteTransition(label = "gelombang")
    val progres by gelombang.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = Motion.Standard),
            repeatMode = RepeatMode.Restart
        ),
        label = "progresGelombang"
    )

    Box(contentAlignment = Alignment.Center) {
        // Dua cincin dengan fase berselisih setengah putaran.
        listOf(progres, (progres + 0.5f) % 1f).forEach { fase ->
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .graphicsLayer {
                        val s = 1f + fase * 0.9f
                        scaleX = s
                        scaleY = s
                        alpha = (1f - fase) * 0.28f * skalaLingkaran
                    }
                    .clip(CircleShape)
                    .background(GreenPrimary)
            )
        }

        Box(
            modifier = Modifier
                .size(104.dp)
                .graphicsLayer {
                    scaleX = skalaLingkaran
                    scaleY = skalaLingkaran
                }
                .clip(CircleShape)
                .background(GreenPrimary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        scaleX = skalaCentang
                        scaleY = skalaCentang
                    }
            )
        }
    }
}

/**
 * Nominal yang menghitung naik dari 0.
 *
 * Angka yang bergerak naik dibaca sebagai "sedang dihitung", dan berhentinya
 * memberi rasa selesai. Ini murah: animateIntAsState hanya menginterpolasi satu
 * Int, dan hanya Text ini yang direkomposisi — bukan seluruh layar.
 */
@Composable
private fun NominalMenghitung(total: Int, mulai: Boolean) {
    val nilai by animateIntAsState(
        targetValue = if (mulai) total else 0,
        animationSpec = tween(700, easing = Motion.EmphasizedDecelerate),
        label = "nominalSukses"
    )

    Text(
        text = Formatters.rupiah(nilai),
        fontSize = 34.sp,
        fontWeight = FontWeight.Bold,
        color = GreenPrimary
    )
}

@Composable
private fun KartuDetail(kodeTransaksi: String, tanggal: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            BarisDetail("ID Transaksi", kodeTransaksi)
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(Modifier.height(12.dp))
            BarisDetail("Tanggal", tanggal)
        }
    }
}

@Composable
private fun BarisDetail(label: String, nilai: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = nilai,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
