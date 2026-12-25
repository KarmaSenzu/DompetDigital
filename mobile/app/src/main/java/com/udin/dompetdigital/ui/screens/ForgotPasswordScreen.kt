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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.DompetFormInput
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.components.LuxuryGoldSideOrnament
import com.udin.dompetdigital.ui.theme.DompetColors
import kotlinx.coroutines.launch

/**
 * Layar Lupa Password -> memanggil POST /api/auth/lupa-password untuk mengirim link reset ke email user.
 */
@Composable
fun ForgotPasswordScreen(
    repository: DompetRepository,
    onKembali: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var pesanSukses by remember { mutableStateOf<String?>(null) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    var fieldErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DompetColors.LightBackground),
    ) {
        LuxuryGoldSideOrnament(opasitas = 0.14f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onKembali) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = DompetColors.BlackText,
                )
            }
            Text(
                text = "Lupa Password",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = DompetColors.BlackText,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Masukkan alamat email akunmu. Kami akan mengirimkan link verifikasi untuk membuat password baru.",
            fontSize = 14.sp,
            color = DompetColors.GreyText,
        )

        Spacer(modifier = Modifier.height(22.dp))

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
                    placeholder = "contoh@gmail.com",
                    leadingIcon = Icons.Outlined.Email,
                    keyboardType = KeyboardType.Email,
                    errorText = fieldErrors["email"],
                )

                if (!pesanError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = pesanError!!, color = DompetColors.RedError, fontSize = 13.sp)
                }

                if (!pesanSukses.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DompetColors.GreenSuccess.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = pesanSukses!!,
                            color = DompetColors.GreenSuccess,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                DompetPrimaryButton(
                    text = "Kirim Link Verifikasi",
                    loading = loading,
                    onClick = {
                        loading = true
                        pesanError = null
                        pesanSukses = null
                        fieldErrors = emptyMap()
                        scope.launch {
                            when (val hasil = repository.lupaPassword(email)) {
                                is ApiResult.Sukses -> pesanSukses = hasil.data.pesan
                                is ApiResult.Gagal -> {
                                    pesanError = hasil.pesan
                                    fieldErrors = hasil.fieldErrors
                                }
                                ApiResult.SesiHabis -> Unit
                            }
                            loading = false
                        }
                    },
                )
            }
        }
        }
    }
}
