package com.udin.dompetdigital.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.udin.dompetdigital.data.remote.TopUpOrderResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.components.DompetTextButton
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.RupiahFormatter
import kotlinx.coroutines.launch

/**
 * Layar Checkout & Pemantauan Status Pembayaran Midtrans Snap.
 * Mengarahkan user ke halaman resmi Midtrans Sandbox (redirectUrl) di browser perangkat,
 * lalu otomatis menyinkronkan status saat user kembali ke aplikasi (ON_RESUME) atau menekan tombol cek status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopUpCheckoutScreen(
    repository: DompetRepository,
    orderAwal: TopUpOrderResponse,
    bukaOtomatisSaatMasuk: Boolean,
    onKembaliBeranda: () -> Unit,
    onKembali: () -> Unit,
    onSesiHabis: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var order by remember(orderAwal.orderId) { mutableStateOf(orderAwal) }
    var loadingCek by remember { mutableStateOf(false) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    var sudahAutoBuka by remember(orderAwal.orderId) { mutableStateOf(false) }

    fun bukaMidtransSnap() {
        val url = order.redirectUrl
        if (url.isNullOrBlank()) {
            pesanError = "Tautan pembayaran Midtrans tidak tersedia."
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            pesanError = "Tidak ditemukan browser untuk membuka halaman pembayaran Midtrans."
        }
    }

    fun cekStatusTerbaru() {
        if (loadingCek) return
        loadingCek = true
        pesanError = null
        scope.launch {
            when (val hasil = repository.cekStatusTopUp(order.orderId)) {
                is ApiResult.Sukses -> order = hasil.data
                is ApiResult.Gagal -> pesanError = hasil.pesan
                ApiResult.SesiHabis -> onSesiHabis()
            }
            loadingCek = false
        }
    }

    LaunchedEffect(order.orderId) {
        if (bukaOtomatisSaatMasuk && !sudahAutoBuka && order.status == "PENDING") {
            sudahAutoBuka = true
            bukaMidtransSnap()
        }
    }

    // Sinkronkan status otomatis saat user kembali dari browser Midtrans ke aplikasi
    DisposableEffect(lifecycleOwner, order.orderId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && order.status == "PENDING") {
                cekStatusTerbaru()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val adalahBerhasil = order.status.equals("BERHASIL", ignoreCase = true)
    val adalahGagal = order.status.equals("GAGAL", ignoreCase = true)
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
                        text = "Pembayaran Midtrans",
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
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .size(84.dp)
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
                    contentDescription = order.status,
                    tint = warnaBadge,
                    modifier = Modifier.size(42.dp),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = when {
                    adalahBerhasil -> "Top Up Berhasil!"
                    adalahGagal -> "Pembayaran Dibatalkan / Kedaluwarsa"
                    else -> "Menunggu Pembayaran"
                },
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                color = DompetColors.BlackText,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = when {
                    adalahBerhasil -> "Saldo sudah dikreditkan ke rekening Anda melalui konfirmasi Midtrans."
                    adalahGagal -> "Order pembayaran ini sudah tidak aktif. Silakan buat order Top Up baru."
                    else -> "Selesaikan pembayaran di halaman Midtrans Snap, lalu kembali ke layar ini untuk cek status."
                },
                fontSize = 13.sp,
                color = DompetColors.GreyText,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = DompetColors.White,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DetailRow(label = "Order ID", nilai = order.orderId)
                    DetailRow(label = "Nominal Top Up", nilai = RupiahFormatter.format(order.jumlah))
                    DetailRow(label = "Status Pembayaran", nilai = order.status)
                    if (!order.metodePembayaran.isNullOrBlank()) {
                        DetailRow(label = "Metode Pembayaran", nilai = order.metodePembayaran!!)
                    }
                    if (!order.catatan.isNullOrBlank()) {
                        DetailRow(label = "Catatan", nilai = order.catatan!!)
                    }
                }
            }

            if (!pesanError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = DompetColors.RedError.copy(alpha = 0.1f),
                ) {
                    Text(
                        text = pesanError!!,
                        color = DompetColors.RedError,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            if (adalahBerhasil) {
                DompetPrimaryButton(
                    text = "Kembali ke Beranda",
                    onClick = onKembaliBeranda,
                )
            } else if (adalahGagal) {
                DompetPrimaryButton(
                    text = "Buat Order Top Up Baru",
                    onClick = onKembali,
                )
                Spacer(modifier = Modifier.height(8.dp))
                DompetTextButton(
                    text = "Kembali ke Beranda",
                    onClick = onKembaliBeranda,
                )
            } else {
                DompetPrimaryButton(
                    text = "Cek Status Pembayaran",
                    loading = loadingCek,
                    onClick = { cekStatusTerbaru() },
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { bukaMidtransSnap() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(50.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = DompetColors.PurplePrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Buka Halaman Pembayaran Midtrans",
                        color = DompetColors.PurplePrimary,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = DompetColors.GreyText,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Status otomatis dicek saat Anda kembali dari browser",
                        fontSize = 11.sp,
                        color = DompetColors.GreyText,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, nilai: String) {
    Column {
        Text(text = label, fontSize = 12.sp, color = DompetColors.GreyText)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = nilai,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = DompetColors.BlackText,
        )
    }
}
