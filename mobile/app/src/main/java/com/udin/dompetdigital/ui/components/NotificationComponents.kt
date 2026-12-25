package com.udin.dompetdigital.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.udin.dompetdigital.data.remote.RiwayatTransaksiResponse
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.PopupNotifikasi
import com.udin.dompetdigital.util.RupiahFormatter
import kotlinx.coroutines.delay

/**
 * Popup notifikasi mengambang (Floating Banner) di bagian atas layar ketika ada transaksi baru,
 * top up berhasil, atau transfer selesai. Otomatis menghilang setelah 4,5 detik.
 */
@Composable
fun DompetFloatingNotificationPopup(
    popup: PopupNotifikasi?,
    onTutup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(popup?.id) {
        if (popup != null) {
            delay(4500)
            onTutup()
        }
    }

    AnimatedVisibility(
        visible = popup != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        if (popup != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(18.dp))
                    .clickable(onClick = onTutup),
                shape = RoundedCornerShape(18.dp),
                color = DompetColors.NavyPrimary,
                border = BorderStroke(1.2.dp, DompetColors.GoldBright.copy(alpha = 0.85f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (popup.positif) DompetColors.GreenSuccess.copy(alpha = 0.2f)
                                else DompetColors.GoldPrimary.copy(alpha = 0.22f),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (popup.positif) DompetColors.GreenSuccess else DompetColors.GoldBright,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = popup.judul,
                            color = DompetColors.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = popup.pesan,
                            color = DompetColors.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onTutup,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup popup",
                            tint = DompetColors.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog Popup Notifikasi resmi saat tombol lonceng di Beranda diketuk.
 * Membedakan notifikasi belum dibaca dengan sorotan emas lembut dan menyediakan tombol Tandai Dibaca.
 */
@Composable
fun DompetNotifikasiPopupDialog(
    daftarTransaksi: List<RiwayatTransaksiResponse>,
    terakhirDibacaId: Long,
    onTandaiSemuaDibaca: () -> Unit,
    onTutup: () -> Unit,
) {
    val daftarTerbaru = daftarTransaksi.take(10)
    val jumlahBelumDibaca = if (terakhirDibacaId == 0L) 0 else daftarTerbaru.count { it.id > terakhirDibacaId }

    Dialog(
        onDismissRequest = onTutup,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .shadow(20.dp, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = DompetColors.White,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header Navy-Gold Popup
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(DompetColors.NavyDark, DompetColors.NavyPrimary),
                            ),
                        )
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(DompetColors.GoldPrimary.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = DompetColors.GoldBright,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Notifikasi",
                                    color = DompetColors.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (jumlahBelumDibaca > 0) {
                                        "$jumlahBelumDibaca aktivitas baru"
                                    } else {
                                        "Semua notifikasi telah dibaca"
                                    },
                                    color = DompetColors.GoldBright,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                        IconButton(onClick = onTutup) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup notifikasi",
                                tint = DompetColors.White,
                            )
                        }
                    }
                }

                // Daftar notifikasi aktivitas
                if (daftarTerbaru.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = DompetColors.GreyText.copy(alpha = 0.55f),
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Belum ada notifikasi transaksi",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = DompetColors.GreyText,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        daftarTerbaru.forEachIndexed { idx, item ->
                            val belumDibaca = terakhirDibacaId > 0L && item.id > terakhirDibacaId
                            val adalahTopUp = item.jenis.equals("TOPUP", ignoreCase = true)
                            val adalahMasuk = adalahTopUp || item.arah.equals("MASUK", ignoreCase = true)
                            val warnaStatus = if (adalahMasuk) DompetColors.GreenSuccess else DompetColors.RedError

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (belumDibaca) DompetColors.GoldSoftBg else DompetColors.White,
                                    )
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(warnaStatus.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = when {
                                            adalahTopUp -> Icons.Rounded.AccountBalanceWallet
                                            adalahMasuk -> Icons.Rounded.ArrowDownward
                                            else -> Icons.Rounded.ArrowUpward
                                        },
                                        contentDescription = null,
                                        tint = warnaStatus,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = when {
                                                adalahTopUp -> "Top Up Saldo Berhasil"
                                                adalahMasuk -> "Dana Masuk • ${item.namaPengirim ?: "Pengirim"}"
                                                else -> "Transfer ke ${item.namaPenerima}"
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DompetColors.BlackText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (belumDibaca) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(DompetColors.GoldPrimary),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${item.dibuatPada.take(16).replace('T', ' ')} • ${item.catatan ?: item.nomorRekeningPenerima}",
                                        fontSize = 11.sp,
                                        color = DompetColors.GreyText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${if (adalahMasuk) "+" else "-"} ${RupiahFormatter.format(item.jumlah)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = warnaStatus,
                                )
                            }
                            if (idx < daftarTerbaru.lastIndex) {
                                HorizontalDivider(color = DompetColors.BorderSubtle)
                            }
                        }
                    }
                }

                HorizontalDivider(color = DompetColors.BorderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (jumlahBelumDibaca > 0) {
                        TextButton(onClick = onTandaiSemuaDibaca) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = null,
                                tint = DompetColors.GoldDark,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tandai Dibaca",
                                color = DompetColors.GoldDark,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    TextButton(onClick = onTutup) {
                        Text(
                            text = "Tutup",
                            color = DompetColors.NavyPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
