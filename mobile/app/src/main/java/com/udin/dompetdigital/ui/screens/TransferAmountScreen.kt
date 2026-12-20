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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.remote.TransaksiResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.RupiahFormatter
import kotlinx.coroutines.launch
import java.math.BigDecimal

/**
 * Layar input nominal & catatan transfer dengan tema gelap (#020518) dan keypad angka bulat (#1A1D2E)
 * ala TransferAmountPage Bank Sha -> memanggil POST /api/transaksi/transfer.
 */
@Composable
fun TransferAmountScreen(
    repository: DompetRepository,
    emailPenerima: String,
    onKembali: () -> Unit,
    onTransferSukses: (TransaksiResponse) -> Unit,
    onSesiHabis: () -> Unit,
) {
    var digitNominal by remember { mutableStateOf("") }
    var catatan by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun tambahDigit(digit: String) {
        pesanError = null
        if (digitNominal.length >= 12) return
        if (digitNominal.isEmpty() && digit == "0") return
        digitNominal += digit
    }

    fun hapusDigit() {
        pesanError = null
        if (digitNominal.isNotEmpty()) {
            digitNominal = digitNominal.dropLast(1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DompetColors.DarkBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onKembali) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = DompetColors.White,
                )
            }
            Text(
                text = "Nominal Transfer",
                color = DompetColors.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.size(48.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Ke: $emailPenerima",
            color = DompetColors.GreyText,
            fontSize = 13.sp,
        )

        Spacer(modifier = Modifier.height(26.dp))

        // Tampilan nominal besar gaya Bank Sha
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Rp ",
                color = DompetColors.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = RupiahFormatter.formatInputKeypad(digitNominal),
                color = DompetColors.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = DompetColors.GreyText.copy(alpha = 0.35f))

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = catatan,
            onValueChange = { if (it.length <= 255) catatan = it },
            placeholder = {
                Text("Catatan (opsional)", color = DompetColors.GreyText, fontSize = 13.sp)
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DompetColors.BlueAccent,
                unfocusedBorderColor = DompetColors.NumberButtonDark,
                focusedContainerColor = DompetColors.NumberButtonDark,
                unfocusedContainerColor = DompetColors.NumberButtonDark,
                focusedTextColor = DompetColors.White,
                unfocusedTextColor = DompetColors.White,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        if (!pesanError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = pesanError!!,
                color = DompetColors.RedError,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Keypad angka 3x4 gaya Bank Sha
        val barisKeypad = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
        )
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            barisKeypad.forEach { baris ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    baris.forEach { angka ->
                        TombolKeypad(teks = angka, onClick = { tambahDigit(angka) })
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(modifier = Modifier.size(64.dp))
                TombolKeypad(teks = "0", onClick = { tambahDigit("0") })
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(DompetColors.NumberButtonDark)
                        .clickable(onClick = { hapusDigit() }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Hapus digit",
                        tint = DompetColors.White,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        DompetPrimaryButton(
            text = "Kirim Sekarang",
            loading = loading,
            onClick = {
                val nominal = digitNominal.toBigDecimalOrNull() ?: BigDecimal.ZERO
                if (nominal.compareTo(BigDecimal.ZERO) <= 0) {
                    pesanError = "Masukkan nominal transfer lebih dari Rp 0"
                    return@DompetPrimaryButton
                }
                loading = true
                pesanError = null
                scope.launch {
                    val hasil = repository.transfer(
                        emailPenerima = emailPenerima,
                        jumlah = nominal,
                        catatan = catatan.trim().ifBlank { null },
                    )
                    when (hasil) {
                        is ApiResult.Sukses -> onTransferSukses(hasil.data)
                        is ApiResult.Gagal -> pesanError = hasil.pesan
                        ApiResult.SesiHabis -> onSesiHabis()
                    }
                    loading = false
                }
            },
        )
    }
}

@Composable
private fun TombolKeypad(
    teks: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(DompetColors.NumberButtonDark)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = teks,
            color = DompetColors.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
