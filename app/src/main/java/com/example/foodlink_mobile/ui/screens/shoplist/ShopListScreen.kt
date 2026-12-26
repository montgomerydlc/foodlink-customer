package com.example.foodlink_mobile.ui.screens.shoplist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.Mitra
import com.example.foodlink_mobile.ui.components.*
import com.example.foodlink_mobile.ui.theme.WarningAmber
import com.example.foodlink_mobile.utils.Formatters
import com.example.foodlink_mobile.utils.Titik

/**
 * Layar Daftar Toko, diurutkan dari yang terdekat.
 *
 * @param pembeli posisi pembeli, untuk menampilkan jarak tiap toko. null bila belum diketahui
 * @param infoLokasi penjelasan yang tampil selama posisinya belum diketahui
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopListScreen(
    state: UiState<List<Mitra>>,
    kueri: String,
    pembeli: Titik?,
    infoLokasi: InfoLokasi?,
    onKueriChange: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onItemClick: (Mitra) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    val refreshState = rememberPullToRefreshState()
    val isRefreshing = state is UiState.Loading && kueri.isEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = if (gridState.isScrolled()) 8.dp else 0.dp
            ) {
                Column {
                    FoodLinkTopBar(title = "Jelajahi Toko", onBackClick = onBack)
                    SearchField(
                        kueri = kueri,
                        onKueriChange = onKueriChange,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                    )
                    BannerLokasi(infoLokasi, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
                }
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRetry,
            state = refreshState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            StateContent(
                state = state,
                modifier = Modifier.fillMaxSize(),
                loading = { ListSkeleton(jumlah = 8, tinggiBaris = 100) },
                error = { msg -> PesanLayar(Icons.Rounded.CloudOff, msg, onRetry) },
                empty = { PesanLayar(Icons.Rounded.Storefront, "Belum ada toko yang tersedia", onRetry) }
            ) { list ->
                gridState.TetapDiAtas(list)
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 340.dp),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(items = list, key = { it.id }) { mitra ->
                        MitraCard(
                            mitra = mitra,
                            jarak = mitra.jarakDari(pembeli),
                            onClick = { onItemClick(mitra) },
                            modifier = Modifier.animateItem(placementSpec = tween(400))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    kueri: String,
    onKueriChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current

    OutlinedTextField(
        value = kueri,
        onValueChange = onKueriChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text("Cari mitra kuliner...") },
        leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        trailingIcon = {
            AnimatedVisibility(visible = kueri.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                IconButton(onClick = { onKueriChange("") }) {
                    Icon(Icons.Rounded.Cancel, contentDescription = "Bersihkan")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
private fun MitraCard(
    mitra: Mitra,
    jarak: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(scaleDown = 0.97f, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SmoothAsyncImage(
                imageSource = mitra.foto,
                contentDescription = mitra.nama,
                modifier = Modifier.size(84.dp),
                shape = RoundedCornerShape(16.dp),
                ikonKosong = Icons.Rounded.Storefront
            )

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = mitra.nama,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2, // Label jarak di sebelahnya memakan tempat.
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (jarak != null) {
                        Spacer(Modifier.width(8.dp))
                        LabelJarak(jarak)
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Star, null, tint = WarningAmber, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        // "Baru" selama belum ada pembeli yang mengulas.
                        text = (mitra.rating?.let { "${Formatters.rating(it)} (${Formatters.number(mitra.jumlahUlasan)})" }
                            ?: "Baru") + " · " + Formatters.terjual(mitra.terjual),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(4.dp))

                BarisIkon(Icons.Rounded.LocationOn, mitra.alamat ?: "Alamat belum diisi")
                Formatters.jamBuka(mitra.jamBuka, mitra.jamTutup)?.let { BarisIkon(Icons.Rounded.Schedule, it) }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LabelJarak(meter: Float) {
    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            text = Formatters.jarak(meter),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun BarisIkon(ikon: ImageVector, teks: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(ikon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = teks,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
