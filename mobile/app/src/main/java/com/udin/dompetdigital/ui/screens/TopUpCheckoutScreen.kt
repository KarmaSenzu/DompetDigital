package com.udin.dompetdigital.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.udin.dompetdigital.data.remote.TopUpOrderResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.BankChannelLogoBadge
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.components.DompetTextButton
import com.udin.dompetdigital.ui.components.LuxuryGoldSideOrnament
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.RupiahFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Layar Instruksi & Pemantauan Pembayaran Top Up iPaymu Direct Payment.
 * Menampilkan langsung di dalam aplikasi:
 * - Untuk Virtual Account (BNI/Mandiri/CIMB/BAG): Nomor VA beserta tombol Salin.
 * - Untuk QRIS: Gambar QR Code yang di-render langsung dari payload QRIS iPaymu.
 * Menyinkronkan status secara otomatis setiap 5 detik maupun lewat tombol Cek Status Pembayaran.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopUpCheckoutScreen(
    repository: DompetRepository,
    orderAwal: TopUpOrderResponse,
    onPembayaranBerhasil: (TopUpOrderResponse) -> Unit,
    onKembaliBeranda: () -> Unit,
    onKembali: () -> Unit,
    onSesiHabis: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var order by remember(orderAwal.orderId) { mutableStateOf(orderAwal) }
    var sudahBeritahuSukses by remember(orderAwal.orderId) {
        mutableStateOf(orderAwal.status.equals("BERHASIL", ignoreCase = true))
    }
    var loadingCek by remember { mutableStateOf(false) }
    var pesanError by remember { mutableStateOf<String?>(null) }

    fun prosesUpdateOrder(orderBaru: TopUpOrderResponse) {
        order = orderBaru
        if (orderBaru.status.equals("BERHASIL", ignoreCase = true) && !sudahBeritahuSukses) {
            sudahBeritahuSukses = true
            onPembayaranBerhasil(orderBaru)
        }
    }

    fun salinTeks(label: String, isi: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, isi))
        Toast.makeText(context, "$label disalin", Toast.LENGTH_SHORT).show()
    }

    fun cekStatusTerbaru(modeSunyi: Boolean = false) {
        if (loadingCek) return
        loadingCek = true
        if (!modeSunyi) pesanError = null
        scope.launch {
            when (val hasil = repository.cekStatusTopUp(order.orderId)) {
                is ApiResult.Sukses -> prosesUpdateOrder(hasil.data)
                is ApiResult.Gagal -> if (!modeSunyi) pesanError = hasil.pesan
                ApiResult.SesiHabis -> onSesiHabis()
            }
            loadingCek = false
        }
    }

    // Auto-polling tiap 5 detik selama masih PENDING agar status langsung berubah begitu disimulasikan di sandbox.ipaymu.com
    LaunchedEffect(order.orderId, order.status) {
        while (order.status.equals("PENDING", ignoreCase = true)) {
            delay(5000)
            if (order.status.equals("PENDING", ignoreCase = true)) {
                when (val hasil = repository.cekStatusTopUp(order.orderId)) {
                    is ApiResult.Sukses -> prosesUpdateOrder(hasil.data)
                    ApiResult.SesiHabis -> {
                        onSesiHabis()
                        break
                    }
                    is ApiResult.Gagal -> Unit
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, order.orderId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && order.status.equals("PENDING", ignoreCase = true)) {
                cekStatusTerbaru(modeSunyi = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val adalahBerhasil = order.status.equals("BERHASIL", ignoreCase = true)
    val adalahGagal = order.status.equals("GAGAL", ignoreCase = true)
    val adalahQris = order.channelPembayaran.equals("QRIS", ignoreCase = true)
            || order.metodePembayaran.orEmpty().contains("QRIS", ignoreCase = true)

    val warnaBadge = when {
        adalahBerhasil -> DompetColors.GreenSuccess
        adalahGagal -> DompetColors.RedError
        else -> DompetColors.BlueAccent
    }

    Scaffold(
        containerColor = DompetColors.LightBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (adalahQris) "Bayar dengan QRIS" else "Transfer Virtual Account",
                        fontWeight = FontWeight.SemiBold,
                        color = DompetColors.BlackText,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = if (adalahBerhasil) onKembaliBeranda else onKembali) {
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
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            LuxuryGoldSideOrnament(opasitas = 0.12f)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = DompetColors.White,
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(warnaBadge.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when {
                                adalahBerhasil -> Icons.Rounded.Check
                                adalahGagal -> Icons.Rounded.Close
                                else -> Icons.Rounded.HourglassTop
                            },
                            contentDescription = null,
                            tint = warnaBadge,
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = when {
                            adalahBerhasil -> "Top Up Berhasil!"
                            adalahGagal -> "Pembayaran Kedaluwarsa / Gagal"
                            else -> "Menunggu Pembayaran"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DompetColors.BlackText,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = RupiahFormatter.format(order.jumlah),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = DompetColors.PurplePrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            adalahBerhasil -> "Saldo sudah dikreditkan ke rekening Dompet Digital kamu."
                            adalahGagal -> "Transaksi sudah tidak aktif. Silakan buat transaksi top up baru."
                            adalahQris -> "Scan kode QRIS di bawah atau selesaikan simulasi melalui dashboard iPaymu Sandbox."
                            else -> "Transfer sesuai nominal ke Nomor Virtual Account di bawah ini."
                        },
                        fontSize = 12.sp,
                        color = DompetColors.GreyText,
                        textAlign = TextAlign.Center,
                    )

                    if (!adalahBerhasil && !adalahGagal) {
                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider(color = DompetColors.BorderSubtle)
                        Spacer(modifier = Modifier.height(18.dp))

                        if (adalahQris) {
                            BlokQrisPembayaran(
                                qrPayload = order.kodePembayaran,
                                namaMerchant = "Dompet Digital • QRIS iPaymu",
                            )
                        } else {
                            BlokVirtualAccount(
                                channelCode = order.channelPembayaran ?: "bni",
                                namaChannel = order.metodePembayaran
                                    ?: "VA - ${order.channelPembayaran ?: "BANK"}",
                                nomorVa = order.kodePembayaran ?: "-",
                                onSalinVa = { nomor -> salinTeks("Nomor VA", nomor) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = DompetColors.BorderSubtle)
                    Spacer(modifier = Modifier.height(14.dp))

                    BarisInfoOrder(
                        label = "Metode",
                        nilai = order.metodePembayaran ?: order.channelPembayaran ?: "-",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BarisInfoOrder(
                        label = "ID Transaksi iPaymu",
                        nilai = order.gatewayTransactionId ?: "-",
                        bisaSalin = !order.gatewayTransactionId.isNullOrBlank(),
                        onSalin = { salinTeks("ID Transaksi", order.gatewayTransactionId.orEmpty()) },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BarisInfoOrder(
                        label = "Reference ID",
                        nilai = order.orderId,
                        bisaSalin = true,
                        onSalin = { salinTeks("Reference ID", order.orderId) },
                    )
                    val batasWaktu = order.kadaluarsaPada
                    if (!batasWaktu.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        BarisInfoOrder(
                            label = "Batas Waktu",
                            nilai = batasWaktu,
                        )
                    }
                }
            }

            if (!adalahBerhasil && !adalahGagal) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = DompetColors.White,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Simulasi Pembayaran iPaymu Sandbox",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DompetColors.BlackText,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "1. Buka sandbox.ipaymu.com -> menu Transaksi / Tes Notify.\n" +
                                    "2. Transaksi ini otomatis tercatat dengan Trx ID ${order.gatewayTransactionId ?: "-"}.\n" +
                                    "3. Jalankan simulasi bayar / Tes Notify di dashboard Sandbox, lalu aplikasi akan otomatis memperbarui saldo.",
                            fontSize = 11.sp,
                            color = DompetColors.GreyText,
                            lineHeight = 16.sp,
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

            Spacer(modifier = Modifier.height(20.dp))

            if (adalahBerhasil) {
                DompetPrimaryButton(
                    text = "Kembali ke Beranda",
                    onClick = onKembaliBeranda,
                )
            } else if (adalahGagal) {
                DompetPrimaryButton(
                    text = "Buat Top Up Baru",
                    onClick = onKembali,
                )
                Spacer(modifier = Modifier.height(8.dp))
                DompetTextButton(
                    text = "Kembali ke Beranda",
                    onClick = onKembaliBeranda,
                )
            } else {
                OutlinedButton(
                    onClick = { cekStatusTerbaru(modeSunyi = false) },
                    enabled = !loadingCek,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(56.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = DompetColors.PurplePrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (loadingCek) "Memeriksa ke iPaymu..." else "Cek Status Pembayaran",
                        color = DompetColors.PurplePrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                DompetTextButton(
                    text = "Kembali ke Beranda",
                    onClick = onKembaliBeranda,
                )
            }
            }
        }
    }
}

@Composable
private fun BlokVirtualAccount(
    channelCode: String,
    namaChannel: String,
    nomorVa: String,
    onSalinVa: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DompetColors.LightBackground,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BankChannelLogoBadge(channel = channelCode)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = namaChannel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DompetColors.BlackText,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Nomor Virtual Account",
                fontSize = 11.sp,
                color = DompetColors.GreyText,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = nomorVa,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = DompetColors.BlackText,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onSalinVa(nomorVa) }) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Salin Nomor VA",
                        tint = DompetColors.PurplePrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun BlokQrisPembayaran(
    qrPayload: String?,
    namaMerchant: String,
) {
    val qrBitmap = remember(qrPayload) {
        if (qrPayload.isNullOrBlank()) null else buatQrImageBitmap(qrPayload, 560)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DompetColors.LightBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = DompetColors.PurplePrimary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = namaMerchant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DompetColors.BlackText,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (qrBitmap != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DompetColors.White,
                ) {
                    Image(
                        bitmap = qrBitmap,
                        contentDescription = "Kode QRIS Pembayaran",
                        modifier = Modifier
                            .padding(12.dp)
                            .size(200.dp),
                    )
                }
            } else {
                Text(
                    text = "Kode QR tidak tersedia",
                    fontSize = 12.sp,
                    color = DompetColors.GreyText,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Mode Sandbox: QR ini hanya untuk simulasi tampilan.",
                fontSize = 11.sp,
                color = DompetColors.GreyText,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun BarisInfoOrder(
    label: String,
    nilai: String,
    bisaSalin: Boolean = false,
    onSalin: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = DompetColors.GreyText,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp),
        ) {
            Text(
                text = nilai,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = DompetColors.BlackText,
                textAlign = TextAlign.End,
            )
            if (bisaSalin && onSalin != null) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onSalin,
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Salin $label",
                        tint = DompetColors.PurplePrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

private fun buatQrImageBitmap(isi: String, ukuranPx: Int): ImageBitmap? {
    return try {
        val bitMatrix = QRCodeWriter().encode(isi, BarcodeFormat.QR_CODE, ukuranPx, ukuranPx)
        val bitmap = Bitmap.createBitmap(ukuranPx, ukuranPx, Bitmap.Config.ARGB_8888)
        for (x in 0 until ukuranPx) {
            for (y in 0 until ukuranPx) {
                bitmap.setPixel(x, y, if (bitMatrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
            }
        }
        bitmap.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}
