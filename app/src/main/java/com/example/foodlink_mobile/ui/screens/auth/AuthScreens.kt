package com.example.foodlink_mobile.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.ui.components.slideUpEnter
import com.example.foodlink_mobile.ui.theme.Motion
import kotlinx.coroutines.delay

/**
 * LAYAR MASUK — pengganti activity_login2.xml.
 *
 * PERBAIKAN UTAMA:
 * 1. LoadingDialog full-screen yang memblokir hilang. Umpan balik kini di dalam
 *    tombol (lihat catatan di AuthCommon.kt). Form tetap terlihat & terbaca.
 * 2. `android:layout_marginBottom="-32dp"` pada CardView lama membuat sudut bawah
 *    kartu dipotong keluar layar — trik yang rapuh dan menghasilkan overdraw.
 *    Di sini bentuknya cukup RoundedCornerShape pada permukaan yang memang
 *    berakhir di dasar layar.
 * 3. imePadding(): saat papan ketik naik, tombol ikut naik. Versi lama memakai
 *    ScrollView tanpa adjustResize di manifest, jadi tombol "MASUK SEKARANG"
 *    bisa tertutup papan ketik pada layar pendek.
 * 4. Logo lama memakai ic_launcher_foreground yang di-tint putih — ikon peluncur
 *    dipakai sebagai ilustrasi. Sekarang memakai logo asli aplikasi.
 */
@Composable
fun LoginScreen(
    form: AuthViewModel.FormMasuk,
    sedangProses: Boolean,
    galat: String?,
    onEmailBerubah: (String) -> Unit,
    onPasswordBerubah: (String) -> Unit,
    onMasuk: () -> Unit,
    onLupaSandi: () -> Unit,
    onKeDaftar: () -> Unit,
    onBantuan: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.primary
    ) {
        AuthScaffold(
            judul = "Selamat Datang",
            subjudul = "Masuk untuk melanjutkan ke FoodLink"
        ) {
            KolomIsian(
                nilai = form.email,
                onNilaiBerubah = onEmailBerubah,
                label = "Email",
                ikon = Icons.Rounded.Email,
                jenis = KeyboardType.Email,
                galat = form.galatEmail
            )

            Spacer(Modifier.height(12.dp))

            KolomIsian(
                nilai = form.password,
                onNilaiBerubah = onPasswordBerubah,
                label = "Password",
                ikon = Icons.Rounded.Lock,
                jenis = KeyboardType.Password,
                rahasia = true,
                imeAction = ImeAction.Done,
                onSelesai = onMasuk,
                galat = form.galatPassword
            )

            TextButton(onClick = onLupaSandi, modifier = Modifier.align(Alignment.End)) {
                Text("Lupa password?")
            }

            Spacer(Modifier.height(4.dp))

            BannerGalat(pesan = galat)

            Spacer(Modifier.height(16.dp))

            TombolUtama(
                teks = "Masuk Sekarang",
                onClick = onMasuk,
                sedangProses = sedangProses
            )

            Spacer(Modifier.height(8.dp))

            TextButton(
                onClick = onKeDaftar,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Belum punya akun? Daftar di sini", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(8.dp))

            TextButton(onClick = onBantuan, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Butuh bantuan?",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Meminta tautan untuk mengatur ulang kata sandi. */
@Composable
fun LupaSandiScreen(
    form: AuthViewModel.FormLupaSandi,
    sedangProses: Boolean,
    galat: String?,
    onEmailBerubah: (String) -> Unit,
    onKirim: () -> Unit,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.primary
    ) {
        AuthScaffold(
            judul = "Lupa Password",
            subjudul = "Kami kirim tautan untuk membuat password baru ke email Anda",
            tampilkanLogo = false
        ) {
            if (form.terkirim == null) {
                KolomIsian(
                    nilai = form.email,
                    onNilaiBerubah = onEmailBerubah,
                    label = "Email",
                    ikon = Icons.Rounded.Email,
                    jenis = KeyboardType.Email,
                    imeAction = ImeAction.Done,
                    onSelesai = onKirim,
                    galat = form.galatEmail
                )

                Spacer(Modifier.height(16.dp))

                BannerGalat(pesan = galat)

                Spacer(Modifier.height(16.dp))

                TombolUtama(teks = "Kirim Tautan", onClick = onKirim, sedangProses = sedangProses)
            } else {
                Text(
                    text = form.terkirim,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(8.dp))

            TextButton(onClick = onKembali, modifier = Modifier.fillMaxWidth()) {
                Text("Kembali ke halaman masuk", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * LAYAR DAFTAR — pengganti activity_register.xml.
 *
 * Selain perbaikan yang sama dengan layar Masuk, di sini pesan galat dari server
 * tidak lagi ditampilkan sebagai JSON mentah. RegisterActivity lama menulis
 * `Toast("Register Gagal: $errorBody")` — user melihat kurung kurawal.
 */
@Composable
fun RegisterScreen(
    form: AuthViewModel.FormDaftar,
    sedangProses: Boolean,
    galat: String?,
    onNamaBerubah: (String) -> Unit,
    onEmailBerubah: (String) -> Unit,
    onTeleponBerubah: (String) -> Unit,
    onGenderBerubah: (String) -> Unit,
    onPasswordBerubah: (String) -> Unit,
    onKonfirmasiBerubah: (String) -> Unit,
    onDaftar: () -> Unit,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.primary
    ) {
        AuthScaffold(
            judul = "Buat Akun",
            subjudul = "Bergabung dengan komunitas FoodLink",
            tampilkanLogo = false
        ) {
            KolomIsian(
                nilai = form.nama,
                onNilaiBerubah = onNamaBerubah,
                label = "Nama Lengkap",
                ikon = Icons.Rounded.Badge,
                galat = form.galatNama
            )

            Spacer(Modifier.height(12.dp))

            KolomIsian(
                nilai = form.email,
                onNilaiBerubah = onEmailBerubah,
                label = "Email",
                ikon = Icons.Rounded.Email,
                jenis = KeyboardType.Email,
                galat = form.galatEmail
            )

            Spacer(Modifier.height(12.dp))

            KolomIsian(
                nilai = form.telepon,
                onNilaiBerubah = onTeleponBerubah,
                label = "Nomor Telepon (opsional)",
                ikon = Icons.Rounded.Phone,
                jenis = KeyboardType.Phone
            )

            Spacer(Modifier.height(16.dp))

            PilihanGender(
                label = "Jenis Kelamin (opsional)",
                terpilih = form.gender,
                onPilih = onGenderBerubah
            )

            Spacer(Modifier.height(16.dp))

            KolomIsian(
                nilai = form.password,
                onNilaiBerubah = onPasswordBerubah,
                label = "Password",
                ikon = Icons.Rounded.Lock,
                jenis = KeyboardType.Password,
                rahasia = true,
                galat = form.galatPassword
            )

            Spacer(Modifier.height(12.dp))

            KolomIsian(
                nilai = form.konfirmasi,
                onNilaiBerubah = onKonfirmasiBerubah,
                label = "Konfirmasi Password",
                ikon = Icons.Rounded.LockReset,
                jenis = KeyboardType.Password,
                rahasia = true,
                imeAction = ImeAction.Done,
                onSelesai = onDaftar,
                galat = form.galatKonfirmasi
            )

            Spacer(Modifier.height(16.dp))

            BannerGalat(pesan = galat)

            Spacer(Modifier.height(16.dp))

            TombolUtama(
                teks = "Daftar",
                onClick = onDaftar,
                sedangProses = sedangProses
            )

            Spacer(Modifier.height(8.dp))

            TextButton(
                onClick = onKembali,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sudah punya akun? Masuk", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Kerangka bersama: header hijau + kartu putih yang naik dari bawah.
 *
 * Kartu masuk dengan slide-up sekali saat layar dibuka. Efeknya membuat form
 * terbaca sebagai lembar yang "diangkat" ke depan — jauh lebih terhubung
 * daripada kartu statis yang sudah ada di tempatnya sejak frame pertama.
 */
@Composable
private fun AuthScaffold(
    judul: String,
    subjudul: String,
    modifier: Modifier = Modifier,
    tampilkanLogo: Boolean = true,
    isi: @Composable ColumnScope.() -> Unit
) {
    val skalaLogo = remember { Animatable(0.75f) }
    var tampilKartu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        skalaLogo.animateTo(1f, Motion.springSheet())
    }
    LaunchedEffect(Unit) {
        delay(80); tampilKartu = true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (tampilkanLogo) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .graphicsLayer {
                            scaleX = skalaLogo.value
                            scaleY = skalaLogo.value
                            alpha = skalaLogo.value
                        }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.logo),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(56.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            Text(
                text = judul,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subjudul,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }

        AnimatedVisibility(visible = tampilKartu, enter = slideUpEnter) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 28.dp, vertical = 32.dp)
                ) {
                    isi()
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
