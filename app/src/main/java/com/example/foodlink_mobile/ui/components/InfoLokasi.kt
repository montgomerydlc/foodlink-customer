package com.example.foodlink_mobile.ui.components

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.utils.IzinSekali
import com.example.foodlink_mobile.utils.LokasiPembeli
import com.example.foodlink_mobile.utils.intentPengaturanAplikasi

/** Yang perlu disampaikan kepada pembeli selama posisinya belum diketahui. */
data class InfoLokasi(val pesan: String, val tombol: String? = null, val aksi: () -> Unit = {})

/**
 * Menyiapkan posisi pembeli untuk layar yang mengurutkan isinya dari yang terdekat. Izinnya diminta
 * sekali saat layar seperti ini pertama kali dibuka, dan posisinya diperbarui setiap layar tampil.
 *
 * @return null bila posisinya sudah diketahui
 */
@Composable
fun rememberInfoLokasi(): InfoLokasi? {
    val context = LocalContext.current
    val titik by LokasiPembeli.titik.collectAsStateWithLifecycle()
    val sedangMencari by LokasiPembeli.sedangMencari.collectAsStateWithLifecycle()

    var diizinkan by remember { mutableStateOf(LokasiPembeli.diizinkan(context)) }
    var menyala by remember { mutableStateOf(LokasiPembeli.menyala(context)) }
    var giliran by remember { mutableIntStateOf(0) }
    var mungkinTidakDitanya by rememberSaveable { mutableStateOf(false) }

    /** false sebelum pernah ditolak, dan setelah dua kali ditolak. Sejak itu Android menolak tanpa bertanya. */
    fun pernahDitolakSekali() = LokasiPembeli.IZIN.any {
        (context as? Activity)?.shouldShowRequestPermissionRationale(it) == true
    }

    val mintaIzin = rememberLauncherForActivityResult(RequestMultiplePermissions()) { hasil ->
        // Pembeli yang baru saja menolak pertanyaannya tidak dilempar ke pengaturan ponsel.
        if (mungkinTidakDitanya && hasil.values.none { it } && !pernahDitolakSekali()) {
            context.startActivity(intentPengaturanAplikasi(context))
        }
    }

    // Juga berjalan setelah pengguna menjawab pertanyaan izin atau kembali dari pengaturan ponsel.
    LifecycleResumeEffect(Unit) {
        diizinkan = LokasiPembeli.diizinkan(context)
        menyala = LokasiPembeli.menyala(context)
        giliran++
        onPauseOrDispose { }
    }

    LaunchedEffect(giliran) {
        when {
            giliran == 0 -> Unit // Layarnya belum benar-benar tampil.
            diizinkan -> LokasiPembeli.perbarui(context)
            IzinSekali.giliranBertanya(context, IzinSekali.LOKASI) -> mintaIzin.launch(LokasiPembeli.IZIN)
        }
    }

    return when {
        titik != null -> null
        !diizinkan -> InfoLokasi("Izinkan lokasi supaya toko terdekat tampil lebih dulu.", "Izinkan") {
            mungkinTidakDitanya = !pernahDitolakSekali()
            mintaIzin.launch(LokasiPembeli.IZIN)
        }
        !menyala -> InfoLokasi("Nyalakan lokasi ponsel supaya toko terdekat tampil lebih dulu.", "Nyalakan") {
            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        }
        sedangMencari -> InfoLokasi("Mencari toko terdekat dari lokasi Anda…")
        else -> InfoLokasi("Lokasi Anda belum ketemu, jadi jaraknya belum bisa dihitung.", "Coba lagi") { giliran++ }
    }
}

@Composable
fun BannerLokasi(info: InfoLokasi?, modifier: Modifier = Modifier) {
    AnimatedContent(targetState = info, contentKey = { it?.pesan }, label = "bannerLokasi") { isi ->
        if (isi == null) return@AnimatedContent

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.NearMe,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = isi.pesan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp)
                )
                if (isi.tombol != null) {
                    TextButton(onClick = isi.aksi) { Text(isi.tombol) }
                } else {
                    Spacer(Modifier.width(10.dp))
                }
            }
        }
    }
}
