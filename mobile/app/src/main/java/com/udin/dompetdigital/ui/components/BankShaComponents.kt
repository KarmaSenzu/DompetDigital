package com.udin.dompetdigital.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.R
import com.udin.dompetdigital.data.remote.RiwayatTransaksiResponse
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.RupiahFormatter
import java.math.BigDecimal

/**
 * Logo resmi DompetKu: ikon dompet ornamen emas + kata "DompetKu" (Dompet putih / navy + Ku emas).
 */
@Composable
fun DompetKuBrandLogo(
    modifier: Modifier = Modifier,
    ukuranIkon: Dp = 44.dp,
    ukuranTeks: TextUnit = 26.sp,
    modeGelap: Boolean = true,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_dompetku_gold),
            contentDescription = "Logo DompetKu",
            modifier = Modifier.size(ukuranIkon),
            contentScale = ContentScale.Fit,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = if (modeGelap) DompetColors.White else DompetColors.NavyPrimary,
                        fontWeight = FontWeight.Bold,
                    ),
                ) {
                    append("Dompet")
                }
                withStyle(
                    SpanStyle(
                        color = DompetColors.GoldBright,
                        fontWeight = FontWeight.Bold,
                    ),
                ) {
                    append("Ku")
                }
            },
            fontSize = ukuranTeks,
            letterSpacing = (-0.3).sp,
        )
    }
}

/**
 * Tombol utama emas mewah (#DAB046) berbentuk pill dengan teks putih tegas,
 * sesuai mockup tombol "Masuk Sekarang" pada DompetKu.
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
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DompetColors.GoldPrimary,
            contentColor = DompetColors.White,
            disabledContainerColor = DompetColors.GoldPrimary.copy(alpha = 0.5f),
            disabledContentColor = DompetColors.White.copy(alpha = 0.85f),
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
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
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Tombol teks sekunder berwarna navy/abu-abu.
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
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Input form rapi dengan dukungan ikon di kiri (email, kunci, dll), border emas saat fokus, dan pesan error API.
 */
@Composable
fun DompetFormInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    errorText: String? = null,
) {
    var tampilkanPassword by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = DompetColors.BlackText,
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(text = placeholder, color = DompetColors.GreyText, fontSize = 14.sp)
            },
            singleLine = true,
            isError = !errorText.isNullOrBlank(),
            leadingIcon = if (leadingIcon != null) {
                {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = DompetColors.GreyText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                null
            },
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
                focusedBorderColor = DompetColors.GoldPrimary,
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
 * Header lengkung Navy + pita garis Emas + ornamen batik emas di sudut kiri atas,
 * sesuai persis dengan desain Beranda & Login DompetKu.
 */
@Composable
fun DompetNavyCurvedHeader(
    modifier: Modifier = Modifier,
    tinggi: Dp = 260.dp,
    tampilkanBatikKiriAtas: Boolean = true,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(tinggi),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val pathNavy = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.72f)
                quadraticTo(w * 0.52f, h * 0.90f, 0f, h * 0.98f)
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
                quadraticTo(w * 0.52f, h * 0.90f, w, h * 0.72f)
            }
            drawPath(
                path = pathEmas,
                brush = Brush.horizontalGradient(
                    colors = listOf(DompetColors.GoldDark, DompetColors.GoldBright, DompetColors.GoldPrimary),
                ),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        if (tampilkanBatikKiriAtas) {
            Image(
                painter = painterResource(id = R.drawable.ornament_batik_corner_tl),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(165.dp)
                    .alpha(0.55f),
            )
        }
    }
}

/**
 * Kartu Wallet DompetKu Navy-Gold dengan ornamen ukiran emas di sisi kanan,
 * pinggiran tipis emas, label DOMPETKU + ikon contactless, salin Nomor Rekening,
 * dan tombol mata untuk menyembunyikan/menampilkan saldo.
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
    var sembunyikanSaldo by remember { mutableStateOf(false) }

    val tampilanRekening = if (nomorRekening.isBlank()) {
        "----------"
    } else {
        nomorRekening.chunked(4).joinToString("  ")
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(214.dp)
            .shadow(14.dp, RoundedCornerShape(24.dp), spotColor = DompetColors.NavyDark.copy(alpha = 0.45f))
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        DompetColors.GoldBright.copy(alpha = 0.78f),
                        DompetColors.GoldDark.copy(alpha = 0.45f),
                        DompetColors.GoldBright.copy(alpha = 0.70f),
                    ),
                ),
                shape = RoundedCornerShape(24.dp),
            )
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0A1D42),
                        Color(0xFF143166),
                        Color(0xFF0D2149),
                    ),
                ),
            ),
    ) {
        Image(
            painter = painterResource(id = R.drawable.ornament_gold_luxury),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.56f)
                .fillMaxHeight()
                .alpha(0.24f),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = DompetColors.GoldBright.copy(alpha = 0.10f),
                radius = size.minDimension * 0.48f,
                center = Offset(size.width * 0.90f, size.height * 0.16f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 22.dp),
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
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "DOMPETKU",
                        color = DompetColors.GoldBright,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = null,
                        tint = DompetColors.GoldBright,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(90f),
                    )
                }
            }

            Column {
                Text(
                    text = "Nomor Rekening",
                    color = DompetColors.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = nomorRekening.isNotBlank()) {
                        clipboard.setText(AnnotatedString(nomorRekening))
                        onSalinRekening?.invoke()
                    },
                ) {
                    Text(
                        text = tampilanRekening,
                        color = DompetColors.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp,
                    )
                    if (nomorRekening.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin nomor rekening",
                            tint = DompetColors.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            Column {
                Text(
                    text = "Saldo",
                    color = DompetColors.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (sembunyikanSaldo) "Rp •••••••" else RupiahFormatter.format(saldo),
                        color = DompetColors.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    IconButton(
                        onClick = { sembunyikanSaldo = !sembunyikanSaldo },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = if (sembunyikanSaldo) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (sembunyikanSaldo) "Tampilkan saldo" else "Sembunyikan saldo",
                            tint = DompetColors.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tombol layanan cepat berbingkai putih elegan dengan ikon warna navy tua.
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
        Surface(
            modifier = Modifier.size(66.dp),
            shape = RoundedCornerShape(18.dp),
            color = if (aktif) DompetColors.White else DompetColors.White.copy(alpha = 0.6f),
            shadowElevation = if (aktif) 4.dp else 0.dp,
            border = BorderStroke(0.8.dp, DompetColors.BorderSubtle),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (aktif) DompetColors.NavyPrimary else DompetColors.GreyText,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (aktif) DompetColors.BlackText else DompetColors.GreyText,
        )
    }
}

/**
 * Baris riwayat transaksi ala HomeLatestTransactionItem dengan nomor rekening (tanpa mengekspos email).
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
                fontWeight = FontWeight.SemiBold,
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

/**
 * Lapisan dekorasi ornamen batik emas transparan di sisi kiri/kanan latar terang.
 */
@Composable
fun LuxuryGoldSideOrnament(
    modifier: Modifier = Modifier,
    opasitas: Float = 0.14f,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.ornament_batik_corner_tl),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(160.dp)
                .alpha(opasitas),
        )
        Image(
            painter = painterResource(id = R.drawable.ornament_batik_corner_br),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(170.dp)
                .alpha(opasitas),
        )
    }
}

/**
 * Badge logo visual bank/QRIS yang rapi ala aplikasi e-wallet Indonesia (QRIS, BNI, Mandiri, CIMB, BAG).
 */
@Composable
fun BankChannelLogoBadge(
    channel: String,
    modifier: Modifier = Modifier,
) {
    val kode = channel.trim().lowercase()
    when (kode) {
        "qris" -> {
            Surface(
                modifier = modifier.size(width = 56.dp, height = 36.dp),
                shape = RoundedCornerShape(10.dp),
                color = DompetColors.White,
                border = BorderStroke(1.dp, DompetColors.BorderSubtle),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = "QRIS",
                        tint = Color(0xFFE11D48),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "QRIS",
                        color = DompetColors.BlackText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
        "bni" -> {
            BankBadgeKotak(
                teks = "BNI",
                warnaBg = Color(0xFF005E6A),
                warnaAksen = Color(0xFFF15A23),
                modifier = modifier,
            )
        }
        "mandiri" -> {
            BankBadgeKotak(
                teks = "mandiri",
                warnaBg = Color(0xFF003D79),
                warnaAksen = Color(0xFFFFB700),
                ukuranTeks = 10.sp,
                modifier = modifier,
            )
        }
        "cimb" -> {
            BankBadgeKotak(
                teks = "CIMB",
                warnaBg = Color(0xFF790008),
                warnaAksen = Color(0xFFFFFFFF),
                modifier = modifier,
            )
        }
        "bag" -> {
            BankBadgeKotak(
                teks = "BAG",
                warnaBg = Color(0xFF1B4D89),
                warnaAksen = Color(0xFF38BDF8),
                modifier = modifier,
            )
        }
        else -> {
            BankBadgeKotak(
                teks = kode.uppercase().take(5),
                warnaBg = DompetColors.NavyPrimary,
                warnaAksen = DompetColors.GoldBright,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun BankBadgeKotak(
    teks: String,
    warnaBg: Color,
    warnaAksen: Color,
    ukuranTeks: TextUnit = 12.sp,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(width = 56.dp, height = 36.dp),
        shape = RoundedCornerShape(10.dp),
        color = warnaBg,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .width(18.dp)
                    .height(5.dp)
                    .background(warnaAksen),
            )
            Text(
                text = teks,
                color = DompetColors.White,
                fontSize = ukuranTeks,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}
