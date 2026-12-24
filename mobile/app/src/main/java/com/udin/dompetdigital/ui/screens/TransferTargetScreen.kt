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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.remote.CekRekeningResponse
import com.udin.dompetdigital.data.remote.RiwayatTransaksiResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.DompetFormInput
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.theme.DompetColors
import kotlinx.coroutines.launch

/**
 * Layar pemilihan nomor rekening penerima transfer ala TransferPage Bank Sha.
 * Dilengkapi fitur "Cek Rekening" (GET /api/users/cek-rekening) agar pengirim melihat nama pemilik
 * rekening sebelum lanjut mengisi nominal (menjaga privasi tanpa email).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferTargetScreen(
    repository: DompetRepository,
    nomorRekeningAwal: String?,
    onKembali: () -> Unit,
    onLanjutNominal: (nomorRekening: String, namaPenerima: String) -> Unit,
    onSesiHabis: () -> Unit,
) {
    var nomorRekening by remember { mutableStateOf(nomorRekeningAwal.orEmpty()) }
    var hasilCek by remember { mutableStateOf<CekRekeningResponse?>(null) }
    var loadingCek by remember { mutableStateOf(false) }
    var errorRekening by remember { mutableStateOf<String?>(null) }
    var kontakTerbaru by remember { mutableStateOf<List<RiwayatTransaksiResponse>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        when (val hasil = repository.ambilRiwayat(page = 0, size = 15)) {
            is ApiResult.Sukses -> {
                kontakTerbaru = hasil.data.data
                    .filter {
                        it.jenis.equals("TRANSFER", ignoreCase = true)
                                && it.arah.equals("KELUAR", ignoreCase = true)
                    }
                    .distinctBy { it.nomorRekeningPenerima }
            }
            ApiResult.SesiHabis -> onSesiHabis()
            is ApiResult.Gagal -> Unit
        }
    }

    fun cekRekeningDanOpsionalLanjut(langsungLanjut: Boolean) {
        val bersih = nomorRekening.trim()
        if (!bersih.matches(Regex("\\d{10,20}"))) {
            errorRekening = "Masukkan nomor rekening 10 sampai 20 digit angka"
            return
        }
        loadingCek = true
        errorRekening = null
        scope.launch {
            when (val hasil = repository.cekRekening(bersih)) {
                is ApiResult.Sukses -> {
                    hasilCek = hasil.data
                    if (langsungLanjut) {
                        onLanjutNominal(hasil.data.nomorRekening, hasil.data.nama)
                    }
                }
                is ApiResult.Gagal -> {
                    hasilCek = null
                    errorRekening = hasil.pesan
                }
                ApiResult.SesiHabis -> onSesiHabis()
            }
            loadingCek = false
        }
    }

    Scaffold(
        containerColor = DompetColors.LightBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Transfer",
                        fontWeight = FontWeight.SemiBold,
                        color = DompetColors.BlackText,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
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
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Text(
                text = "Tujuan Transfer",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = DompetColors.BlackText,
            )
            Spacer(modifier = Modifier.height(12.dp))

            DompetFormInput(
                label = "Nomor Rekening Penerima",
                value = nomorRekening,
                onValueChange = { input ->
                    nomorRekening = input.filter { it.isDigit() }.take(20)
                    hasilCek = null
                    errorRekening = null
                },
                placeholder = "Contoh: 8812345602",
                keyboardType = KeyboardType.Number,
                errorText = errorRekening,
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { cekRekeningDanOpsionalLanjut(langsungLanjut = false) },
                enabled = !loadingCek,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50.dp),
            ) {
                Text(
                    text = if (loadingCek) "Memeriksa Rekening..." else "Cek Nama Pemilik Rekening",
                    color = DompetColors.PurplePrimary,
                    fontWeight = FontWeight.Medium,
                )
            }

            if (hasilCek != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = DompetColors.GreenSuccess.copy(alpha = 0.12f),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = DompetColors.GreenSuccess,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = hasilCek!!.nama,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DompetColors.BlackText,
                            )
                            Text(
                                text = "Rek. ${hasilCek!!.nomorRekening}",
                                fontSize = 12.sp,
                                color = DompetColors.GreyText,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            DompetPrimaryButton(
                text = "Lanjut Isi Nominal",
                loading = loadingCek,
                onClick = {
                    val terverifikasi = hasilCek
                    if (terverifikasi != null && terverifikasi.nomorRekening == nomorRekening.trim()) {
                        onLanjutNominal(terverifikasi.nomorRekening, terverifikasi.nama)
                    } else {
                        cekRekeningDanOpsionalLanjut(langsungLanjut = true)
                    }
                },
            )

            Spacer(modifier = Modifier.height(26.dp))

            if (kontakTerbaru.isNotEmpty()) {
                Text(
                    text = "Penerima Terbaru",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DompetColors.BlackText,
                )
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(kontakTerbaru, key = { it.nomorRekeningPenerima }) { kontak ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLanjutNominal(kontak.nomorRekeningPenerima, kontak.namaPenerima)
                                },
                            shape = RoundedCornerShape(18.dp),
                            color = DompetColors.White,
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(DompetColors.PurplePrimary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = kontak.namaPenerima.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                        color = DompetColors.PurplePrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = kontak.namaPenerima,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DompetColors.BlackText,
                                    )
                                    Text(
                                        text = "Rek. ${kontak.nomorRekeningPenerima}",
                                        fontSize = 13.sp,
                                        color = DompetColors.GreyText,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
