package com.udin.dompetdigital.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.remote.RiwayatTransaksiResponse
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.RupiahFormatter
import java.math.BigDecimal

/**
 * Tombol utama berbentuk pill ungu (#5142E6) mengacu ke CustomFilledButton di Bank Sha.
 */
@Composable
fun DompetPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(56.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DompetColors.PurplePrimary,
            contentColor = DompetColors.White,
            disabledContainerColor = DompetColors.PurplePrimary.copy(alpha = 0.5f),
            disabledContentColor = DompetColors.White.copy(alpha = 0.8f),
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = DompetColors.White,
                strokeWidth = 2.dp,
            )
        } else {
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Tombol teks sekunder berwarna abu-abu ala CustomTextButton di Bank Sha.
 */
@Composable
fun DompetTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            color = DompetColors.GreyText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Input form bergaya CustomFormField Bank Sha: label tegas di atas + border biru saat fokus + pesan error API.
 */
@Composable
fun DompetFormInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    errorText: String? = null,
) {
    var tampilkanPassword by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = DompetColors.BlackText,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(text = placeholder, color = DompetColors.GreyText, fontSize = 14.sp)
            },
            singleLine = true,
            isError = !errorText.isNullOrBlank(),
            visualTransformation = if (isPassword && !tampilkanPassword) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            trailingIcon = if (isPassword) {
                {
                    IconButton(onClick = { tampilkanPassword = !tampilkanPassword }) {
                        Icon(
                            imageVector = if (tampilkanPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Ubah visibilitas password",
                            tint = DompetColors.GreyText,
                        )
                    }
                }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DompetColors.BorderFocus,
                unfocusedBorderColor = DompetColors.BorderSubtle,
                errorBorderColor = DompetColors.RedError,
                focusedContainerColor = DompetColors.White,
                unfocusedContainerColor = DompetColors.White,
                focusedTextColor = DompetColors.BlackText,
                unfocusedTextColor = DompetColors.BlackText,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                color = DompetColors.RedError,
                fontSize = 12.sp,
            )
        }
    }
}

/**
 * Kartu Wallet utama ala buildWalletCard() Bank Sha: gradient biru-ungu dengan ornamen lingkaran,
 * nama pemilik, nomor rekening unik (dengan tombol salin), dan saldo BigDecimal.
 */
@Composable
fun BankShaWalletCard(
    nama: String,
    nomorRekening: String,
    saldo: BigDecimal,
    onSalinRekening: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val tampilanRekening = if (nomorRekening.isBlank()) {
        "----------"
    } else {
        nomorRekening.chunked(4).joinToString("  ")
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF4B3FE4),
                        Color(0xFF28209C),
                        Color(0xFF171357),
                    ),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = DompetColors.BlueAccent.copy(alpha = 0.28f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.92f, size.height * 0.15f),
            )
            drawCircle(
                color = Color(0xFF8175FF).copy(alpha = 0.22f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.72f, size.height * 0.98f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = nama,
                    color = DompetColors.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "DOMPET",
                    color = DompetColors.BlueAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                )
            }

            Column {
                Text(
                    text = "Nomor Rekening",
                    color = DompetColors.White.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = nomorRekening.isNotBlank()) {
                        clipboard.setText(AnnotatedString(nomorRekening))
                        onSalinRekening?.invoke()
                    },
                ) {
                    Text(
                        text = tampilanRekening,
                        color = DompetColors.White.copy(alpha = 0.95f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.8.sp,
                    )
                    if (nomorRekening.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin nomor rekening",
                            tint = DompetColors.BlueAccent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Column {
                Text(
                    text = "Saldo",
                    color = DompetColors.White.copy(alpha = 0.75f),
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = RupiahFormatter.format(saldo),
                    color = DompetColors.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/**
 * Tombol layanan cepat berbingkai putih ala HomeServiceItem di Bank Sha.
 */
@Composable
fun QuickServiceButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    aktif: Boolean = true,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clickable(enabled = aktif, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (aktif) DompetColors.White else DompetColors.White.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (aktif) DompetColors.BlackText else DompetColors.GreyText,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (aktif) DompetColors.BlackText else DompetColors.GreyText,
        )
    }
}

/**
 * Baris riwayat transaksi ala HomeLatestTransactionItem di Bank Sha.
 * Mendukung TOPUP maupun TRANSFER dengan nomor rekening (tanpa mengekspos email).
 */
@Composable
fun TransactionItemRow(
    item: RiwayatTransaksiResponse,
    modifier: Modifier = Modifier,
) {
    val adalahTopUp = item.jenis.equals("TOPUP", ignoreCase = true)
    val adalahMasuk = adalahTopUp || item.arah.equals("MASUK", ignoreCase = true)
    val warnaStatus = if (adalahMasuk) DompetColors.GreenSuccess else DompetColors.RedError
    val judul = when {
        adalahTopUp -> "Top Up Saldo"
        adalahMasuk -> item.namaPengirim ?: "Transfer Masuk"
        else -> item.namaPenerima
    }
    val keterangan = when {
        !item.catatan.isNullOrBlank() -> item.catatan
        adalahTopUp -> "Rek. ${item.nomorRekeningPenerima}"
        adalahMasuk -> "Dari Rek. ${item.nomorRekeningPengirim.orEmpty()}"
        else -> "Ke Rek. ${item.nomorRekeningPenerima}"
    }
    val tanggalRingkas = item.dibuatPada.take(10)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(warnaStatus.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when {
                    adalahTopUp -> Icons.Rounded.AccountBalanceWallet
                    adalahMasuk -> Icons.Rounded.ArrowDownward
                    else -> Icons.Rounded.ArrowUpward
                },
                contentDescription = item.arah,
                tint = warnaStatus,
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = judul,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = DompetColors.BlackText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$tanggalRingkas • $keterangan",
                fontSize = 12.sp,
                color = DompetColors.GreyText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = "${if (adalahMasuk) "+" else "-"} ${RupiahFormatter.format(item.jumlah)}",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = warnaStatus,
        )
    }
}
