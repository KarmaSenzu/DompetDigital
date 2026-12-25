package com.udin.dompetdigital.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.R
import com.udin.dompetdigital.ui.components.DompetKuBrandLogo
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.components.DompetTextButton
import com.udin.dompetdigital.ui.theme.DompetColors
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val icon: ImageVector,
    val judul: String,
    val subjudul: String,
)

private val daftarSlide = listOf(
    OnboardingSlide(
        icon = Icons.Rounded.AccountBalanceWallet,
        judul = "Tumbuh Bersama\nDompetKu",
        subjudul = "Kelola saldo, Virtual Account, dan QRIS dengan sistem yang aman dan transparan.",
    ),
    OnboardingSlide(
        icon = Icons.Rounded.SwapHoriz,
        judul = "Transfer Cepat\nPakai Nomor Rekening",
        subjudul = "Kirim dana ke sesama pengguna secara instan dengan pencatatan transaksi atomik.",
    ),
    OnboardingSlide(
        icon = Icons.Rounded.Security,
        judul = "Dilindungi PIN\n& Enkripsi Keystore",
        subjudul = "Setiap transfer aman dengan verifikasi PIN 6-digit dan autentikasi JWT.",
    ),
)

/**
 * Layar Onboarding 3 slide bergaya Navy-Gold DompetKu.
 */
@Composable
fun OnboardingScreen(
    onKeSignUp: () -> Unit,
    onKeSignIn: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { daftarSlide.size })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(DompetColors.NavyDark, DompetColors.NavyPrimary),
                ),
            ),
    ) {
        Image(
            painter = painterResource(id = R.drawable.ornament_batik_corner_tl),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(185.dp)
                .alpha(0.55f),
        )
        Image(
            painter = painterResource(id = R.drawable.ornament_batik_corner_br),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(185.dp)
                .alpha(0.45f),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            DompetKuBrandLogo(
                ukuranIkon = 38.dp,
                ukuranTeks = 22.sp,
                modeGelap = true,
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { halaman ->
                val slide = daftarSlide[halaman]
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(170.dp)
                            .clip(CircleShape)
                            .background(DompetColors.GoldPrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = slide.icon,
                            contentDescription = slide.judul,
                            tint = DompetColors.GoldBright,
                            modifier = Modifier.size(80.dp),
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                color = DompetColors.White,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val aktif = daftarSlide[pagerState.currentPage]
                    Text(
                        text = aktif.judul,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = DompetColors.BlackText,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = aktif.subjudul,
                        fontSize = 14.sp,
                        color = DompetColors.GreyText,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(26.dp))

                    if (pagerState.currentPage == daftarSlide.lastIndex) {
                        DompetPrimaryButton(text = "Mulai Sekarang", onClick = onKeSignUp)
                        Spacer(modifier = Modifier.height(6.dp))
                        DompetTextButton(text = "Sudah Punya Akun? Masuk", onClick = onKeSignIn)
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row {
                                repeat(daftarSlide.size) { idx ->
                                    val terpilih = idx == pagerState.currentPage
                                    Box(
                                        modifier = Modifier
                                            .size(if (terpilih) 11.dp else 9.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (terpilih) DompetColors.GoldPrimary else DompetColors.BorderSubtle,
                                            ),
                                    )
                                    if (idx < daftarSlide.lastIndex) Spacer(modifier = Modifier.width(8.dp))
                                }
                            }

                            DompetPrimaryButton(
                                text = "Lanjut",
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                },
                                modifier = Modifier.width(136.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
