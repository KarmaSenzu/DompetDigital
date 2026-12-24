package com.udin.dompetdigital.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.ui.theme.DompetColors

/**
 * Layar input PIN 6-digit bertema gelap (#020518) ala PinPage Bank Sha.
 * Dapat dipakai ulang untuk:
 * 1. Mengatur PIN pertama kali (setelah itu jika ingin ubah PIN wajib via verifikasi email).
 * 2. Konfirmasi PIN saat mengirim transfer.
 */
@Composable
fun PinScreen(
    judul: String,
    subjudul: String,
    loading: Boolean,
    pesanError: String?,
    onPinLengkap: (String) -> Unit,
    onKembali: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }

    fun tambahAngka(angka: String) {
        if (loading || pin.length >= 6) return
        val baru = pin + angka
        pin = baru
        if (baru.length == 6) {
            onPinLengkap(baru)
            pin = ""
        }
    }

    fun hapusAngka() {
        if (loading || pin.isEmpty()) return
        pin = pin.dropLast(1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DompetColors.DarkBackground)
            .padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onKembali, enabled = !loading) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = DompetColors.White,
                )
            }
            Text(
                text = judul,
                color = DompetColors.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.size(48.dp))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = subjudul,
                color = DompetColors.GreyText,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(34.dp))

            // 6 indikator bulatan PIN
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(6) { index ->
                    val terisi = index < pin.length
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (terisi) DompetColors.PurplePrimary else DompetColors.NumberButtonDark)
                            .border(
                                width = 1.5.dp,
                                color = if (terisi) DompetColors.BlueAccent else DompetColors.GreyText.copy(alpha = 0.35f),
                                shape = CircleShape,
                            ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (loading) {
                CircularProgressIndicator(
                    color = DompetColors.BlueAccent,
                    modifier = Modifier.size(28.dp),
                )
            } else if (!pesanError.isNullOrBlank()) {
                Text(
                    text = pesanError,
                    color = DompetColors.RedError,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
            } else {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        // Keypad PIN 3x4 gaya Bank Sha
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
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(DompetColors.NumberButtonDark)
                                .clickable(enabled = !loading) { tambahAngka(angka) },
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
                Spacer(modifier = Modifier.size(64.dp))
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(DompetColors.NumberButtonDark)
                        .clickable(enabled = !loading) { tambahAngka("0") },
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
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(DompetColors.NumberButtonDark)
                        .clickable(enabled = !loading) { hapusAngka() },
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
    }
}
