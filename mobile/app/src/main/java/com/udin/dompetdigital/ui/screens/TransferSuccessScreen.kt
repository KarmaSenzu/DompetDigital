package com.udin.dompetdigital.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.remote.TransaksiResponse
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.RupiahFormatter

/**
 * Layar konfirmasi berhasil (untuk Transfer maupun Top Up) ala TransferSuccessPage Bank Sha.
 */
@Composable
fun TransferSuccessScreen(
    transaksi: TransaksiResponse,
    onKembaliBeranda: () -> Unit,
) {
    val adalahTopUp = transaksi.jenis.equals("TOPUP", ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DompetColors.LightBackground)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(DompetColors.GreenSuccess.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Berhasil",
                tint = DompetColors.GreenSuccess,
                modifier = Modifier.size(46.dp),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = if (adalahTopUp) "Top Up Berhasil!" else "Transfer Berhasil!",
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = DompetColors.BlackText,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (adalahTopUp) {
                "Saldo rekening Anda sudah bertambah\ndan tercatat di riwayat transaksi."
            } else {
                "Dana sudah terkirim secara aman\ndan tercatat di riwayat transaksimu."
            },
            fontSize = 14.sp,
            color = DompetColors.GreyText,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(28.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = DompetColors.White,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BarisDetail(
                    label = if (adalahTopUp) "Rekening Tujuan" else "Penerima",
                    nilai = "${transaksi.namaPenerima} (Rek. ${transaksi.nomorRekeningPenerima})",
                )
                BarisDetail("Nominal", RupiahFormatter.format(transaksi.jumlah))
                BarisDetail("Status", transaksi.status)
                if (!transaksi.catatan.isNullOrBlank()) {
                    BarisDetail("Catatan", transaksi.catatan)
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        DompetPrimaryButton(
            text = "Kembali ke Beranda",
            onClick = onKembaliBeranda,
            modifier = Modifier.fillMaxWidth(0.75f),
        )
    }
}

@Composable
private fun BarisDetail(label: String, nilai: String) {
    Column {
        Text(text = label, fontSize = 12.sp, color = DompetColors.GreyText)
        Text(
            text = nilai,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = DompetColors.BlackText,
        )
    }
}
