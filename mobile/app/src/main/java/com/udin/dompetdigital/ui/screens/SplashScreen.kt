package com.udin.dompetdigital.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.R
import com.udin.dompetdigital.ui.components.DompetKuBrandLogo
import com.udin.dompetdigital.ui.theme.DompetColors
import kotlinx.coroutines.delay

/**
 * Layar Splash DompetKu sesuai mockup: latar Navy gelap (#081733 - #0E234A),
 * ornamen batik emas transparan di sudut kiri atas & kanan bawah, logo dompet ukir emas,
 * slogan "Simpel, Aman, & Real-Time", serta progress bar tipis bercahaya emas.
 */
@Composable
fun SplashScreen(
    sudahLogin: Boolean,
    onKeHome: () -> Unit,
    onKeOnboarding: () -> Unit,
) {
    var targetProgress by remember { mutableFloatStateOf(0.15f) }
    val progressAnimasi by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
        label = "splashProgress",
    )

    LaunchedEffect(Unit) {
        targetProgress = 1f
        delay(1250)
        if (sudahLogin) onKeHome() else onKeOnboarding()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        DompetColors.NavyDark,
                        DompetColors.NavyPrimary,
                        DompetColors.NavyDark,
                    ),
                ),
            ),
    ) {
        Image(
            painter = painterResource(id = R.drawable.ornament_batik_corner_tl),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(210.dp)
                .alpha(0.65f),
        )
        Image(
            painter = painterResource(id = R.drawable.ornament_batik_corner_br),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(215.dp)
                .alpha(0.65f),
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DompetKuBrandLogo(
                ukuranIkon = 52.dp,
                ukuranTeks = 30.sp,
                modeGelap = true,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Simpel, Aman, & Real-Time",
                color = DompetColors.White.copy(alpha = 0.78f),
                fontSize = 13.sp,
                letterSpacing = 0.4.sp,
            )
            Spacer(modifier = Modifier.height(22.dp))

            // Track progress bar bercahaya emas seperti mockup Splash DompetKu
            Box(
                modifier = Modifier
                    .width(210.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .background(Color(0xFF061126))
                    .border(
                        width = 0.7.dp,
                        color = DompetColors.GoldDark.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(50.dp),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressAnimasi)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50.dp))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    DompetColors.GoldDark,
                                    DompetColors.GoldBright,
                                    Color(0xFFFFE599),
                                ),
                            ),
                        ),
                )
            }
        }
    }
}
