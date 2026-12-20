package com.udin.dompetdigital.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.remote.RiwayatTransaksiResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.DompetFormInput
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.theme.DompetColors

/**
 * Layar pemilihan penerima transfer ala TransferPage Bank Sha.
 * Pengguna bisa mengetik email tujuan langsung atau memilih dari daftar "Penerima Terbaru".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferTargetScreen(
    repository: DompetRepository,
    emailAwal: String?,
    onKembali: () -> Unit,
    onLanjutNominal: (String) -> Unit,
    onSesiHabis: () -> Unit,
) {
    var emailPenerima by remember { mutableStateOf(emailAwal.orEmpty()) }
    var errorEmail by remember { mutableStateOf<String?>(null) }
    var kontakTerbaru by remember { mutableStateOf<List<RiwayatTransaksiResponse>>(emptyList()) }

    LaunchedEffect(Unit) {
        when (val hasil = repository.ambilRiwayat(page = 0, size = 15)) {
            is ApiResult.Sukses -> {
                kontakTerbaru = hasil.data.data
                    .filter { it.arah.equals("KELUAR", ignoreCase = true) }
                    .distinctBy { it.emailPenerima }
            }
            ApiResult.SesiHabis -> onSesiHabis()
            is ApiResult.Gagal -> Unit
        }
    }

    Scaffold(
        containerColor = DompetColors.LightBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Transfer",
                        fontWeight = FontWeight.SemiBold,
                        color = DompetColors.BlackText,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            tint = DompetColors.BlackText,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DompetColors.LightBackground),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Text(
                text = "Tujuan Transfer",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = DompetColors.BlackText,
            )
            Spacer(modifier = Modifier.height(12.dp))

            DompetFormInput(
                label = "Email Penerima",
                value = emailPenerima,
                onValueChange = {
                    emailPenerima = it
                    errorEmail = null
                },
                placeholder = "budi@example.com",
                keyboardType = KeyboardType.Email,
                errorText = errorEmail,
            )

            Spacer(modifier = Modifier.height(20.dp))

            DompetPrimaryButton(
                text = "Lanjut Isi Nominal",
                onClick = {
                    val bersih = emailPenerima.trim()
                    if (bersih.isBlank() || !bersih.contains("@")) {
                        errorEmail = "Masukkan alamat email penerima yang valid"
                    } else {
                        onLanjutNominal(bersih)
                    }
                },
            )

            Spacer(modifier = Modifier.height(28.dp))

            if (kontakTerbaru.isNotEmpty()) {
                Text(
                    text = "Penerima Terbaru",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DompetColors.BlackText,
                )
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(kontakTerbaru, key = { it.emailPenerima }) { kontak ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLanjutNominal(kontak.emailPenerima) },
                            shape = RoundedCornerShape(18.dp),
                            color = DompetColors.White,
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(DompetColors.PurplePrimary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = kontak.namaPenerima.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                        color = DompetColors.PurplePrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = kontak.namaPenerima,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DompetColors.BlackText,
                                    )
                                    Text(
                                        text = kontak.emailPenerima,
                                        fontSize = 13.sp,
                                        color = DompetColors.GreyText,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
