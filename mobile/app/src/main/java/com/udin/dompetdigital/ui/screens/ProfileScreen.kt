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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.remote.UserResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.LuxuryGoldSideOrnament
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.RupiahFormatter
import kotlinx.coroutines.launch

/**
 * Layar profil pengguna ala ProfilePage Bank Sha.
 * Menampilkan nomor rekening, saldo, atur PIN pertama kali, serta tombol kirim link verifikasi email
 * untuk ganti PIN maupun ganti password.
 */
@Composable
fun ProfileScreen(
    repository: DompetRepository,
    profil: UserResponse?,
    onKeAturPin: () -> Unit,
    onSesiHabis: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var loadingAksi by remember { mutableStateOf(false) }
    var pesanInfo by remember { mutableStateOf<String?>(null) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Box(modifier = modifier.fillMaxSize()) {
        LuxuryGoldSideOrnament(opasitas = 0.12f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
        Text(
            text = "Profil Saya",
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = DompetColors.BlackText,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = DompetColors.White,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val inisial = profil?.nama?.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(DompetColors.PurplePrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = inisial,
                        color = DompetColors.White,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = profil?.nama ?: "-",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = DompetColors.BlackText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = profil?.email ?: "-",
                    fontSize = 13.sp,
                    color = DompetColors.GreyText,
                )

                Spacer(modifier = Modifier.height(22.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = DompetColors.BlueAccent,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("Nomor Rekening", fontSize = 12.sp, color = DompetColors.GreyText)
                            Text(
                                text = profil?.nomorRekening ?: "-",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DompetColors.BlackText,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = DompetColors.PurplePrimary,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("Saldo Saat Ini", fontSize = 12.sp, color = DompetColors.GreyText)
                            Text(
                                text = profil?.let { RupiahFormatter.format(it.saldo) } ?: "-",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = DompetColors.BlackText,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = DompetColors.BorderSubtle)
                Spacer(modifier = Modifier.height(12.dp))

                if (profil?.sudahAturPin == false) {
                    MenuProfilItem(
                        icon = Icons.Rounded.Pin,
                        judul = "Atur PIN Transaksi 6-Digit",
                        subjudul = "Wajib sebelum melakukan transfer",
                        onClick = onKeAturPin,
                    )
                } else {
                    MenuProfilItem(
                        icon = Icons.Rounded.Pin,
                        judul = "Ganti PIN Transaksi",
                        subjudul = "Kirim link verifikasi ke email",
                        onClick = {
                            if (loadingAksi) return@MenuProfilItem
                            loadingAksi = true
                            pesanInfo = null
                            pesanError = null
                            scope.launch {
                                when (val hasil = repository.mintaGantiPin()) {
                                    is ApiResult.Sukses -> pesanInfo = hasil.data.pesan
                                    is ApiResult.Gagal -> pesanError = hasil.pesan
                                    ApiResult.SesiHabis -> onSesiHabis()
                                }
                                loadingAksi = false
                            }
                        },
                    )
                }

                MenuProfilItem(
                    icon = Icons.Rounded.Password,
                    judul = "Ganti Password Akun",
                    subjudul = "Kirim link verifikasi ke email",
                    onClick = {
                        if (loadingAksi) return@MenuProfilItem
                        loadingAksi = true
                        pesanInfo = null
                        pesanError = null
                        scope.launch {
                            when (val hasil = repository.mintaGantiPassword()) {
                                is ApiResult.Sukses -> pesanInfo = hasil.data.pesan
                                is ApiResult.Gagal -> pesanError = hasil.pesan
                                ApiResult.SesiHabis -> onSesiHabis()
                            }
                            loadingAksi = false
                        }
                    },
                )

                if (loadingAksi) {
                    Spacer(modifier = Modifier.height(10.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = DompetColors.PurplePrimary,
                        strokeWidth = 2.dp,
                    )
                }

                if (!pesanInfo.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DompetColors.GreenSuccess.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = pesanInfo!!,
                            color = DompetColors.GreenSuccess,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                if (!pesanError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DompetColors.RedError.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = pesanError!!,
                            color = DompetColors.RedError,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DompetColors.RedError.copy(alpha = 0.12f),
                        contentColor = DompetColors.RedError,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Keluar Akun", fontWeight = FontWeight.SemiBold)
                }
            }
        }
        }
    }
}

@Composable
private fun MenuProfilItem(
    icon: ImageVector,
    judul: String,
    subjudul: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = DompetColors.PurplePrimary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = judul,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = DompetColors.BlackText,
            )
            Text(
                text = subjudul,
                fontSize = 11.sp,
                color = DompetColors.GreyText,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = DompetColors.GreyText,
        )
    }
}
