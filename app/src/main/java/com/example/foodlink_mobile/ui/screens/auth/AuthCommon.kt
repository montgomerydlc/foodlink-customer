package com.example.foodlink_mobile.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.ui.theme.Motion

/**
 * Komponen bersama tiga layar autentikasi: Selamat Datang, Masuk, Daftar.
 *
 * MASALAH TERBESAR YANG DIPERBAIKI DI SINI — LoadingDialog:
 * activity_login2, activity_register, activity_edit_profile dan
 * activity_account_settings semuanya memanggil LoadingDialog.show(). Dialog itu
 * `setCancelable(false)` dan menutupi SELURUH layar. Jadi saat menekan "Masuk",
 * form yang baru diisi hilang di balik kotak abu-abu, dan kalau jaringan lambat
 * user tidak bisa membatalkan, tidak bisa memperbaiki email yang salah ketik,
 * tidak bisa apa-apa selain menunggu.
 *
 * Yang benar: umpan balik muncul DI TEMPAT aksinya, yaitu di dalam tombol yang
 * baru ditekan. [TombolUtama] menukar labelnya dengan spinner tanpa mengubah
 * ukuran tombol sedikit pun — tidak ada lompatan layout, dan konteks form tetap
 * terlihat sepanjang proses.
 */

/**
 * Tombol aksi utama dengan loading di dalam tombol.
 *
 * Teks memudar ke 0 lewat graphicsLayer (fase draw) sementara spinner memudar
 * masuk di posisi yang sama. Karena keduanya berada dalam Box yang tingginya
 * ditetapkan 54dp, tombol tidak pernah berubah ukuran — ini yang membuat
 * peralihannya tidak terasa seperti "kedipan".
 */
@Composable
fun TombolUtama(
    teks: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sedangProses: Boolean = false,
    aktif: Boolean = true
) {
    val alphaTeks by animateFloatAsState(
        targetValue = if (sedangProses) 0f else 1f,
        animationSpec = Motion.fadeSpec(),
        label = "alphaTeksTombol"
    )

    Button(
        onClick = onClick,
        enabled = aktif && !sedangProses,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        IsiTombol(teks = teks, alphaTeks = alphaTeks, sedangProses = sedangProses)
    }
}

/**
 * Isi tombol dipisah ke fungsi sendiri, bukan sekadar kerapian.
 *
 * Di dalam `Button { }` receiver implisitnya adalah RowScope, dan RowScope punya
 * overload AnimatedVisibility sendiri. Dipanggil langsung di sana, Kotlin memilih
 * versi RowScope padahal receiver terdekatnya BoxScope — dan menolak kompilasi.
 * Dengan dipisah, satu-satunya receiver yang tersisa adalah BoxScope, sehingga
 * yang terpilih adalah AnimatedVisibility biasa.
 */
@Composable
private fun IsiTombol(
    teks: String,
    alphaTeks: Float,
    sedangProses: Boolean
) {
    Box(contentAlignment = Alignment.Center) {
        Text(
            text = teks,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.graphicsLayer { alpha = alphaTeks }
        )
        AnimatedVisibility(
            visible = sedangProses,
            enter = fadeIn(Motion.enterSpec()),
            exit = fadeOut(Motion.exitSpec())
        ) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Kolom isian bergaya seragam.
 *
 * Dua hal yang tidak dimiliki versi XML:
 * 1. Pesan galat tampil PER KOLOM, tepat di bawah kolomnya. Versi lama memakai
 *    Toast untuk "Semua field wajib diisi" — pesan melayang di bawah layar tanpa
 *    memberi tahu kolom MANA yang kosong.
 * 2. Tombol mata untuk password memakai ikon Material, bukan
 *    passwordToggleEnabled yang menempel di TextInputLayout.
 */
@Composable
fun KolomIsian(
    nilai: String,
    onNilaiBerubah: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    ikon: ImageVector? = null,
    jenis: KeyboardType = KeyboardType.Text,
    rahasia: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
    onSelesai: (() -> Unit)? = null,
    galat: String? = null
) {
    var terlihat by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = nilai,
        onValueChange = onNilaiBerubah,
        label = { Text(label) },
        singleLine = true,
        isError = galat != null,
        supportingText = galat?.let { { Text(it) } },
        leadingIcon = ikon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = if (rahasia) {
            {
                IconButton(onClick = { terlihat = !terlihat }) {
                    Icon(
                        imageVector = if (terlihat) Icons.Rounded.VisibilityOff
                        else Icons.Rounded.Visibility,
                        contentDescription = if (terlihat) "Sembunyikan password"
                        else "Tampilkan password"
                    )
                }
            }
        } else null,
        visualTransformation = if (rahasia && !terlihat) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(keyboardType = jenis, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onSelesai?.invoke() }),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Pesan galat tingkat layar (mis. "Email atau password salah" dari server).
 *
 * Tampil sebagai banner lunak di atas tombol, bukan Toast. Toast muncul di luar
 * konteks dan hilang sendiri — kalau user sedang melihat kolom password, pesan
 * di dasar layar mudah terlewat sama sekali.
 */
@Composable
fun BannerGalat(pesan: String?, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = pesan != null,
        enter = fadeIn(Motion.enterSpec()),
        exit = fadeOut(Motion.exitSpec()),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = pesan ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** Pilihan jenis kelamin, dipakai di Daftar dan Edit Profil. */
@Composable
fun PilihanGender(
    label: String,
    terpilih: String,
    onPilih: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("Laki-laki", "Perempuan").forEach { gender ->
                ChipGender(
                    teks = gender,
                    terpilih = terpilih == gender,
                    onClick = { onPilih(gender) },
                    modifier = Modifier.weight(1f)
                )
            }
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
private fun ChipGender(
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
            BorderStroke(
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
