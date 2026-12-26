package com.example.foodlink_mobile.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.data.Transaksi
import com.example.foodlink_mobile.ui.components.FoodLinkBottomBar
import com.example.foodlink_mobile.ui.components.FoodLinkTab
import com.example.foodlink_mobile.ui.components.pressScale
import com.example.foodlink_mobile.ui.screens.detail.DialogKonfirmasi
import com.example.foodlink_mobile.ui.screens.history.HistoryScreen
import com.example.foodlink_mobile.ui.screens.home.HomeActions
import com.example.foodlink_mobile.ui.screens.home.HomeScreen
import com.example.foodlink_mobile.ui.screens.profile.ProfileActions
import com.example.foodlink_mobile.ui.screens.profile.ProfileScreen
import com.example.foodlink_mobile.ui.theme.Motion

/**
 * Shell dashboard: bottom bar + konten tab + FAB.
 *
 * KENAPA AnimatedContent, BUKAN NavHost:
 * Navigation Compose membongkar composable tab yang ditinggalkan dan hanya
 * menyimpan state yang eksplisit di-saveable. Untuk 3 tab yang saling
 * berdampingan, AnimatedContent dengan rememberSaveable jauh lebih sederhana dan
 * lebih ringan — dan yang terpenting, TIDAK ada yang di-inflate ulang, yang
 * merupakan inti masalah pada implementasi Fragment lama.
 *
 * ARAH GESERAN PUNYA MAKNA:
 * Berpindah ke tab kanan menggeser konten dari kanan; ke tab kiri dari kiri.
 * Otak memakai arah gerak untuk membangun peta spasial aplikasi. Kode lama tidak
 * punya animasi sama sekali (tidak ada setCustomAnimations), jadi setiap tab
 * terasa seperti aplikasi yang berbeda.
 */
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    homeActions: HomeActions,
    profileActions: ProfileActions,
    onTransaksiClick: (Transaksi) -> Unit,
    onAiChatClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // rememberSaveable: tab yang aktif bertahan melewati rotasi layar dan
    // process death. Kode lama selalu kembali ke Home.
    var selectedTab by rememberSaveable { mutableStateOf(FoodLinkTab.Home) }

    val profil by viewModel.profil.collectAsStateWithLifecycle()
    val slider by viewModel.slider.collectAsStateWithLifecycle()
    val adaNotifikasiBaru by viewModel.adaNotifikasiBaru.collectAsStateWithLifecycle()
    val riwayat by viewModel.riwayat.collectAsStateWithLifecycle()
    val menyegarkanRiwayat by viewModel.sedangMenyegarkanRiwayat.collectAsStateWithLifecycle()
    val pesan by viewModel.pesan.collectAsStateWithLifecycle()

    var tanyaKeluar by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Snackbar menggantikan Toast. Toast digambar di window terpisah milik sistem,
    // muncul di luar hierarki aplikasi, dan tidak bisa dianimasikan. Snackbar
    // masuk dengan slide+fade dan mengikuti tema aplikasi.
    LaunchedEffect(pesan) {
        pesan?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.pesanDitampilkan()
        }
    }

    // Riwayat dimuat saat tab-nya dibuka, bukan saat dashboard dibuka. Menunda
    // request yang belum tentu dipakai membuat layar pertama tampil lebih cepat.
    LaunchedEffect(selectedTab) {
        if (selectedTab == FoodLinkTab.History) viewModel.muatRiwayat()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        // contentWindowInsets nol: tiap layar mengurus insets-nya sendiri
        // (statusBarsPadding di header, navigationBarsPadding di bottom bar),
        // supaya poster header tetap bisa membentang ke belakang status bar.
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = {
            FoodLinkBottomBar(
                selected = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        floatingActionButton = {
            if (selectedTab == FoodLinkTab.Home) {
                val sentuhan = remember { MutableInteractionSource() }
                FloatingActionButton(
                    onClick = onAiChatClick,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    interactionSource = sentuhan,
                    modifier = Modifier.pressScale(sentuhan, scaleDown = 0.9f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "Tanya AI")
                }
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = selectedTab,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            transitionSpec = {
                // ordinal menentukan arah: tab kanan masuk dari kanan.
                val maju = targetState.ordinal > initialState.ordinal
                val jarak = if (maju) 1 else -1

                (
                    slideInHorizontally(Motion.slideSpec()) { width -> jarak * width / 6 } +
                        fadeIn(Motion.enterSpec())
                    ) togetherWith (
                    slideOutHorizontally(
                        tween(Motion.DURATION_FAST, easing = Motion.EmphasizedAccelerate)
                    ) { width -> -jarak * width / 6 } + fadeOut(Motion.exitSpec())
                    ) using SizeTransform(clip = false)
            },
            label = "tabTransition"
        ) { tab ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
                when (tab) {
                    FoodLinkTab.Home -> HomeScreen(
                        profil = profil,
                        slider = slider,
                        adaNotifikasiBaru = adaNotifikasiBaru,
                        actions = homeActions
                    )

                    FoodLinkTab.History -> HistoryScreen(
                        state = riwayat,
                        sedangMenyegarkan = menyegarkanRiwayat,
                        onSegarkan = { viewModel.segarkanRiwayat() },
                        onMuatLagi = { viewModel.muatRiwayatLagi() },
                        onItemClick = onTransaksiClick
                    )

                    FoodLinkTab.Profile -> ProfileScreen(
                        profil = profil,
                        actions = profileActions.copy(logout = { tanyaKeluar = true })
                    )
                }
            }
        }
    }

    if (tanyaKeluar) {
        DialogKonfirmasi(
            judul = "Keluar dari Akun",
            isi = "Anda perlu masuk kembali untuk memesan dan melihat riwayat.",
            labelYa = "Ya, Keluar",
            onYa = {
                tanyaKeluar = false
                profileActions.logout()
            },
            onTutup = { tanyaKeluar = false }
        )
    }
}
