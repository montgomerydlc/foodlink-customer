package com.example.foodlink_mobile.ui.screens.akun

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.utils.Formatters
import com.example.foodlink_mobile.utils.ModeTema

/**
 * LAYAR PENGATURAN AKUN — pengganti activity_account_settings.xml.
 *
 * MASALAH VERSI LAMA:
 * 1. fetchLatestUserData() memanggil LoadingDialog.show("Sinkronisasi data...")
 *    padahal seluruh isi layar SUDAH tersedia dari session dan sudah digambar
 *    oleh displayDataFromSession(). Jadi user melihat datanya sepersekian
 *    detik, lalu semuanya tertutup kotak abu-abu tanpa alasan. Sekarang data
 *    lokal tetap terlihat dan sinkronisasi hanya ditandai garis tipis di atas.
 * 2. Baris menu adalah RelativeLayout dengan listener tanpa background
 *    selectable — ditekan tidak memberi reaksi apa pun.
 * 3. Nomor telepon dan jenis kelamin hanya teks datar. Di sini keduanya
 *    berpasangan dengan ikon supaya bisa dipindai sekilas.
 */
@Composable
fun AccountSettingsScreen(
    profil: AkunViewModel.Profil,
    sedangSinkron: Boolean,
    dialogKeluar: Boolean,
    tema: ModeTema,
    onPilihTema: (ModeTema) -> Unit,
    onKembali: () -> Unit,
    onEditProfil: () -> Unit,
    onMintaKeluar: () -> Unit,
    onBatalKeluar: () -> Unit,
    onKonfirmasiKeluar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                FoodLinkTopBar(title = "Pengaturan Akun", onBackClick = onKembali)
                // Indikator sinkronisasi setipis 2dp. Cukup untuk memberi tahu
                // "sedang menyegarkan", tanpa merebut layar seperti dialog lama.
                AnimatedVisibility(
                    visible = sedangSinkron,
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
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            KartuIdentitas(profil = profil)

            Spacer(Modifier.height(20.dp))

            JudulBagian("Informasi Pribadi")
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
            ) {
                Column {
                    BarisInfo(
                        ikon = Icons.Rounded.Phone,
                        label = "Nomor Telepon",
                        nilai = profil.telepon ?: BELUM_DIATUR
                    )
                    Pemisah()
                    BarisInfo(
                        ikon = Icons.Rounded.Wc,
                        label = "Jenis Kelamin",
                        nilai = profil.gender ?: BELUM_DIATUR
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            JudulBagian("Kelola Akun")
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
            ) {
                BarisMenu(
                    ikon = Icons.Rounded.Edit,
                    label = "Edit Profil",
                    onClick = onEditProfil
                )
            }

            Spacer(Modifier.height(20.dp))

            JudulBagian("Tampilan")
            PilihanTema(terpilih = tema, onPilih = onPilihTema)

            Spacer(Modifier.height(28.dp))

            TombolKeluar(onClick = onMintaKeluar)

            Spacer(Modifier.height(32.dp))
        }
    }

    /**
     * Dialog keluar sebagai STATE, bukan AlertDialog.Builder imperatif.
     *
     * Versi lama membangun dialog di dalam listener lalu mewarnai tombolnya
     * dengan getButton(BUTTON_POSITIVE).setTextColor(holo_red_dark) — warna
     * sistem yang tidak ada hubungannya dengan palet aplikasi. Di sini warnanya
     * ikut colorScheme.error, dan dialog otomatis pulih setelah rotasi layar
     * karena statusnya ada di ViewModel.
     */
    if (dialogKeluar) {
        AlertDialog(
            onDismissRequest = onBatalKeluar,
            title = { Text("Keluar dari akun?") },
            text = { Text("Anda harus masuk kembali untuk mengakses pesanan dan poin.") },
            confirmButton = {
                TextButton(onClick = onKonfirmasiKeluar) {
                    Text("Keluar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onBatalKeluar) { Text("Batal") }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}

private const val BELUM_DIATUR = "Belum diatur"

@Composable
private fun KartuIdentitas(profil: AkunViewModel.Profil) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .background(
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profil.nama.trim().take(1).uppercase().ifEmpty { "F" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Spacer(Modifier.size(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profil.nama,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = profil.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Foodlink Points",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = Formatters.number(profil.poin),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun JudulBagian(teks: String) {
    Text(
        text = teks,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun BarisInfo(ikon: ImageVector, label: String, nilai: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = ikon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = nilai,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PilihanTema(terpilih: ModeTema, onPilih: (ModeTema) -> Unit) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.selectableGroup()) {
            ModeTema.entries.forEachIndexed { nomor, mode ->
                if (nomor > 0) Pemisah()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = mode == terpilih,
                            role = Role.RadioButton,
                            onClick = { onPilih(mode) }
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (mode) {
                            ModeTema.IkutiPonsel -> Icons.Rounded.BrightnessAuto
                            ModeTema.Terang -> Icons.Rounded.LightMode
                            ModeTema.Gelap -> Icons.Rounded.DarkMode
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.size(16.dp))
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    RadioButton(selected = mode == terpilih, onClick = null)
                }
            }
        }
    }
}

/** Baris yang bisa ditekan: ripple + panah yang menggeser 4dp saat ditekan. */
@Composable
private fun BarisMenu(
    ikon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val geser by animateFloatAsState(
        targetValue = if (pressed) 4f else 0f,
        animationSpec = Motion.springPress(),
        label = "geserPanah"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = ikon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { translationX = geser }
        )
    }
}

@Composable
private fun Pemisah() {
    Box(
        modifier = Modifier
            .padding(start = 54.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun TombolKeluar(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.size(10.dp))
            Text(
                text = "Keluar Akun",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
