package com.example.foodlink_mobile.ui.screens.bantuan

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
 * LAYAR KEAMANAN AKUN — pengganti activity_security.xml.
 *
 * MASALAH TERBESAR VERSI LAMA:
 * SecurityActivity.kt HANYA memasang listener pada btnBack. Dua kartu di
 * layout — btnChangePassword dan btnDeleteAccount — tidak pernah disentuh kode
 * sama sekali. Keduanya tampil sebagai tombol lengkap dengan ikon dan panah,
 * tapi menekannya tidak melakukan apa pun. Tombol palsu lebih merusak
 * kepercayaan daripada tidak ada tombol: user mengira aplikasinya rusak.
 *
 * SEKARANG:
 * - "Ubah Kata Sandi" membuka Edit Profil, yang memang punya kolom password.
 * - "Hapus Akun Permanen" membuka dialog konfirmasi lalu mengarahkan ke
 *   Customer Service — belum ada endpoint hapus akun di API, jadi ini jalur
 *   yang benar-benar bisa diselesaikan, bukan janji kosong.
 */
@Composable
fun SecurityScreen(
    onKembali: () -> Unit,
    onUbahPassword: () -> Unit,
    onHubungiCs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dialogHapus by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = { FoodLinkTopBar(title = "Keamanan Akun", onBackClick = onKembali) }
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
            PanelTerlindungi()

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Pengaturan Utama",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            KartuAksi(
                ikon = Icons.Rounded.Password,
                judul = "Ubah Kata Sandi",
                keterangan = "Ganti password secara berkala",
                onClick = onUbahPassword
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Tindakan Berbahaya",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            KartuAksi(
                ikon = Icons.Rounded.DeleteForever,
                judul = "Hapus Akun Permanen",
                keterangan = "Seluruh riwayat dan poin akan hilang",
                bahaya = true,
                onClick = { dialogHapus = true }
            )

            Spacer(Modifier.height(32.dp))
        }
    }

    if (dialogHapus) {
        AlertDialog(
            onDismissRequest = { dialogHapus = false },
            title = { Text("Hapus akun permanen?") },
            text = {
                Text(
                    "Poin, riwayat pesanan, dan data profil Anda akan hilang dan tidak " +
                        "bisa dipulihkan. Permintaan penghapusan diproses lewat tim " +
                        "Customer Service agar bisa diverifikasi lebih dulu."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        dialogHapus = false
                        onHubungiCs()
                    }
                ) {
                    Text("Hubungi CS", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogHapus = false }) { Text("Batal") }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}

/**
 * Panel status "Akun Anda Terlindungi".
 *
 * Cincin di sekitar ikon berdenyut sangat pelan (2,4 detik satu tarikan napas).
 * Ini satu-satunya gerakan di layar, jadi perhatian jatuh ke pesan yang paling
 * ingin kita sampaikan. Denyutnya hanya mengubah skala dan alpha lewat
 * graphicsLayer — tidak ada relayout, biayanya nol di fase layout.
 */
@Composable
private fun PanelTerlindungi() {
    val nafas = rememberInfiniteTransition(label = "nafasPerisai")
    val denyut by nafas.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = Motion.Standard),
            repeatMode = RepeatMode.Reverse
        ),
        label = "denyutPerisai"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            val skala = 1f + denyut * 0.18f
                            scaleX = skala
                            scaleY = skala
                            alpha = 0.35f - denyut * 0.25f
                        }
                        .background(MaterialTheme.colorScheme.onPrimary, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.size(16.dp))

            Column {
                Text(
                    text = "Akun Anda Terlindungi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Text(
                    text = "Terakhir diperiksa: Hari ini",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun KartuAksi(
    ikon: ImageVector,
    judul: String,
    keterangan: String,
    onClick: () -> Unit,
    bahaya: Boolean = false
) {
    val warnaIkon = if (bahaya) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    val warnaLatarIkon = if (bahaya) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(warnaLatarIkon, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ikon,
                    contentDescription = null,
                    tint = warnaIkon,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(Modifier.size(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = judul,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (bahaya) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = keterangan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
