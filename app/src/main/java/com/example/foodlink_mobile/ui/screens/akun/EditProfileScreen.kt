package com.example.foodlink_mobile.ui.screens.akun

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.screens.auth.BannerGalat
import com.example.foodlink_mobile.ui.screens.auth.KolomIsian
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

            Text(
                text = "Jenis Kelamin",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PilihanGender(
                    teks = "Laki-laki",
                    terpilih = form.gender == "Laki-laki",
                    onClick = { onGenderBerubah("Laki-laki") },
                    modifier = Modifier.weight(1f)
                )
                PilihanGender(
                    teks = "Perempuan",
                    terpilih = form.gender == "Perempuan",
                    onClick = { onGenderBerubah("Perempuan") },
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(
                visible = form.galatGender != null,
                enter = fadeIn(Motion.enterSpec()),
                exit = fadeOut(Motion.exitSpec())
            ) {
                Text(
                    text = form.galatGender ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }

            Spacer(Modifier.height(18.dp))

            KolomIsian(
                nilai = form.password,
                onNilaiBerubah = onPasswordBerubah,
                label = "Password Baru (opsional)",
                ikon = Icons.Rounded.Lock,
                jenis = KeyboardType.Password,
                rahasia = true,
                imeAction = ImeAction.Done,
                onSelesai = onSimpan
            )

            Text(
                text = "Kosongkan bila tidak ingin mengganti password.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )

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

/**
 * Chip pilihan gender.
 *
 * Menyusut ke 0.97 saat terpilih lalu kembali — isyarat taktil kecil yang
 * mengonfirmasi "pilihanmu terdaftar" tanpa perlu Toast maupun perubahan layout.
 */
@Composable
private fun PilihanGender(
    teks: String,
    terpilih: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skala by animateFloatAsState(
        targetValue = if (terpilih) 1f else 0.98f,
        animationSpec = Motion.springPress(),
        label = "skalaChipGender"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (terpilih) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (terpilih) {
            androidx.compose.foundation.BorderStroke(
                1.5.dp,
                MaterialTheme.colorScheme.primary
            )
        } else null,
        modifier = modifier
            .graphicsLayer {
                scaleX = skala
                scaleY = skala
            }
            .selectable(selected = terpilih, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = terpilih,
                enter = fadeIn(Motion.enterSpec()),
                exit = fadeOut(Motion.exitSpec())
            ) {
                Row {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                }
            }
            Text(
                text = teks,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (terpilih) FontWeight.SemiBold else FontWeight.Normal,
                color = if (terpilih) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
