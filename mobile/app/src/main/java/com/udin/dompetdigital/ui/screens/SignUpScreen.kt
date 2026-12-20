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
 * Layar Daftar Akun ala SignUpPage Bank Sha -> memanggil POST /api/auth/register lalu otomatis login.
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DompetColors.LightBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 40.dp),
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

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Mulai Bersama Kami\nMengelola Keuangan",
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = DompetColors.BlackText,
            lineHeight = 30.sp,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = DompetColors.White,
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                DompetFormInput(
                    label = "Nama Lengkap",
                    value = nama,
                    onValueChange = { nama = it },
                    placeholder = "Masukkan nama lengkap",
                    errorText = fieldErrors["nama"],
                )

                Spacer(modifier = Modifier.height(16.dp))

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
                    label = "Password (minimal 8 karakter)",
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Minimal 8 karakter",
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
                    text = "Daftar Sekarang",
                    loading = loading,
                    onClick = {
                        loading = true
                        pesanError = null
                        fieldErrors = emptyMap()
                        scope.launch {
                            when (val daftar = repository.register(nama, email, password)) {
                                is ApiResult.Sukses -> {
                                    // Langsung login setelah register sukses agar user langsung masuk ke Home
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

        Spacer(modifier = Modifier.height(20.dp))

        DompetTextButton(
            text = "Sudah Punya Akun? Masuk",
            onClick = onKeSignIn,
        )
    }
}
