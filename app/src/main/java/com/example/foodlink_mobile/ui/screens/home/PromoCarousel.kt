package com.example.foodlink_mobile.ui.screens.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.data.Slide
import com.example.foodlink_mobile.ui.components.ShimmerBox
import com.example.foodlink_mobile.ui.components.SmoothAsyncImage
import com.example.foodlink_mobile.ui.components.bouncyClickable
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

/** Perbandingan sisi gambar yang diminta halaman Slider di web. */
private const val RASIO = 16f / 9f
private val BENTUK = RoundedCornerShape(16.dp)
private const val JEDA_GESER = 5_000L

/** Tampil selama slider di web belum diisi, atau belum bisa dimuat. */
private val bannerBawaan = listOf(R.drawable.banner, R.drawable.banner2, R.drawable.banner3)

/**
 * Gambar geser di beranda. Isinya diatur superadmin dan mitra dari web; diketuk untuk melihat
 * gambar penuh dan keterangannya.
 *
 * @param slider null selama masih dimuat
 */
@Composable
fun PromoCarousel(slider: List<Slide>?, onKunjungiToko: (mitraId: Int, nama: String?) -> Unit) {
    var idTerbuka by rememberSaveable { mutableStateOf<Int?>(null) }

    when {
        slider == null -> Geser(1) { ShimmerBox(Modifier.fillMaxSize(), BENTUK) }
        slider.isEmpty() -> Geser(bannerBawaan.size) { GambarBawaan(bannerBawaan[it], it + 1) }
        else -> Geser(slider.size) { halaman ->
            GambarSlide(slider[halaman]) { idTerbuka = slider[halaman].id }
        }
    }

    slider?.find { it.id == idTerbuka }?.let { slide ->
        SlideSheet(slide, onKunjungiToko, onTutup = { idTerbuka = null })
    }
}

/**
 * Pager dengan titik penanda yang mengikuti jari. Bergeser sendiri setiap beberapa detik, dan
 * berhenti selama pengguna memegangnya.
 */
@Composable
private fun Geser(jumlah: Int, halaman: @Composable (Int) -> Unit) {
    val pagerState = rememberPagerState(pageCount = { jumlah })
    val dipegang by pagerState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(dipegang, jumlah) {
        while (!dipegang && jumlah > 1) {
            delay(JEDA_GESER)
            pagerState.animateScrollToPage((pagerState.currentPage + 1) % jumlah)
        }
    }

    Column {
        BoxWithConstraints {
            // Di layar lebar gambarnya tidak melebar sampai memenuhi layar, dan ditaruh di tengah supaya
            // gambar terakhir pun bisa sampai di posisinya.
            val lebar = min(maxWidth - 40.dp, 480.dp)
            HorizontalPager(
                state = pagerState,
                pageSize = PageSize.Fixed(lebar),
                contentPadding = PaddingValues(horizontal = (maxWidth - lebar) / 2),
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) { nomor ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(RASIO)
                        .graphicsLayer {
                            // Halaman samping sedikit mengecil & meredup. Dihitung di fase
                            // draw, jadi tidak menambah beban layout meski berjalan tiap frame.
                            val jarak = pagerState.jarakKe(nomor)
                            scaleX = 1f - jarak * 0.06f
                            scaleY = scaleX
                            alpha = 1f - jarak * 0.25f
                        }
                ) {
                    halaman(nomor)
                }
            }
        }

        if (jumlah > 1) TitikPenanda(pagerState, jumlah)
    }
}

/** 0 = tepat di tengah, 1 = satu halaman penuh ke samping. */
private fun PagerState.jarakKe(halaman: Int): Float =
    ((currentPage - halaman) + currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)

@Composable
private fun TitikPenanda(pagerState: PagerState, jumlah: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(jumlah) { nomor ->
            // Titik aktif memanjang jadi kapsul 20dp mengikuti jari, bukan melompat saat
            // halaman berganti.
            val dekat = 1f - pagerState.jarakKe(nomor)
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(8.dp + 12.dp * dekat)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        lerp(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.primary, dekat)
                    )
            )
        }
    }
}

@Composable
private fun GambarBawaan(@DrawableRes gambar: Int, nomor: Int) {
    Card(shape = BENTUK, modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(gambar),
            contentDescription = "Promo $nomor",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun GambarSlide(slide: Slide, onClick: () -> Unit) {
    Card(
        shape = BENTUK,
        modifier = Modifier
            .fillMaxSize()
            .bouncyClickable(scaleDown = 0.98f, onClick = onClick)
            // Judulnya dibacakan pembaca layar walau gambarnya belum atau gagal dimuat.
            .semantics { contentDescription = slide.judul }
    ) {
        SmoothAsyncImage(
            imageSource = slide.gambar,
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlideSheet(slide: Slide, onKunjungiToko: (Int, String?) -> Unit, onTutup: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onTutup,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
            SmoothAsyncImage(
                imageSource = slide.gambar,
                contentDescription = slide.judul,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(RASIO),
                shape = BENTUK
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = slide.judul,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Dari ${slide.namaToko ?: "FoodLink"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!slide.deskripsi.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = slide.deskripsi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (slide.mitraId != null) {
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        onTutup()
                        onKunjungiToko(slide.mitraId, slide.namaToko)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "Kunjungi ${slide.namaToko ?: "toko"}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
