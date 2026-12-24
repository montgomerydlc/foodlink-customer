package com.example.foodlink_mobile.ui.screens.bantuan

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.bouncyClickable
import com.example.foodlink_mobile.ui.theme.Motion

/**
 * LAYAR PUSAT BANTUAN — pengganti activity_customer_service.xml.
 *
 * MASALAH VERSI LAMA:
 * 1. Empat tombol aksi adalah MaterialCardView. CardView bukan tombol: tidak ada
 *    ripple, tidak ada state pressed, tidak punya peran aksesibilitas. Ditekan
 *    tanpa reaksi visual sama sekali.
 * 2. Tiga baris FAQ ada di layout, tapi HANYA faq1 yang dipasangi listener
 *    (CustomerServiceActivity.kt:67). faq2 dan faq3 terlihat sama persis dengan
 *    faq1 — user menekannya dan tidak terjadi apa-apa. Sekarang ketiganya
 *    accordion yang benar-benar membuka jawabannya.
 * 3. Jawaban faq1 muncul sebagai Toast. Teks penjelasan di Toast hilang setelah
 *    2 detik dan tidak bisa dibaca ulang. Sekarang jawabannya menetap di layar.
 */
data class BantuanActions(
    val kembali: () -> Unit,
    val bukaWhatsApp: () -> Unit,
    val bukaEmail: () -> Unit,
    val bukaAsisten: () -> Unit
)

private data class Faq(val tanya: String, val jawab: String)

private val daftarFaq = listOf(
    Faq(
        "Bagaimana cara membatalkan pesanan?",
        "Pesanan bisa dibatalkan selama statusnya masih Menunggu Pembayaran. " +
            "Buka Riwayat, pilih pesanannya, lalu tekan Batalkan Transaksi. " +
            "Pesanan yang sudah dibayar hanya bisa dibatalkan oleh toko, dan dananya " +
            "dikembalikan sebagai Foodlink Points."
    ),
    Faq(
        "Kenapa pesanan saya terlambat?",
        "Produk FoodLink adalah makanan surplus yang disiapkan mendekati jam tutup, " +
            "jadi waktu siap bergantung pada mitra. Cek jam ambil di detail pesanan; " +
            "kalau sudah melewati jam tersebut, hubungi kami lewat WhatsApp."
    ),
    Faq(
        "Metode pembayaran apa saja yang tersedia?",
        "Tersedia pembayaran lewat Midtrans (kartu, transfer bank, dan e-wallet) " +
            "serta pembayaran memakai Foodlink Points. Poin bisa dipakai selama " +
            "saldonya mencukupi total pesanan, dan bisa ditambah lewat Top Up di Beranda."
    )
)

@Composable
fun CustomerServiceScreen(
    actions: BantuanActions,
    /** Asisten AI hanya untuk pengguna yang sudah masuk. */
    asistenTersedia: Boolean,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FoodLinkTopBar(title = "Pusat Bantuan", onBackClick = actions.kembali) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Halo, ada yang bisa kami bantu?",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KartuKontak(
                    ikon = Icons.AutoMirrored.Rounded.Chat,
                    label = "WhatsApp",
                    keterangan = "Balasan cepat",
                    onClick = actions.bukaWhatsApp,
                    modifier = Modifier.weight(1f)
                )
                KartuKontak(
                    ikon = Icons.Rounded.Email,
                    label = "Email",
                    keterangan = "Untuk keluhan rinci",
                    onClick = actions.bukaEmail,
                    modifier = Modifier.weight(1f)
                )
            }

            if (asistenTersedia) {
                Spacer(Modifier.height(12.dp))
                KartuAsisten(onClick = actions.bukaAsisten)
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Pertanyaan Sering Diajukan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            DaftarFaq()

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun KartuKontak(
    ikon: ImageVector,
    label: String,
    keterangan: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.bouncyClickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ikon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = keterangan,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Kartu asisten AI diberi latar brand supaya jelas ini jalur tercepat. */
@Composable
private fun KartuAsisten(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(haptic = true, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.size(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FoodLink AI Assistant",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Text(
                    text = "Tanya apapun ke asisten virtual kami",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                )
            }
        }
    }
}

/**
 * Accordion FAQ.
 *
 * Hanya satu jawaban terbuka sekaligus — layar tidak pernah jadi dinding teks.
 * Panah berputar 180 derajat lewat graphicsLayer, jadi rotasinya tidak memicu
 * relayout apa pun; yang berubah cuma matriks gambar.
 */
@Composable
private fun DaftarFaq() {
    var terbuka by remember { mutableIntStateOf(-1) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            daftarFaq.forEachIndexed { index, faq ->
                BarisFaq(
                    faq = faq,
                    terbuka = terbuka == index,
                    onClick = { terbuka = if (terbuka == index) -1 else index }
                )
                if (index != daftarFaq.lastIndex) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }
            }
        }
    }
}

@Composable
private fun BarisFaq(faq: Faq, terbuka: Boolean, onClick: () -> Unit) {
    val rotasi by animateFloatAsState(
        targetValue = if (terbuka) 180f else 0f,
        animationSpec = Motion.springSmooth(),
        label = "rotasiPanahFaq"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(scaleDown = 0.99f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = faq.tanya,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (terbuka) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.size(8.dp))
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (terbuka) "Tutup jawaban" else "Buka jawaban",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = rotasi }
            )
        }

        AnimatedVisibility(
            visible = terbuka,
            enter = fadeIn(Motion.enterSpec()),
            exit = fadeOut(Motion.exitSpec())
        ) {
            Text(
                text = faq.jawab,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, end = 28.dp)
            )
        }
    }
}
