package com.udin.dompetdigital.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.R
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.DompetFormInput
import com.udin.dompetdigital.ui.components.DompetKuBrandLogo
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.theme.DompetColors
import kotlinx.coroutines.launch

/**
 * Layar Daftar Akun DompetKu dengan tema Navy-Gold selaras layar Masuk.
 */
@Composable
fun SignUpScreen(
    repository: DompetRepository,
    onDaftarDanLoginSukses: () -> Unit,
    onKeSignIn: () -> Unit,
) {
    var nama by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    var fieldErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DompetColors.LightBackground),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .align(Alignment.TopCenter),
        ) {
            val w = size.width
            val h = size.height
            val pathNavy = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.72f)
                quadraticTo(w * 0.48f, h * 0.96f, 0f, h * 0.98f)
                close()
            }
            drawPath(
                path = pathNavy,
                brush = Brush.verticalGradient(
                    colors = listOf(DompetColors.NavyDark, DompetColors.NavyPrimary),
                ),
            )
            val pathEmas = Path().apply {
                moveTo(0f, h * 0.98f)
                quadraticTo(w * 0.48f, h * 0.96f, w, h * 0.72f)
            }
            drawPath(
                path = pathEmas,
                brush = Brush.horizontalGradient(
                    colors = listOf(DompetColors.GoldDark, DompetColors.GoldBright, DompetColors.GoldPrimary),
                ),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        Image(
            painter = painterResource(id = R.drawable.ornament_batik_corner_tl),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(160.dp)
                .alpha(0.55f),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DompetKuBrandLogo(
                ukuranIkon = 44.dp,
                ukuranTeks = 26.sp,
                modeGelap = true,
            )

            Spacer(modifier = Modifier.height(20.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Buat Akun DompetKu",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = DompetColors.White,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Dapatkan nomor rekening digital unik secara instan",
                    fontSize = 13.sp,
                    color = DompetColors.White.copy(alpha = 0.78f),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(22.dp), spotColor = DompetColors.NavyDark.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(22.dp),
                color = DompetColors.White,
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    DompetFormInput(
                        label = "Nama Lengkap",
                        value = nama,
                        onValueChange = { nama = it },
                        placeholder = "Masukkan nama lengkap",
                        leadingIcon = Icons.Outlined.Person,
                        errorText = fieldErrors["nama"],
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    DompetFormInput(
                        label = "Alamat Email",
                        value = email,
                        onValueChange = { email = it },
                        placeholder = "contoh@email.com",
                        leadingIcon = Icons.Outlined.Email,
                        keyboardType = KeyboardType.Email,
                        errorText = fieldErrors["email"],
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    DompetFormInput(
                        label = "Password (minimal 8 karakter)",
                        value = password,
                        onValueChange = { password = it },
                        placeholder = "Minimal 8 karakter",
                        leadingIcon = Icons.Outlined.Lock,
                        isPassword = true,
                        errorText = fieldErrors["password"],
                    )

                    if (!pesanError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = pesanError!!,
                            color = DompetColors.RedError,
                            fontSize = 13.sp,
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    DompetPrimaryButton(
                        text = "Daftar Sekarang",
                        loading = loading,
                        onClick = {
                            loading = true
                            pesanError = null
                            fieldErrors = emptyMap()
                            scope.launch {
                                when (val daftar = repository.register(nama, email, password)) {
                                    is ApiResult.Sukses -> {
                                        when (val login = repository.login(email, password)) {
                                            is ApiResult.Sukses -> onDaftarDanLoginSukses()
                                            is ApiResult.Gagal -> pesanError = login.pesan
                                            ApiResult.SesiHabis -> onKeSignIn()
                                        }
                                    }
                                    is ApiResult.Gagal -> {
                                        pesanError = daftar.pesan
                                        fieldErrors = daftar.fieldErrors
                                    }
                                    ApiResult.SesiHabis -> Unit
                                }
                                loading = false
                            }
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Sudah Punya Akun? Masuk",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = DompetColors.NavyPrimary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable(onClick = onKeSignIn),
            )
        }
    }
}
