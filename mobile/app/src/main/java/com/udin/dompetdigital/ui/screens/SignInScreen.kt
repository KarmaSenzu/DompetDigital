package com.udin.dompetdigital.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.DompetFormInput
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.components.DompetTextButton
import com.udin.dompetdigital.ui.theme.DompetColors
import kotlinx.coroutines.launch

/**
 * Layar Login ala SignInPage Bank Sha -> memanggil POST /api/auth/login.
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
    var loading by remember { mutableStateOf(false) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    var fieldErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DompetColors.LightBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 48.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DompetColors.PurplePrimary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = DompetColors.White,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "DompetKu",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = DompetColors.BlackText,
            )
        }

        Spacer(modifier = Modifier.height(44.dp))

        Text(
            text = "Masuk &\nKelola Keuanganmu",
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = DompetColors.BlackText,
            lineHeight = 30.sp,
        )

        Spacer(modifier = Modifier.height(28.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = DompetColors.White,
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                DompetFormInput(
                    label = "Alamat Email",
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "contoh@email.com",
                    keyboardType = KeyboardType.Email,
                    errorText = fieldErrors["email"],
                )

                Spacer(modifier = Modifier.height(16.dp))

                DompetFormInput(
                    label = "Password",
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Masukkan password",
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

                Spacer(modifier = Modifier.height(26.dp))

                DompetPrimaryButton(
                    text = "Masuk Sekarang",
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
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        DompetTextButton(
            text = "Lupa Password? Kirim Link ke Email",
            onClick = onKeLupaPassword,
        )

        DompetTextButton(
            text = "Buat Akun Baru",
            onClick = onKeSignUp,
        )
    }
}
