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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.udin.dompetdigital.data.remote.TopUpOrderResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.RupiahFormatter
import kotlinx.coroutines.launch
import java.math.BigDecimal

private val pilihanNominalCepat = listOf(
    "50000" to "50 rb",
    "100000" to "100 rb",
    "250000" to "250 rb",
    "500000" to "500 rb",
)

/**
 * Layar input nominal Top Up melalui Midtrans Snap Payment Gateway.
 * Setelah user menekan "Bayar via Midtrans", aplikasi membuat order PENDING di backend
 * lalu membuka layar checkout Midtrans. Juga menampilkan order PENDING terakhir agar bisa dilanjutkan.
 */
@Composable
fun TopUpScreen(
    repository: DompetRepository,
    onKembali: () -> Unit,
    onOrderDibuat: (order: TopUpOrderResponse, bukaOtomatis: Boolean) -> Unit,
    onSesiHabis: () -> Unit,
) {
    var digitNominal by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    var orderPending by remember { mutableStateOf<List<TopUpOrderResponse>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        when (val hasil = repository.daftarOrderTopUp(page = 0, size = 5)) {
            is ApiResult.Sukses -> {
                orderPending = hasil.data.data.filter { it.status.equals("PENDING", ignoreCase = true) }
            }
            ApiResult.SesiHabis -> onSesiHabis()
            is ApiResult.Gagal -> Unit
        }
    }

    fun tambahDigit(digit: String) {
        pesanError = null
        if (digitNominal.length >= 8) return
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
            .padding(horizontal = 28.dp, vertical = 24.dp),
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
                text = "Top Up Saldo",
                color = DompetColors.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.size(48.dp))
        }

        Text(
            text = "Pembayaran via Midtrans (Rp 10.000 - Rp 10.000.000)",
            color = DompetColors.GreyText,
            fontSize = 12.sp,
        )

        Spacer(modifier = Modifier.height(22.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Rp ",
                color = DompetColors.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = RupiahFormatter.formatInputKeypad(digitNominal),
                color = DompetColors.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = DompetColors.GreyText.copy(alpha = 0.35f))
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            pilihanNominalCepat.forEach { (nilai, label) ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            pesanError = null
                            digitNominal = nilai
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (digitNominal == nilai) DompetColors.PurplePrimary else DompetColors.NumberButtonDark,
                ) {
                    Text(
                        text = label,
                        color = DompetColors.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                }
            }
        }

        if (!pesanError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = pesanError!!,
                color = DompetColors.RedError,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        val barisKeypad = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
        )
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            barisKeypad.forEach { baris ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    baris.forEach { angka ->
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(DompetColors.NumberButtonDark)
                                .clickable { tambahDigit(angka) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = angka,
                                color = DompetColors.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(modifier = Modifier.size(62.dp))
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(DompetColors.NumberButtonDark)
                        .clickable { tambahDigit("0") },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "0",
                        color = DompetColors.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(DompetColors.NumberButtonDark)
                        .clickable { hapusDigit() },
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

        Spacer(modifier = Modifier.height(26.dp))

        DompetPrimaryButton(
            text = "Bayar via Midtrans",
            loading = loading,
            onClick = {
                val nominal = digitNominal.toBigDecimalOrNull() ?: BigDecimal.ZERO
                if (nominal.compareTo(BigDecimal("10000")) < 0) {
                    pesanError = "Minimal top up adalah Rp 10.000"
                    return@DompetPrimaryButton
                }
                if (nominal.compareTo(BigDecimal("10000000")) > 0) {
                    pesanError = "Maksimal top up per transaksi adalah Rp 10.000.000"
                    return@DompetPrimaryButton
                }
                loading = true
                pesanError = null
                scope.launch {
                    when (val hasil = repository.buatOrderTopUp(jumlah = nominal, catatan = "Top Up via Midtrans")) {
                        is ApiResult.Sukses -> onOrderDibuat(hasil.data, true)
                        is ApiResult.Gagal -> pesanError = hasil.pesan
                        ApiResult.SesiHabis -> onSesiHabis()
                    }
                    loading = false
                }
            },
        )

        if (orderPending.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Pembayaran Belum Selesai",
                color = DompetColors.GreyText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                orderPending.forEach { order ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOrderDibuat(order, false) },
                        shape = RoundedCornerShape(14.dp),
                        color = DompetColors.NumberButtonDark,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = RupiahFormatter.format(order.jumlah),
                                    color = DompetColors.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = order.orderId,
                                    color = DompetColors.GreyText,
                                    fontSize = 11.sp,
                                )
                            }
                            Text(
                                text = "Cek / Lanjutkan",
                                color = DompetColors.BlueAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}
