package com.example.foodlink_mobile.ui.screens.profile

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.ui.dashboard.ProfilData
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.utils.Formatters

/** Navigasi keluar dari layar Profil. */
data class ProfileActions(
    val bukaPengaturanAkun: () -> Unit,
    val bukaPoin: () -> Unit,
    val bukaRating: () -> Unit,
    val bukaCustomerService: () -> Unit,
    val bukaPrivacyPolicy: () -> Unit,
    val bukaKeamanan: () -> Unit,
    val logout: () -> Unit
)

private data class MenuBaris(
    val label: String,
    val icon: ImageVector,
    val aksi: (ProfileActions) -> Unit
)

private val menuUtama = listOf(
    MenuBaris("Pengaturan Akun", Icons.Rounded.ManageAccounts) { it.bukaPengaturanAkun() },
    MenuBaris("Keamanan Akun", Icons.Rounded.Lock) { it.bukaKeamanan() },
    MenuBaris("Top Up & Riwayat Poin", Icons.Rounded.AccountBalanceWallet) { it.bukaPoin() },
    MenuBaris("Rating & Ulasan", Icons.Rounded.StarOutline) { it.bukaRating() }
)

private val menuBantuan = listOf(
    MenuBaris("Customer Service", Icons.Rounded.ChatBubbleOutline) { it.bukaCustomerService() },
    MenuBaris("Kebijakan Privasi", Icons.Rounded.Policy) { it.bukaPrivacyPolicy() }
)

/**
 * Layar Profil.
 *
 * PENGGANTI: ProfileFragment.kt + fragment_profile.xml.
 *
 * PERBAIKAN DARI AUDIT:
 * 1. Setiap baris menu di layout lama adalah LinearLayout dengan
 *    setOnClickListener TANPA background selectable — menekannya tidak
 *    menghasilkan reaksi visual apapun. Sekarang setiap baris punya ripple,
 *    scale spring, dan panah yang bergeser ke kanan saat ditekan.
 * 2. ProfileFragment.kt:34 memakai R.id.tvUserPhone untuk menampilkan EMAIL
 *    ("Kita pakai ID tvUserPhone untuk menampilkan Email"). Di sini email
 *    punya tempatnya sendiri, tidak lagi menumpang field yang salah.
 * 3. Poin ditambahkan ke header — sebelumnya hanya terlihat di Home.
 */
@Composable
fun ProfileScreen(
    profil: ProfilData,
    actions: ProfileActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        ProfilHeader(profil = profil)

        Spacer(Modifier.height(16.dp))

        MenuGroup(judul = "Akun", items = menuUtama, actions = actions)

        Spacer(Modifier.height(16.dp))

        MenuGroup(judul = "Bantuan", items = menuBantuan, actions = actions)

        Spacer(Modifier.height(24.dp))

        LogoutRow(onClick = actions.logout)

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun ProfilHeader(profil: ProfilData) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Avatar inisial: tanpa memuat gambar sama sekali, jadi tidak ada
                // jeda maupun pop-in. Huruf pertama nama sudah cukup sebagai identitas.
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profil.nama.trim().take(1).uppercase().ifEmpty { "F" },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Spacer(Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profil.nama,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = profil.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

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
private fun MenuGroup(
    judul: String,
    items: List<MenuBaris>,
    actions: ProfileActions
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = judul,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                items.forEachIndexed { index, item ->
                    MenuRow(item = item, onClick = { item.aksi(actions) })
                    if (index != items.lastIndex) {
                        Box(
                            modifier = Modifier
                                .padding(start = 56.dp)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Satu baris menu.
 *
 * Panah bergeser 4dp ke kanan saat ditekan. Detail sekecil ini yang membedakan
 * "tombol yang berfungsi" dari "tombol yang terasa hidup" — mata menangkapnya
 * sebagai isyarat arah: baris ini akan membawa Anda ke sana.
 */
@Composable
private fun MenuRow(item: MenuBaris, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val arrowOffset by animateFloatAsState(
        targetValue = if (pressed) 4f else 0f,
        animationSpec = Motion.springPress(),
        label = "arrowNudge"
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
            imageVector = item.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = item.label,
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
                .graphicsLayer { translationX = arrowOffset }
        )
    }
}

@Composable
private fun LogoutRow(onClick: () -> Unit) {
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
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Keluar",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
