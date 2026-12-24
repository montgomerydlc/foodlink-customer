package com.example.foodlink_mobile.ui.screens.chat

import android.graphics.Typeface
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.foodlink_mobile.data.ChatMessage
import com.example.foodlink_mobile.ui.components.FoodLinkTopBar
import com.example.foodlink_mobile.ui.components.bouncyClickable
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.utils.Formatters
import io.noties.markwon.Markwon
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin

/**
 * LAYAR AI CHAT — pengganti activity_ai_chat.xml + ChatAdapter + 2 layout item.
 *
 * MASALAH VERSI LAMA:
 * 1. `adapter.notifyItemInserted(...)` diikuti `rvChat.scrollToPosition(...)`.
 *    scrollToPosition MELOMPAT tanpa animasi, dan dipanggil di frame yang sama
 *    dengan penyisipan item — jadi kadang mendarat di posisi lama. Di sini
 *    animateScrollToItem berjalan setelah komposisi, dan bergulir mulus.
 * 2. Gelembung baru muncul mendadak. Sekarang tiap gelembung masuk dengan fade
 *    + geser dari sisi pengirimnya, seperti aplikasi chat sungguhan.
 * 3. "FoodLink AI sedang mengetik..." hanya teks statis. Sekarang tiga titik
 *    berdenyut bergiliran — sinyal hidup yang sebenarnya.
 * 4. Percakapan hilang saat rotasi (state disimpan di Activity). Sekarang di
 *    ViewModel, jadi bertahan melewati perubahan konfigurasi.
 * 5. Kegagalan jaringan hanya Toast yang lewat 2 detik. Sekarang jadi gelembung
 *    sistem yang tetap terbaca di alur percakapan.
 *
 * CATATAN MARKDOWN:
 * Balasan AI berformat Markdown. Markwon (library View) DIPERTAHANKAN lewat
 * AndroidView khusus untuk gelembung AI — menggantinya dengan parser Compose
 * buatan sendiri berarti mempertaruhkan tabel, daftar, dan blok kode yang
 * selama ini sudah tampil benar. Gelembung user memakai Text biasa karena
 * teks user tidak pernah di-render sebagai Markdown.
 */
@Composable
fun AiChatScreen(
    pesan: List<ChatMessage>,
    draf: String,
    sedangMengetik: Boolean,
    sisaPesan: Int?,
    onDrafBerubah: (String) -> Unit,
    onKirim: () -> Unit,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    // Bergulir ke bawah setiap kali ada pesan baru ATAU indikator mengetik
    // berubah — keduanya menambah tinggi konten di dasar daftar.
    LaunchedEffect(pesan.size, sedangMengetik) {
        if (pesan.isNotEmpty()) {
            listState.animateScrollToItem(pesan.lastIndex + if (sedangMengetik) 1 else 0)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            FoodLinkTopBar(
                title = "FoodLink AI Assistant",
                onBackClick = onKembali,
                actions = { if (sisaPesan != null) SisaPesan(sisaPesan) }
            )
        },
        bottomBar = {
            BilahMasukan(
                draf = draf,
                bisaKirim = draf.isNotBlank() && !sedangMengetik && draf.trim().length <= AiChatViewModel.MAKS_KARAKTER,
                onDrafBerubah = onDrafBerubah,
                onKirim = onKirim
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Key memakai timestamp + indeks: stabil, jadi Compose tidak menyusun
            // ulang gelembung lama ketika satu pesan baru masuk di bawahnya.
            items(
                count = pesan.size,
                key = { i -> "${pesan[i].timestamp}-$i" }
            ) { i ->
                GelembungPesan(pesan = pesan[i])
            }

            item(key = "mengetik") {
                AnimatedVisibility(
                    visible = sedangMengetik,
                    enter = fadeIn(Motion.enterSpec()),
                    exit = fadeOut(Motion.exitSpec())
                ) {
                    IndikatorMengetik()
                }
            }
        }
    }
}

/** Jatah pesan hari ini, di kanan bilah atas. */
@Composable
private fun SisaPesan(sisa: Int) {
    Text(
        text = "Sisa $sisa pesan",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(end = 12.dp)
    )
}

/**
 * Satu gelembung pesan.
 *
 * Animasi masuk memakai Animatable, bukan animateFloatAsState: lintasannya 0 -> 1
 * SEKALI saat gelembung pertama disusun. animateFloatAsState dengan target 1f
 * tidak akan menganimasi apa pun karena nilainya sudah 1f sejak awal.
 */
@Composable
private fun GelembungPesan(pesan: ChatMessage) {
    val dariUser = pesan.role == "user"
    val sistem = pesan.role == "system"

    val masuk = remember { Animatable(0f) }
    LaunchedEffect(Unit) { masuk.animateTo(1f, Motion.springSheet()) }

    val warnaLatar = when {
        sistem -> MaterialTheme.colorScheme.errorContainer
        dariUser -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val warnaTeks = when {
        sistem -> MaterialTheme.colorScheme.error
        dariUser -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    // Sudut yang "menempel" ke sisi pengirim — 4dp di sudut bawah dekat tepi,
    // 18dp di sudut lain. Detail kecil yang membedakan chat dari daftar kartu.
    val bentuk = when {
        sistem -> RoundedCornerShape(12.dp)
        dariUser -> RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
        else -> RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = when {
            sistem -> Arrangement.Center
            dariUser -> Arrangement.End
            else -> Arrangement.Start
        }
    ) {
        Surface(
            shape = bentuk,
            color = warnaLatar,
            shadowElevation = if (sistem) 0.dp else 1.dp,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .graphicsLayer {
                    alpha = masuk.value
                    // Naik 12px sambil memudar masuk, digeser dari sisi pengirim
                    // supaya terasa "dilempar" dari tempat asalnya.
                    translationY = (1f - masuk.value) * 12f
                    translationX = (1f - masuk.value) * if (dariUser) 16f else -16f
                }
        ) {
            if (dariUser || sistem) {
                Text(
                    text = pesan.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = warnaTeks,
                    textAlign = if (sistem) TextAlign.Center else null,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            } else {
                TeksMarkdown(
                    markdown = pesan.content,
                    warna = warnaTeks,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

/**
 * Render Markdown lewat Markwon.
 *
 * Markwon menulis ke TextView, jadi ini satu-satunya titik interop View yang
 * tersisa di aplikasi. Dipertahankan dengan sadar: mengganti Markwon dengan
 * parser Compose buatan sendiri berarti menulis ulang dukungan daftar, tabel,
 * blok kode, dan tautan — pekerjaan besar dengan risiko regresi nyata pada
 * fitur yang selama ini sudah benar.
 *
 * `remember(context)` memastikan instance Markwon dibuat sekali, bukan tiap
 * recomposition. Markwon.create() memuat plugin dan parser — mahal untuk
 * dipanggil di setiap frame.
 *
 * Lebarnya selalu penuh: Markwon mengukur kolom tabel dari lebar TextView, jadi pada TextView
 * yang selebar isinya, tabelnya ikut menciut.
 */
@Composable
private fun TeksMarkdown(markdown: String, warna: Color, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val markwon = remember(context) {
        Markwon.builder(context)
            .usePlugin(TablePlugin.create(context))
            .usePlugin(StrikethroughPlugin.create())
            .build()
    }
    val warnaArgb = warna.toArgb()
    val warnaTautan = MaterialTheme.colorScheme.primary.toArgb()

    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setLineSpacing(0f, 1.25f)
                typeface = Typeface.SANS_SERIF
                includeFontPadding = false
            }
        },
        update = { view ->
            view.setTextColor(warnaArgb)
            view.setLinkTextColor(warnaTautan)
            markwon.setMarkdown(view, markdown)
        }
    )
}

/**
 * Tiga titik yang berdenyut bergiliran.
 *
 * Satu transisi tak-hingga dipakai untuk ketiganya; tiap titik hanya menggeser
 * fasenya. Lebih murah daripada tiga animasi terpisah, dan fasenya dijamin
 * selalu sinkron.
 */
@Composable
private fun IndikatorMengetik() {
    val transisi = rememberInfiniteTransition(label = "mengetik")
    val fase by transisi.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = Motion.Standard),
            repeatMode = RepeatMode.Restart
        ),
        label = "faseTitik"
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                repeat(3) { indeks ->
                    // Jarak fase ke titik ini, dibungkus supaya mulus di batas siklus.
                    val jarak = ((fase - indeks + 3f) % 3f).coerceAtMost(1f)
                    val naik = 1f - jarak
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .graphicsLayer {
                                val s = 0.7f + naik * 0.5f
                                scaleX = s
                                scaleY = s
                                alpha = 0.4f + naik * 0.6f
                            }
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                }
            }
        }
    }
}

/**
 * Bilah masukan pesan.
 *
 * imePadding() di sini yang membuat bilah naik mengikuti papan ketik. Versi XML
 * lama mengandalkan fitsSystemWindows pada ConstraintLayout — yang tidak bekerja
 * konsisten di mode edge-to-edge Android 15, sehingga kolom ketik kadang
 * tertutup papan ketiknya sendiri.
 */
@Composable
private fun BilahMasukan(
    draf: String,
    bisaKirim: Boolean,
    onDrafBerubah: (String) -> Unit,
    onKirim: () -> Unit
) {
    // Tombol kirim mengecil & meredup saat belum ada teks. User tahu tombolnya
    // belum aktif tanpa perlu menekannya lebih dulu untuk mencari tahu.
    val skala by animateFloatAsState(
        targetValue = if (bisaKirim) 1f else 0.82f,
        animationSpec = Motion.springPress(),
        label = "skalaKirim"
    )
    val warnaTombol by animateColorAsState(
        targetValue = if (bisaKirim) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = Motion.fadeSpec(),
        label = "warnaKirim"
    )
    val warnaIkon by animateColorAsState(
        targetValue = if (bisaKirim) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = Motion.fadeSpec(),
        label = "warnaIkonKirim"
    )

    val terlaluPanjang = draf.trim().length > AiChatViewModel.MAKS_KARAKTER

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = draf,
                onValueChange = onDrafBerubah,
                placeholder = { Text("Tanya sesuatu ke AI...") },
                isError = terlaluPanjang,
                supportingText = if (terlaluPanjang) {
                    {
                        Text(
                            "Terlalu panjang: ${Formatters.number(draf.trim().length)} dari maksimal " +
                                "${Formatters.number(AiChatViewModel.MAKS_KARAKTER)} karakter"
                        )
                    }
                } else null,
                maxLines = 4,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = Color.Transparent,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(onSend = { if (bisaKirim) onKirim() }),
                modifier = Modifier.weight(1f)
            )

            Spacer(Modifier.size(8.dp))

            Box(
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .size(48.dp)
                    .graphicsLayer {
                        scaleX = skala
                        scaleY = skala
                    }
                    .background(warnaTombol, CircleShape)
                    .bouncyClickable(enabled = bisaKirim, haptic = true, onClick = onKirim),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Kirim",
                    tint = warnaIkon,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
