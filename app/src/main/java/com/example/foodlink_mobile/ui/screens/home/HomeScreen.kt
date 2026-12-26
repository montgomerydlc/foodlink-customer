package com.example.foodlink_mobile.ui.screens.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.data.Slide
import com.example.foodlink_mobile.ui.components.SmoothAsyncImage
import com.example.foodlink_mobile.ui.components.bouncyClickable
import com.example.foodlink_mobile.ui.components.pressScale
import com.example.foodlink_mobile.ui.components.scaleOnlyClickable
import com.example.foodlink_mobile.ui.dashboard.ProfilData
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.utils.Formatters

/**
 * Aksi menu pintas di Home. Warna diambil dari layout lama agar identitas
 * visual tetap sama.
 */
private data class MenuAksi(
    val label: String,
    @DrawableRes val icon: Int,
    val tint: Color,
    val aksi: (HomeActions) -> Unit
)

/** Semua navigasi keluar dari Home dikumpulkan di satu tempat. */
data class HomeActions(
    val bukaFlashSale: () -> Unit,
    val bukaDonasi: () -> Unit,
    val bukaToko: () -> Unit,
    val bukaVoucher: () -> Unit,
    val bukaPencarian: () -> Unit,
    val bukaProfil: () -> Unit,
    val bukaNotifikasi: () -> Unit,
    val topUp: () -> Unit,
    val kunjungiToko: (mitraId: Int, nama: String?) -> Unit
)

private val menuItems = listOf(
    MenuAksi("Flashsale", R.drawable.icons8_sale_72, Color(0xFF5CAB56)) { it.bukaFlashSale() },
    MenuAksi("Gratis", R.drawable.icons8_saving_72, Color(0xFFFF9800)) { it.bukaDonasi() },
    MenuAksi("Toko", R.drawable.icons8_shop_72, Color(0xFF2196F3)) { it.bukaToko() },
    MenuAksi("Voucher", R.drawable.icons8_voucher_72, Color(0xFFE91E63)) { it.bukaVoucher() }
)

/**
 * Layar Home.
 *
 * PENGGANTI: fragment_home.xml (375 baris) + HomeFragment.kt.
 *
 * KENAPA JAUH LEBIH RINGAN:
 * Layout lama adalah NestedScrollView berisi ConstraintLayout dengan 22 ViewGroup
 * bersarang, dan seluruhnya di-inflate ulang setiap kali user menekan tab Home.
 * Compose tidak meng-"inflate" apapun — komposisi disimpan di memori dan hanya
 * bagian yang datanya berubah yang digambar ulang. Berpindah tab kini nol-biaya.
 *
 * OVERDRAW YANG DIHILANGKAN:
 * Layout lama menumpuk background #F8F8F8 pada ConstraintLayout DI ATAS background
 * #F5F5F5 milik activity_dashboard.xml — dua lapis warna solid penuh layar yang
 * digambar berurutan, dan yang bawah tidak pernah terlihat. Di sini hanya ada satu
 * lapis warna dari MaterialTheme.
 *
 * @param slider null selama masih dimuat
 * @param adaNotifikasiBaru menampilkan titik di lonceng
 */
@Composable
fun HomeScreen(
    profil: ProfilData,
    slider: List<Slide>?,
    adaNotifikasiBaru: Boolean,
    actions: HomeActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        HeaderSection(profil = profil, adaNotifikasiBaru = adaNotifikasiBaru, actions = actions)

        Spacer(Modifier.height(20.dp))

        MenuRow(actions = actions)

        Spacer(Modifier.height(24.dp))

        Text(
            text = "Promo Spesial Hari Ini",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(Modifier.height(12.dp))

        PromoCarousel(slider = slider, onKunjungiToko = actions.kunjungiToko)
    }
}

/**
 * Header: poster + search bar + lonceng + avatar + kartu poin mengambang.
 *
 * Kartu poin sengaja dibuat tumpang tindih dengan poster (offset negatif) —
 * kedalaman ini yang membuat layar terasa berlapis, bukan datar seperti sebelumnya.
 */
@Composable
private fun HeaderSection(profil: ProfilData, adaNotifikasiBaru: Boolean, actions: HomeActions) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Image(
            painter = painterResource(R.drawable.poster_3),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                SearchBar(
                    onClick = actions.bukaPencarian,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                TombolLonceng(adaBaru = adaNotifikasiBaru, onClick = actions.bukaNotifikasi)
                Spacer(Modifier.width(10.dp))
                AvatarButton(foto = profil.foto, onClick = actions.bukaProfil)
            }

            Spacer(Modifier.height(56.dp))

            PoinCard(poin = profil.poin, onTopUp = actions.topUp)
        }
    }
}

/**
 * Search bar.
 *
 * CATATAN PERUBAHAN PERILAKU: di layout lama ini adalah EditText yang bisa diketik
 * tapi tidak pernah dipasangi listener apapun (HomeFragment tidak menyentuh
 * R.id.etSearch sama sekali) — mengetik di dalamnya tidak melakukan apa-apa selain
 * memunculkan keyboard. Di sini ia menjadi tombol yang jelas: satu ketukan langsung
 * membuka daftar toko. Lebih jujur secara visual dan tidak lagi memunculkan
 * keyboard yang tidak berguna.
 */
@Composable
private fun SearchBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .height(45.dp)
            .bouncyClickable(scaleDown = 0.98f, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.icons8_search_50),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Cari makanan favoritmu...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TombolLonceng(adaBaru: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(45.dp)
            .scaleOnlyClickable(scaleDown = 0.92f, onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            BadgedBox(badge = { if (adaBaru) Badge() }) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = if (adaBaru) "Notifikasi, ada yang belum dibaca" else "Notifikasi",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun AvatarButton(foto: String?, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(45.dp)
            .scaleOnlyClickable(scaleDown = 0.92f, onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp
    ) {
        SmoothAsyncImage(
            imageSource = foto,
            contentDescription = "Profil",
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            ikonKosong = Icons.Rounded.Person
        )
    }
}

@Composable
private fun PoinCard(poin: Int, onTopUp: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.icons8_points_72),
                contentDescription = null,
                tint = Color(0xFFFFC107),
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    // Formatters memakai instance yang dipakai ulang — tidak ada
                    // NumberFormat baru dibuat setiap kali poin berubah.
                    text = Formatters.number(poin),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Foodlink Points",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onTopUp,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 20.dp,
                    vertical = 6.dp
                )
            ) {
                Text("Top Up", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun MenuRow(actions: HomeActions) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        menuItems.forEach { item ->
            MenuButton(item = item, onClick = { item.aksi(actions) })
        }
    }
}

/**
 * Tombol menu pintas.
 *
 * MASALAH LAMA: ini adalah LinearLayout dengan setOnClickListener dan TANPA
 * background selectable — jadi menekannya benar-benar tidak menghasilkan reaksi
 * visual apapun. Sekarang: scale spring + ripple, plus elevasi yang ikut turun
 * saat ditekan sehingga kartu terasa "tertekan ke dalam".
 */
@Composable
private fun MenuButton(item: MenuAksi, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    // Elevasi ikut turun saat ditekan -> kartu terasa "masuk ke dalam permukaan".
    val elevation by animateDpAsState(
        targetValue = if (pressed) 0.dp else 2.dp,
        animationSpec = Motion.springPress(),
        label = "menuElevation"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            modifier = Modifier
                .size(56.dp)
                .pressScale(interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick
                ),
            shape = RoundedCornerShape(18.dp),
            // Tidak tembus pandang, karena bayangan di bawahnya akan ikut terlihat.
            color = item.tint.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surface),
            shadowElevation = elevation
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(item.icon),
                    contentDescription = item.label,
                    tint = item.tint,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
