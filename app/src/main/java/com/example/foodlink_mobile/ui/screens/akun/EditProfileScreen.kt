package com.example.foodlink_mobile.ui.screens.akun

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.screens.auth.BannerGalat
import com.example.foodlink_mobile.ui.screens.auth.KolomIsian
import com.example.foodlink_mobile.ui.screens.auth.PilihanGender
import com.example.foodlink_mobile.ui.screens.auth.TombolUtama
import com.example.foodlink_mobile.ui.theme.Motion

/**
 * LAYAR EDIT PROFIL — pengganti activity_edit_profile.xml.
 *
 * PERBAIKAN DARI VERSI LAMA:
 * 1. LoadingDialog "Memperbarui profil..." menutup seluruh form. Sekarang
 *    umpan balik ada di dalam tombol Simpan.
 * 2. Gender memakai AutoCompleteTextView dengan ArrayAdapter berisi dua item —
 *    dropdown untuk pilihan biner. Sekarang dua pilihan itu ditampilkan
 *    sekaligus sebagai chip: satu ketukan, bukan ketuk-buka-gulir-ketuk.
 * 3. Kalau update gagal, versi lama hanya berkata "Update gagal" — pesan asli
 *    dari server dibuang. Sekarang pesan validasi server ditampilkan apa adanya.
 * 4. Ada BUG diam di versi lama: bila response sukses tapi body().user null,
 *    tidak ada satu pun cabang yang jalan — dialog tertutup, tidak ada Toast,
 *    layar tidak pindah. User menekan Simpan dan seolah tidak terjadi apa-apa.
 *    Sekarang simpan selalu berakhir pada satu hasil yang jelas.
 */
@Composable
fun EditProfileScreen(
    form: AkunViewModel.FormEdit,
    sedangSimpan: Boolean,
    galat: String?,
    onNamaBerubah: (String) -> Unit,
    onEmailBerubah: (String) -> Unit,
    onTeleponBerubah: (String) -> Unit,
    onGenderBerubah: (String) -> Unit,
    onPasswordBerubah: (String) -> Unit,
    onSandiSaatIniBerubah: (String) -> Unit,
    onSimpan: () -> Unit,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FoodLinkTopBar(title = "Edit Profil", onBackClick = onKembali) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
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
                label = "Nomor Telepon",
                ikon = Icons.Rounded.Phone,
                jenis = KeyboardType.Phone,
                galat = form.galatTelepon
            )

            Spacer(Modifier.height(18.dp))

            PilihanGender(label = "Jenis Kelamin", terpilih = form.gender, onPilih = onGenderBerubah)

            Spacer(Modifier.height(18.dp))

            KolomIsian(
                nilai = form.password,
                onNilaiBerubah = onPasswordBerubah,
                label = "Password Baru (opsional)",
                ikon = Icons.Rounded.Lock,
                jenis = KeyboardType.Password,
                rahasia = true,
                imeAction = if (form.perluSandiSaatIni) ImeAction.Next else ImeAction.Done,
                onSelesai = onSimpan,
                galat = form.galatPassword
            )

            Text(
                text = "Kosongkan bila tidak ingin mengganti password.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )

            AnimatedVisibility(
                visible = form.perluSandiSaatIni,
                enter = fadeIn(Motion.enterSpec()),
                exit = fadeOut(Motion.exitSpec())
            ) {
                KolomIsian(
                    nilai = form.sandiSaatIni,
                    onNilaiBerubah = onSandiSaatIniBerubah,
                    label = "Password Saat Ini",
                    ikon = Icons.Rounded.Lock,
                    jenis = KeyboardType.Password,
                    rahasia = true,
                    imeAction = ImeAction.Done,
                    onSelesai = onSimpan,
                    galat = form.galatSandiSaatIni,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            BannerGalat(pesan = galat)

            Spacer(Modifier.height(16.dp))

            TombolUtama(
                teks = "Simpan Perubahan",
                onClick = onSimpan,
                sedangProses = sedangSimpan
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}
