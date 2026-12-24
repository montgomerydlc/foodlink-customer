package com.example.foodlink_mobile.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.ui.components.slideUpEnter
import com.example.foodlink_mobile.ui.theme.GreenDark
import com.example.foodlink_mobile.ui.theme.GreenPrimary
import com.example.foodlink_mobile.ui.theme.Motion
import kotlinx.coroutines.delay

/**
 * LAYAR SELAMAT DATANG — pengganti activity_login.xml.
 *
 * MASALAH VERSI LAMA:
 * 1. Layar datar berwarna hijau polos dengan ConstraintLayout dan nol animasi.
 * 2. Tiga ikon media sosial (facebook/google/instagram) ditampilkan sebagai
 *    ImageView TANPA satu pun listener — hiasan yang terlihat seperti tombol.
 *    Menekannya tidak melakukan apa-apa. Di sini ikon-ikon itu dihapus, karena
 *    tombol palsu lebih merusak kepercayaan daripada ketiadaan tombol.
 * 3. `layoutTelepon` adalah LinearLayout KOSONG yang tetap ikut di-inflate dan
 *    di-measure setiap kali layar dibuka.
 *
 * SEKARANG: gradasi hijau bergerak halus + logo yang masuk dengan spring, lalu
 * teks dan tombol menyusul bertahap. Semua animasi masuk lewat graphicsLayer dan
 * AnimatedVisibility — tidak ada relayout setelah frame pertama.
 */
@Composable
fun WelcomeScreen(
    onMasuk: () -> Unit,
    onDaftar: () -> Unit,
    onBantuan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skalaLogo = remember { Animatable(0.7f) }
    var tampilTeks by remember { mutableStateOf(false) }
    var tampilTombol by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        skalaLogo.animateTo(1f, Motion.springSheet())
    }
    LaunchedEffect(Unit) {
        delay(160); tampilTeks = true
        delay(140); tampilTombol = true
    }

    // Gradasi yang bergeser sangat pelan (8 detik satu putaran). Cukup untuk
    // membuat latar terasa hidup, cukup pelan untuk tidak mengganggu — dan
    // biayanya hanya satu shader di fase draw.
    val nafas = rememberInfiniteTransition(label = "nafasLatar")
    val geser by nafas.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = Motion.Standard),
            repeatMode = RepeatMode.Reverse
        ),
        label = "geserGradasi"
    )

    Surface(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(GreenPrimary, GreenDark),
                        startY = -400f + geser * 400f,
                        endY = 1400f + geser * 400f
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .graphicsLayer {
                            scaleX = skalaLogo.value
                            scaleY = skalaLogo.value
                            alpha = skalaLogo.value
                        }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.logo),
                        contentDescription = "Logo FoodLink",
                        modifier = Modifier.size(96.dp)
                    )
                }

                Spacer(Modifier.height(32.dp))

                AnimatedVisibility(visible = tampilTeks, enter = slideUpEnter) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Selamat Datang di",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White
                            ) {
                                Text(
                                    text = "FoodLink",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenPrimary,
                                    modifier = Modifier.padding(
                                        horizontal = 14.dp,
                                        vertical = 4.dp
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Selamatkan makanan berlebih, hemat pengeluaran,\nkurangi limbah bersama-sama.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.82f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(Modifier.height(44.dp))

                AnimatedVisibility(visible = tampilTombol, enter = slideUpEnter) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onMasuk,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = GreenPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Text(
                                text = "Masuk",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = onDaftar,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Text(
                                text = "Buat Akun Baru",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = tampilTombol,
                enter = slideUpEnter,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                TextButton(onClick = onBantuan) {
                    Text(
                        text = "Butuh bantuan?",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}
