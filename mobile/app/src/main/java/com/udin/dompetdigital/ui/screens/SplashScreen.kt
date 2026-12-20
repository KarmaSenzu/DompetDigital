package com.udin.dompetdigital.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.ui.theme.DompetColors
import kotlinx.coroutines.delay

/**
 * Layar Splash gelap (#020518) ala SplashPage Bank Sha.
 * Mengecek apakah JWT token sudah tersimpan di TokenManager; jika ada langsung ke Home, jika belum ke Onboarding.
 */
@Composable
fun SplashScreen(
    sudahLogin: Boolean,
    onKeHome: () -> Unit,
    onKeOnboarding: () -> Unit,
) {
    LaunchedEffect(Unit) {
        delay(1200)
        if (sudahLogin) onKeHome() else onKeOnboarding()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DompetColors.DarkBackground),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(DompetColors.PurplePrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = "Logo Dompet Digital",
                        tint = DompetColors.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "DompetKu",
                    color = DompetColors.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Simpel, Aman, & Real-Time",
                color = DompetColors.GreyText,
                fontSize = 13.sp,
            )
        }
    }
}
