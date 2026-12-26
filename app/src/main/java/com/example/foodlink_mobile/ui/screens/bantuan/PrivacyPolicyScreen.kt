package com.example.foodlink_mobile.ui.screens.bantuan

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.SoftDivider
import com.example.foodlink_mobile.ui.components.isScrolled
import com.example.foodlink_mobile.ui.screens.auth.TombolUtama

/**
 * LAYAR PRIVASI & KEAMANAN — pengganti activity_privacy_policy.xml.
 *
 * MASALAH VERSI LAMA:
 * 1. Isi kebijakan ditulis sebagai TextView bertumpuk di dalam ScrollView —
 *    dua pasal berarti dua blok XML yang disalin-tempel. Menambah pasal ketiga
 *    berarti menyalin blok lagi. Di sini isinya data, dan tampilannya satu
 *    komponen yang dipakai ulang.
 * 2. ScrollView meng-inflate SELURUH isi sekaligus, termasuk yang di luar layar.
 *    LazyColumn hanya menyusun yang terlihat.
 * 3. btnBack adalah MaterialCardView tanpa ripple. Sekarang FoodLinkTopBar.
 * 4. Tombol penutup melayang di dasar ScrollView, jadi di layar
 *    pendek ia ikut tergulir dan bisa terlewat. Sekarang menempel di dasar
 *    layar sebagai bottomBar — selalu terjangkau.
 */
private data class Pasal(val nomor: String, val judul: String, val isi: String)

private val daftarPasal = listOf(
    Pasal(
        "01",
        "Informasi Pribadi",
        "Kami menyimpan nama, email, nomor telepon, dan jenis kelamin yang Anda isi, " +
            "serta riwayat pesanan dan poin Anda. Data ini dipakai untuk menjalankan akun " +
            "dan pesanan Anda."
    ),
    Pasal(
        "02",
        "Keamanan",
        "Data dikirim lewat koneksi terenkripsi (HTTPS). Password disimpan dalam bentuk " +
            "teracak, sehingga tidak bisa dibaca siapa pun, termasuk tim kami."
    ),
    Pasal(
        "03",
        "Penggunaan Data Pesanan",
        "Riwayat pesanan dipakai untuk menghitung poin dan menampilkan ulang transaksi. " +
            "Toko tempat Anda memesan melihat nama Anda dan isi pesanannya. Ulasan yang Anda " +
            "kirim bisa dilihat pengguna lain. Laporan Anda tentang toko atau produk hanya " +
            "dibaca admin, dan nama Anda tidak diberitahukan ke tokonya. Data ini tidak dijual " +
            "ke pihak ketiga."
    ),
    Pasal(
        "04",
        "Lokasi",
        "Bila Anda mengizinkan, lokasi ponsel dipakai untuk mengurutkan toko dari yang terdekat. " +
            "Jaraknya dihitung di ponsel Anda sendiri. Lokasi Anda tidak dikirim ke server kami " +
            "dan tidak disimpan. Izinnya bisa dicabut kapan saja di pengaturan ponsel."
    ),
    Pasal(
        "05",
        "Layanan Pihak Ketiga",
        "Pembayaran diproses oleh Midtrans. Notifikasi dapat dikirim lewat Firebase milik Google, " +
            "dan petunjuk arah ke toko dibuka di Google Maps. Pesan yang Anda kirim ke FoodLink " +
            "AI diteruskan ke penyedia layanan AI untuk dijawab, jadi jangan menuliskan password " +
            "atau data rahasia di sana."
    ),
    Pasal(
        "06",
        "Kendali Anda",
        "Anda bisa memperbarui profil dari Pengaturan Akun dan menghapus akun dari Keamanan " +
            "Akun. Setelah dihapus, data pribadi Anda hilang permanen, sedangkan catatan " +
            "pesanan tetap disimpan tanpa nama untuk pembukuan."
    )
)

@Composable
fun PrivacyPolicyScreen(
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val digulir = listState.isScrolled()

    Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                FoodLinkTopBar(
                    title = "Privasi & Keamanan",
                    onBackClick = onKembali,
                    scrolled = digulir
                )
                SoftDivider(visible = digulir)
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = if (digulir) 8.dp else 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    TombolUtama(teks = "Saya Mengerti", onClick = onKembali)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = 16.dp
            )
        ) {
            item(key = "kepala") { KepalaKebijakan() }

            items(items = daftarPasal, key = { it.nomor }) { pasal ->
                KartuPasal(pasal)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun KepalaKebijakan() {
    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.size(14.dp))
            Column {
                Text(
                    text = "Keamanan data Anda adalah janji kami.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Pembaruan terakhir: 26 Desember 2026",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun KartuPasal(pasal: Pasal) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = pasal.nomor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.size(10.dp))
                Text(
                    text = pasal.judul,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = pasal.isi,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
