package com.example.foodlink_mobile.ui.screens.shopdetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.PesanLayar
import com.example.foodlink_mobile.ui.components.ProdukGridToko
import com.example.foodlink_mobile.ui.components.QtyControl
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.components.bouncyClickable
import com.example.foodlink_mobile.ui.components.isScrolled
import com.example.foodlink_mobile.ui.components.slideDownExit
import com.example.foodlink_mobile.ui.components.slideUpEnter
import com.example.foodlink_mobile.ui.screens.produk.ProdukDetailViewModel
import com.example.foodlink_mobile.ui.screens.produk.ProdukSheet
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.utils.Formatters
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.Titik

/**
 * Layar Detail Toko: kepala tokonya, produknya, dan keranjang. Produk yang diketuk terbuka di
 * lembar tersendiri dengan ulasannya.
 *
 * PENGGANTI: activity_shop_detail.xml + ProdukAdapter.
 *
 * PERBAIKAN UTAMA — BAR KERANJANG:
 * Kode lama memakai `layoutCartBar.visibility = View.GONE/VISIBLE`. Bar muncul dan
 * hilang dalam satu frame, tepat di bawah jempol user. Perubahan mendadak di area
 * yang sedang disentuh adalah bentuk jank yang paling terasa. Sekarang bar meluncur
 * naik dari bawah layar dan turun saat kosong.
 *
 * Total item dan harga juga tidak lagi melompat: angkanya dihitung-antara
 * (animateIntAsState), jadi "2 Item" berjalan ke "3 Item" alih-alih berganti.
 */
@Composable
fun ShopDetailScreen(
    namaToko: String,
    viewModel: ShopDetailViewModel,
    detail: ProdukDetailViewModel,
    pembeli: Titik?,
    aksi: AksiToko,
    onBack: () -> Unit,
    onLaporProduk: (Produk) -> Unit,
    onCheckout: (List<Pair<Produk, Int>>) -> Unit,
    modifier: Modifier = Modifier
) {
    val toko by viewModel.toko.collectAsStateWithLifecycle()
    val produk by viewModel.produk.collectAsStateWithLifecycle()
    val qtyMap by viewModel.qty.collectAsStateWithLifecycle()
    val pesan by viewModel.pesan.collectAsStateWithLifecycle()

    val gridState = rememberLazyGridState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pesan) {
        pesan?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.pesanDitampilkan()
        }
    }

    // Toko yang diblokir dijawab 404 dengan alasannya, sedangkan daftar produknya hanya kosong.
    val tidakMenerima = (toko as? Resource.Error)?.takeIf { it.code == 404 }?.message

    val totalItem = qtyMap.values.sum()
    val totalHarga = viewModel.totalHarga()
    val adaIsi = totalItem > 0

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            FoodLinkTopBar(
                title = namaToko,
                onBackClick = onBack,
                scrolled = gridState.isScrolled(),
                actions = {
                    IconButton(onClick = aksi.lihatUlasan) {
                        Icon(Icons.Rounded.StarOutline, contentDescription = "Lihat ulasan toko")
                    }
                }
            )
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState, modifier = Modifier.navigationBarsPadding())
        },
        bottomBar = {
            AnimatedVisibility(
                visible = adaIsi,
                enter = slideUpEnter,
                exit = slideDownExit
            ) {
                CartBar(
                    totalItem = totalItem,
                    totalHarga = totalHarga,
                    ringkasan = viewModel.isiKeranjang().joinToString(", ") { it.first.namaProduk },
                    onClick = { onCheckout(viewModel.isiKeranjang()) }
                )
            }
        }
    ) { innerPadding ->
        ProdukGridToko(
            state = produk,
            onRetry = { viewModel.muatUlang() },
            onItemClick = detail::buka,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            gridState = gridState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                // Ruang ekstra di bawah supaya kartu terakhir tidak tertutup bar
                // keranjang. Kode lama tidak melakukan ini — item terakhir selalu
                // tertimbun dan tombolnya tidak bisa ditekan.
                bottom = if (adaIsi) 120.dp else 24.dp
            ),
            qtyOf = { qtyMap[it.produkId] ?: 0 },
            onQtyChange = { p, jumlah -> viewModel.setQty(p, jumlah) },
            onStokHabis = { viewModel.tampilkanPesan("Stok maksimal") },
            pesanKosong = tidakMenerima ?: "Toko ini belum memiliki produk"
        ) {
            when (val isi = toko) {
                null -> KepalaTokoSkeleton()
                is Resource.Success -> KepalaToko(isi.data, isi.data.jarakDari(pembeli), aksi)
                // Bila produknya juga gagal, pesan yang sama sudah tampil di bawahnya.
                is Resource.Error -> if (tidakMenerima == null && produk !is UiState.Error) {
                    PesanLayar(Icons.Rounded.CloudOff, isi.message, onRetry = { viewModel.muatUlang() })
                }
            }
        }
    }

    ProdukSheet(detail, pembeli, onLapor = onLaporProduk) { dibuka ->
        val jumlah = qtyMap[dibuka.produkId] ?: 0
        val catatan = when {
            jumlah == 0 || jumlah < dibuka.stok -> null
            jumlah == dibuka.stok -> "Semua stok yang tersisa sudah masuk keranjang."
            // Stoknya berkurang sejak daftar di belakang lembar ini dimuat.
            dibuka.stok > 0 -> "Stoknya tinggal ${dibuka.stok}. Kurangi jumlahnya."
            else -> "Produk ini baru saja habis. Keluarkan dari keranjang."
        }
        Column {
            if (catatan != null) {
                Text(
                    text = catatan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            QtyControl(
                qty = jumlah,
                stok = dibuka.stok,
                enabled = dibuka.stok > 0,
                onQtyChange = { viewModel.setQty(dibuka, it) },
                onStokHabis = {}
            )
        }
    }
}

/**
 * Bar keranjang mengambang.
 *
 * Jumlah item dianimasikan dengan animateIntAsState — angka berjalan naik/turun
 * alih-alih berganti mendadak. Detail kecil, tapi inilah yang membedakan aplikasi
 * yang terasa responsif dari yang terasa seperti form web.
 */
@Composable
private fun CartBar(
    totalItem: Int,
    totalHarga: Int,
    ringkasan: String,
    onClick: () -> Unit
) {
    val itemAnim by animateIntAsState(
        targetValue = totalItem,
        animationSpec = Motion.fadeSpec(),
        label = "cartItemCount"
    )
    val hargaAnim by animateIntAsState(
        targetValue = totalHarga,
        animationSpec = androidx.compose.animation.core.tween(
            Motion.DURATION_MEDIUM,
            easing = Motion.EmphasizedDecelerate
        ),
        label = "cartTotal"
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    .bouncyClickable(scaleDown = 0.98f, haptic = true, onClick = onClick)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingCart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$itemAnim Item · ${Formatters.rupiah(hargaAnim)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = ringkasan,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Lanjut ke pembayaran",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
