package com.example.foodlink_mobile.ui.screens.shoplist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.Mitra
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.ListSkeleton
import com.example.foodlink_mobile.ui.components.PesanLayar
import com.example.foodlink_mobile.ui.components.SmoothAsyncImage
import com.example.foodlink_mobile.ui.components.StateContent
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.bouncyClickable
import com.example.foodlink_mobile.ui.components.isScrolled
import com.example.foodlink_mobile.ui.components.scaleOnlyClickable

/**
 * Layar Daftar Toko.
 *
 * PENGGANTI: activity_shop_list.xml + MitraAdapter.
 *
 * MASALAH LAMA YANG DIPERBAIKI:
 * 1. MitraAdapter.setData() memanggil notifyDataSetChanged(). RecyclerView tidak
 *    diberi tahu APA yang berubah, jadi seluruh daftar dibangun ulang tanpa animasi.
 *    LazyColumn dengan key = mitra.id tahu persis item mana yang datang/pergi.
 * 2. ViewHolder memakai findViewById untuk 4 view. Ini pencarian pohon view di
 *    setiap onCreateViewHolder; ViewBinding (dipakai adapter lain) sudah lebih baik,
 *    tapi Compose menghilangkan lapisan ini sepenuhnya.
 * 3. progressBar.visibility di-toggle di 3 tempat secara potong.
 * 4. Kolom pencarian mati total — sekarang berfungsi.
 * 5. Tombol filter hanya menampilkan Toast "belum tersedia". Karena tidak ada
 *    fungsinya, tombol itu saya hapus alih-alih dipertahankan sebagai jebakan.
 *    Ruangnya dipakai kolom pencarian yang kini benar-benar bekerja.
 */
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
    val listState = rememberLazyListState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                FoodLinkTopBar(
                    title = "Daftar Toko",
                    onBackClick = onBack,
                    scrolled = listState.isScrolled()
                )
                SearchField(
                    kueri = kueri,
                    onKueriChange = onKueriChange,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    ) { innerPadding ->
        StateContent(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            loading = { ListSkeleton(jumlah = 6, tinggiBaris = 96) },
            error = { msg -> PesanLayar(Icons.Rounded.Search, msg, onRetry) },
            empty = { PesanLayar(Icons.Rounded.Storefront, "Belum ada toko terdaftar", onRetry) }
        ) { list ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items = list, key = { it.id }) { mitra ->
                    MitraCard(
                        mitra = mitra,
                        onClick = { onItemClick(mitra) },
                        modifier = Modifier.animateItem()
                    )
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

    TextField(
        value = kueri,
        onValueChange = onKueriChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text("Cari toko atau alamat") },
        leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null)
        },
        trailingIcon = {
            // Tombol hapus hanya muncul saat ada teks — kontrol yang tidak berguna
            // sebaiknya tidak menempati ruang.
            if (kueri.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Hapus pencarian",
                    modifier = Modifier.scaleOnlyClickable(scaleDown = 0.85f) {
                        onKueriChange("")
                    }
                )
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            // Garis bawah dihilangkan supaya terbaca sebagai kolom membulat,
            // bukan TextField Material lama.
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        )
    )
}

/**
 * Kartu toko.
 *
 * item_mitra.xml lama menampilkan rating dari `Mitra.rating`, yang di data/Mitra.kt
 * adalah getter hardcoded `= 4.5` — bukan data asli dari server. Nilainya tetap
 * ditampilkan agar tampilan tidak berubah drastis, tapi perlu Anda ketahui bahwa
 * angka itu belum berasal dari API.
 */
@Composable
private fun MitraCard(
    mitra: Mitra,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(scaleDown = 0.98f, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmoothAsyncImage(
                imageSource = mitra.foto,
                contentDescription = mitra.nama,
                modifier = Modifier.size(72.dp),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mitra.nama,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = mitra.alamat,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFA000),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = mitra.rating.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    if (mitra.jamBuka != null && mitra.jamTutup != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${mitra.jamBuka} - ${mitra.jamTutup}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
