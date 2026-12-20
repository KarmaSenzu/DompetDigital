package com.udin.dompetdigital.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.remote.UserResponse
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.RupiahFormatter

/**
 * Layar profil pengguna ala ProfilePage Bank Sha.
 * Menampilkan info akun dari GET /api/users/me dan tombol Logout (menghapus token dari Keystore).
 */
@Composable
fun ProfileScreen(
    profil: UserResponse?,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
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
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(DompetColors.PurplePrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = inisial,
                        color = DompetColors.White,
                        fontSize = 36.sp,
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

                Spacer(modifier = Modifier.height(24.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = DompetColors.GreenSuccess,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("ID Akun", fontSize = 12.sp, color = DompetColors.GreyText)
                            Text(
                                text = "#${profil?.id ?: "-"}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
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

                Spacer(modifier = Modifier.height(28.dp))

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
