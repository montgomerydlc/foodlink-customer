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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.bouncyClickable
import com.example.foodlink_mobile.ui.screens.akun.AkunViewModel
import com.example.foodlink_mobile.ui.screens.auth.KolomIsian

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
 * - "Hapus Akun Permanen" meminta password, lalu akunnya langsung dihapus.
 */
@Composable
fun SecurityScreen(
    onKembali: () -> Unit,
    onUbahPassword: () -> Unit,
    hapusAkun: AkunViewModel.FormHapusAkun?,
    onMintaHapus: () -> Unit,
    onSandiBerubah: (String) -> Unit,
    onKonfirmasiHapus: () -> Unit,
    onBatalHapus: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            Spacer(Modifier.height(16.dp))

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
                keterangan = "Poin dan data profil Anda akan hilang",
                bahaya = true,
                onClick = onMintaHapus
            )

            Spacer(Modifier.height(32.dp))
        }
    }

    if (hapusAkun != null) {
        AlertDialog(
            onDismissRequest = onBatalHapus,
            title = { Text("Hapus akun permanen?") },
            text = {
                Column {
                    Text(
                        "Poin dan data profil Anda akan hilang dan tidak bisa dipulihkan. " +
                            "Masukkan password untuk melanjutkan."
                    )
                    Spacer(Modifier.height(12.dp))
                    KolomIsian(
                        nilai = hapusAkun.sandi,
                        onNilaiBerubah = onSandiBerubah,
                        label = "Password",
                        jenis = KeyboardType.Password,
                        rahasia = true,
                        imeAction = ImeAction.Done,
                        galat = hapusAkun.galat
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onKonfirmasiHapus, enabled = !hapusAkun.sedangProses) {
                    Text(
                        text = if (hapusAkun.sedangProses) "Menghapus..." else "Hapus Akun",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onBatalHapus, enabled = !hapusAkun.sedangProses) { Text("Batal") }
            },
            shape = RoundedCornerShape(20.dp)
        )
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
