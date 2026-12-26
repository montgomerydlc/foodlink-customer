package com.example.foodlink_mobile.ui.screens.shopdetail

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.Mitra
import com.example.foodlink_mobile.ui.components.ShimmerBox
import com.example.foodlink_mobile.ui.components.SmoothAsyncImage
import com.example.foodlink_mobile.ui.theme.WarningAmber
import com.example.foodlink_mobile.utils.Formatters

/** Yang bisa dilakukan pembeli dari kepala halaman toko. */
data class AksiToko(
    val lihatUlasan: () -> Unit,
    val petunjukArah: (Mitra) -> Unit,
    val telepon: (String) -> Unit,
    val laporkan: () -> Unit
)

/** Foto, penilaian, dan kontak sebuah toko, tampil di atas daftar produknya. */
@Composable
fun KepalaToko(toko: Mitra, jarak: Float?, aksi: AksiToko, modifier: Modifier = Modifier) {
    KartuKepala(modifier) {
        Box {
            Column {
                SmoothAsyncImage(
                    imageSource = toko.fotoHeader,
                    contentDescription = "Foto toko ${toko.nama}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7f),
                    ikonKosong = Icons.Rounded.Storefront
                )
                // Setengah foto profil menumpang di atas foto lebarnya.
                Spacer(Modifier.height(UKURAN_LOGO / 2))
            }

            SmoothAsyncImage(
                imageSource = toko.foto,
                contentDescription = "Logo ${toko.nama}",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp)
                    .size(UKURAN_LOGO)
                    .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(3.dp),
                shape = CircleShape,
                ikonKosong = Icons.Rounded.Storefront
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClickLabel = "Lihat ulasan toko", onClick = aksi.lihatUlasan)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Star, null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = toko.rating?.let { "${Formatters.rating(it)} (${Formatters.number(toko.jumlahUlasan)})" }
                        ?: "Belum ada ulasan",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)) {
            Text(
                text = toko.nama,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = listOfNotNull(toko.kategori, Formatters.terjual(toko.terjual)).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!toko.deskripsi.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = toko.deskripsi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (!toko.alamat.isNullOrBlank()) {
            BarisKontak(
                ikon = Icons.Rounded.LocationOn,
                teks = toko.alamat,
                keterangan = listOfNotNull(jarak?.let { Formatters.jarak(it) }, "Buka petunjuk arah").joinToString(" · "),
                onClick = { aksi.petunjukArah(toko) }
            )
        }
        if (!toko.telepon.isNullOrBlank()) {
            BarisKontak(
                ikon = Icons.Rounded.Phone,
                teks = toko.telepon,
                keterangan = "Telepon toko",
                onClick = { aksi.telepon(toko.telepon) }
            )
        }
        Formatters.jamBuka(toko.jamBuka, toko.jamTutup)?.let {
            BarisKontak(ikon = Icons.Rounded.Schedule, teks = "Buka $it", keterangan = null, onClick = null)
        }

        TextButton(onClick = aksi.laporkan, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
            Icon(
                Icons.Rounded.Flag,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("Laporkan toko ini", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Seukuran [KepalaToko], supaya daftar produk di bawahnya tidak melompat jauh saat datanya datang. */
@Composable
fun KepalaTokoSkeleton(modifier: Modifier = Modifier) {
    KartuKepala(modifier) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 7f),
            shape = RoundedCornerShape(0.dp)
        )
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ShimmerBox(Modifier.width(180.dp).height(22.dp))
            ShimmerBox(Modifier.width(120.dp).height(14.dp))
            ShimmerBox(Modifier.fillMaxWidth().height(40.dp))
            ShimmerBox(Modifier.fillMaxWidth().height(40.dp))
        }
    }
}

private val UKURAN_LOGO = 76.dp

@Composable
private fun KartuKepala(modifier: Modifier, isi: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column { isi() }
    }
}

@Composable
private fun BarisKontak(ikon: ImageVector, teks: String, keterangan: String?, onClick: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(ikon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = teks,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (keterangan != null) {
                Text(
                    text = keterangan,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
