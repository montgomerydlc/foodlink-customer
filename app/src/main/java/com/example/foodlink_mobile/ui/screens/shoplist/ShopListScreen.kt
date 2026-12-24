package com.example.foodlink_mobile.ui.screens.shoplist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.Mitra
import com.example.foodlink_mobile.ui.components.*
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.utils.Formatters

/**
 * Layar Daftar Toko — High-End, Responsive, & Smooth.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopListScreen(
    state: UiState<List<Mitra>>,
    kueri: String,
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
        containerColor = Color(0xFFF8F9FA),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = if (gridState.isScrolled()) 8.dp else 0.dp
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    FoodLinkTopBar(
                        title = "Jelajahi Toko",
                        onBackClick = onBack,
                        scrolled = gridState.isScrolled()
                    )
                    SearchField(
                        kueri = kueri,
                        onKueriChange = onKueriChange,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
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
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 340.dp),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(items = list, key = { _, m -> m.id }) { index, mitra ->
                        MitraCard(
                            mitra = mitra,
                            onClick = { onItemClick(mitra) },
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(500, delayMillis = index * 50),
                                placementSpec = tween(400)
                            )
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
            Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF5CAB56))
        },
        trailingIcon = {
            if (kueri.isNotEmpty()) {
                IconButton(onClick = { onKueriChange("") }) {
                    Icon(Icons.Rounded.Cancel, contentDescription = "Bersihkan", tint = Color.Gray)
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFF5CAB56),
            unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White
        )
    )
}

@Composable
private fun MitraCard(
    mitra: Mitra,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(scaleDown = 0.96f, onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(90.dp)) {
                SmoothAsyncImage(
                    imageSource = mitra.foto,
                    contentDescription = mitra.nama,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(18.dp),
                    ikonKosong = Icons.Rounded.Storefront
                )
                
                // Overlay Gradient untuk nama jika di atas gambar (Opsional)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.1f))
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                )
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = mitra.nama,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF2D3436),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFE8F5E9)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Star, null, tint = Color(0xFFFFA000), modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(
                                // "Baru" selama belum ada pembeli yang mengulas.
                                text = mitra.rating?.let { Formatters.rating(it) } ?: "Baru",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, null, tint = Color(0xFF5CAB56), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = mitra.alamat ?: "Alamat belum diisi",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Schedule, null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (mitra.jamBuka != null) "${mitra.jamBuka} - ${mitra.jamTutup}" else "Jam tidak tersedia",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                    
                    Spacer(Modifier.weight(1f))
                    
                    Text(
                        "Lihat Menu",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF5CAB56),
                        fontWeight = FontWeight.Bold
                    )
                    Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFF5CAB56), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
