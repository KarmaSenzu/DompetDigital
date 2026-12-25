package com.udin.dompetdigital.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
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
 * Layar Login DompetKu sesuai mockup: header lengkung Navy + ornamen batik emas,
 * logo DompetKu, kartu putih mengambang dengan tombol emas "Masuk Sekarang",
 * pemilih bahasa ID|EN, dialog bantuan & info biometrik, dan wave Navy-Gold di bagian bawah.
 */
@Composable
fun SignInScreen(
    repository: DompetRepository,
    onLoginSukses: () -> Unit,
    onKeSignUp: () -> Unit,
    onKeLupaPassword: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var bahasaInggris by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    var fieldErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var tampilDialogBantuan by remember { mutableStateOf(false) }
    var tampilDialogBiometrik by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DompetColors.LightBackground),
    ) {
        // Wave Navy + pita Emas bagian atas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .align(Alignment.TopCenter),
        ) {
            val w = size.width
            val h = size.height
            val pathNavy = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.72f)
                quadraticTo(w * 0.45f, h * 0.96f, 0f, h * 0.98f)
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
                quadraticTo(w * 0.45f, h * 0.96f, w, h * 0.72f)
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
                .size(165.dp)
                .alpha(0.58f),
        )

        // Wave Navy + pita Emas bagian bawah
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(105.dp)
                .align(Alignment.BottomCenter),
        ) {
            val w = size.width
            val h = size.height
            val pathNavyBawah = Path().apply {
                moveTo(0f, h * 0.18f)
                quadraticTo(w * 0.55f, h * 0.52f, w, 0f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = pathNavyBawah,
                brush = Brush.verticalGradient(
                    colors = listOf(DompetColors.NavyPrimary, DompetColors.NavyDark),
                ),
            )
            val pathEmasBawah = Path().apply {
                moveTo(0f, h * 0.18f)
                quadraticTo(w * 0.55f, h * 0.52f, w, 0f)
            }
            drawPath(
                path = pathEmasBawah,
                brush = Brush.horizontalGradient(
                    colors = listOf(DompetColors.GoldDark, DompetColors.GoldBright, DompetColors.GoldPrimary),
                ),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        Image(
            painter = painterResource(id = R.drawable.ornament_batik_corner_br),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(130.dp)
                .alpha(0.55f),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Baris ID | EN & ikon bantuan (?)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.clickable { bahasaInggris = !bahasaInggris },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ID",
                        color = if (!bahasaInggris) DompetColors.GoldBright else DompetColors.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = " | ",
                        color = DompetColors.White.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                    )
                    Text(
                        text = "EN",
                        color = if (bahasaInggris) DompetColors.GoldBright else DompetColors.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                IconButton(
                    onClick = { tampilDialogBantuan = true },
                    modifier = Modifier
                        .size(28.dp)
                        .border(1.dp, DompetColors.White.copy(alpha = 0.55f), CircleShape),
                ) {
                    Text(
                        text = "?",
                        color = DompetColors.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            DompetKuBrandLogo(
                ukuranIkon = 48.dp,
                ukuranTeks = 28.sp,
                modeGelap = true,
            )

            Spacer(modifier = Modifier.height(22.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (bahasaInggris) "Sign In & Manage Your Finance" else "Masuk & Kelola Keuanganmu",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = DompetColors.White,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (bahasaInggris) {
                        "Safe & real-time digital banking access"
                    } else {
                        "Akses perbankan digital yang aman & real-time"
                    },
                    fontSize = 13.sp,
                    color = DompetColors.White.copy(alpha = 0.78f),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Kartu putih form Login mengambang
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(22.dp), spotColor = DompetColors.NavyDark.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(22.dp),
                color = DompetColors.White,
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                    DompetFormInput(
                        label = if (bahasaInggris) "Email Address" else "Alamat Email",
                        value = email,
                        onValueChange = { email = it },
                        placeholder = "contoh@email.com",
                        leadingIcon = Icons.Outlined.Email,
                        keyboardType = KeyboardType.Email,
                        errorText = fieldErrors["email"],
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    DompetFormInput(
                        label = "Password",
                        value = password,
                        onValueChange = { password = it },
                        placeholder = if (bahasaInggris) "Enter password" else "Masukkan password",
                        leadingIcon = Icons.Outlined.Lock,
                        isPassword = true,
                        errorText = fieldErrors["password"],
                    )

                    if (!pesanError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = pesanError!!,
                            color = DompetColors.RedError,
                            fontSize = 13.sp,
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    DompetPrimaryButton(
                        text = if (bahasaInggris) "Sign In Now" else "Masuk Sekarang",
                        loading = loading,
                        onClick = {
                            loading = true
                            pesanError = null
                            fieldErrors = emptyMap()
                            scope.launch {
                                when (val hasil = repository.login(email, password)) {
                                    is ApiResult.Sukses -> onLoginSukses()
                                    is ApiResult.Gagal -> {
                                        pesanError = hasil.pesan
                                        fieldErrors = hasil.fieldErrors
                                    }
                                    ApiResult.SesiHabis -> pesanError = "Email atau password salah"
                                }
                                loading = false
                            }
                        },
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { tampilDialogBiometrik = true }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = "Biometrik",
                            tint = DompetColors.NavyPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (bahasaInggris) "Sign in with Biometric" else "Masuk dengan Biometrik",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DompetColors.BlackText,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = buildAnnotatedString {
                    append(if (bahasaInggris) "Forgot Password? " else "Lupa Password? ")
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline,
                            color = DompetColors.NavyPrimary,
                        ),
                    ) {
                        append(if (bahasaInggris) "Send Link to Email" else "Kirim Link ke Email")
                    }
                },
                fontSize = 13.sp,
                color = DompetColors.BlackText,
                modifier = Modifier.clickable(onClick = onKeLupaPassword),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (bahasaInggris) "Create New Account" else "Buat Akun Baru",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = DompetColors.NavyPrimary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable(onClick = onKeSignUp),
            )

            Spacer(modifier = Modifier.weight(1f, fill = true))
            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "Simpel, Aman, & Real-Time",
                fontSize = 12.sp,
                color = DompetColors.White.copy(alpha = 0.85f),
            )
        }
    }

    if (tampilDialogBantuan) {
        AlertDialog(
            onDismissRequest = { tampilDialogBantuan = false },
            containerColor = DompetColors.White,
            title = { Text("Keamanan DompetKu", fontWeight = FontWeight.Bold, color = DompetColors.BlackText) },
            text = {
                Text(
                    "Sesi login dilindungi token JWT & Android Keystore, serta setiap transfer diverifikasi PIN 6-digit dan hash BCrypt.",
                    fontSize = 13.sp,
                    color = DompetColors.GreyText,
                )
            },
            confirmButton = {
                TextButton(onClick = { tampilDialogBantuan = false }) {
                    Text("Mengerti", color = DompetColors.GoldDark, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    if (tampilDialogBiometrik) {
        AlertDialog(
            onDismissRequest = { tampilDialogBiometrik = false },
            containerColor = DompetColors.White,
            title = { Text("Masuk dengan Biometrik", fontWeight = FontWeight.Bold, color = DompetColors.BlackText) },
            text = {
                Text(
                    "Masuk dengan sidik jari akan aktif di pembaruan berikutnya setelah Anda mendaftarkan biometrik perangkat. Untuk saat ini silakan masuk memakai email dan password.",
                    fontSize = 13.sp,
                    color = DompetColors.GreyText,
                )
            },
            confirmButton = {
                TextButton(onClick = { tampilDialogBiometrik = false }) {
                    Text("OK", color = DompetColors.GoldDark, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }
}
