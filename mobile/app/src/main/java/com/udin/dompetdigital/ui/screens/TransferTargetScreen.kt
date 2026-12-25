package com.udin.dompetdigital.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.local.PenerimaFavorit
import com.udin.dompetdigital.data.local.PenerimaFavoritManager
import com.udin.dompetdigital.data.remote.CekRekeningResponse
import com.udin.dompetdigital.data.remote.RiwayatTransaksiResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.DompetFormInput
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.components.LuxuryGoldSideOrnament
import com.udin.dompetdigital.ui.theme.DompetColors
import kotlinx.coroutines.launch

/**
 * Layar pemilihan nomor rekening penerima transfer ala Bank Sha:
 * - Cek nama pemilik rekening (GET /api/users/cek-rekening)
 * - Simpan / hapus Penerima Favorit lokal agar tidak perlu mengetik ulang nomor rekening
 * - Pencarian cepat di daftar Penerima Tersimpan & Penerima Terbaru
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferTargetScreen(
    repository: DompetRepository,
    favoritManager: PenerimaFavoritManager,
    nomorRekeningAwal: String?,
    onKembali: () -> Unit,
    onLanjutNominal: (nomorRekening: String, namaPenerima: String) -> Unit,
    onSesiHabis: () -> Unit,
) {
    var nomorRekening by remember { mutableStateOf(nomorRekeningAwal.orEmpty()) }
    var hasilCek by remember { mutableStateOf<CekRekeningResponse?>(null) }
    var loadingCek by remember { mutableStateOf(false) }
    var errorRekening by remember { mutableStateOf<String?>(null) }
    var kataKunciCari by remember { mutableStateOf("") }
    var daftarFavorit by remember { mutableStateOf(favoritManager.ambilSemua()) }
    val riwayatCached by repository.riwayatState.collectAsState()
    val kontakTerbaru = remember(riwayatCached) {
        riwayatCached
            .filter {
                it.jenis.equals("TRANSFER", ignoreCase = true)
                        && it.arah.equals("KELUAR", ignoreCase = true)
            }
            .distinctBy { it.nomorRekeningPenerima }
    }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        daftarFavorit = favoritManager.ambilSemua()
        when (repository.ambilRiwayat(page = 0, size = 15, paksaRefresh = false)) {
            is ApiResult.Sukses -> Unit
            ApiResult.SesiHabis -> onSesiHabis()
            is ApiResult.Gagal -> Unit
        }
    }

    fun toggleFavorit(nomor: String, nama: String) {
        daftarFavorit = if (daftarFavorit.any { it.nomorRekening == nomor }) {
            favoritManager.hapus(nomor)
        } else {
            favoritManager.simpan(nomor, nama)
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

    val query = kataKunciCari.trim().lowercase()
    val favoritTerfilter = remember(daftarFavorit, query) {
        if (query.isBlank()) daftarFavorit
        else daftarFavorit.filter {
            it.nama.lowercase().contains(query) || it.nomorRekening.contains(query)
        }
    }
    val terbaruTerfilter = remember(kontakTerbaru, daftarFavorit, query) {
        kontakTerbaru
            .filterNot { trx -> daftarFavorit.any { it.nomorRekening == trx.nomorRekeningPenerima } }
            .filter {
                query.isBlank() ||
                        it.namaPenerima.lowercase().contains(query) ||
                        it.nomorRekeningPenerima.contains(query)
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DompetColors.LightBackground.copy(alpha = 0.94f),
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LuxuryGoldSideOrnament(opasitas = 0.11f)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = "Tujuan Transfer",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DompetColors.BlackText,
                    )
                    Spacer(modifier = Modifier.height(10.dp))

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

                    Spacer(modifier = Modifier.height(10.dp))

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
                }

                val terverifikasi = hasilCek
                if (terverifikasi != null) {
                    item {
                        val sudahFavorit = daftarFavorit.any { it.nomorRekening == terverifikasi.nomorRekening }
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = terverifikasi.nama,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DompetColors.BlackText,
                                    )
                                    Text(
                                        text = "Rek. ${terverifikasi.nomorRekening}",
                                        fontSize = 12.sp,
                                        color = DompetColors.GreyText,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        toggleFavorit(terverifikasi.nomorRekening, terverifikasi.nama)
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (sudahFavorit) {
                                            Icons.Rounded.Bookmark
                                        } else {
                                            Icons.Rounded.BookmarkBorder
                                        },
                                        contentDescription = "Simpan rekening favorit",
                                        tint = if (sudahFavorit) Color(0xFFD4AF37) else DompetColors.PurplePrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    DompetPrimaryButton(
                        text = "Lanjut Isi Nominal",
                        loading = loadingCek,
                        onClick = {
                            val cek = hasilCek
                            if (cek != null && cek.nomorRekening == nomorRekening.trim()) {
                                onLanjutNominal(cek.nomorRekening, cek.nama)
                            } else {
                                cekRekeningDanOpsionalLanjut(langsungLanjut = true)
                            }
                        },
                    )
                }

                if (daftarFavorit.isNotEmpty() || kontakTerbaru.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = kataKunciCari,
                            onValueChange = { kataKunciCari = it },
                            placeholder = {
                                Text(
                                    text = "Cari nama atau nomor rekening tersimpan...",
                                    fontSize = 13.sp,
                                    color = DompetColors.GreyText,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = DompetColors.GreyText,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DompetColors.BorderFocus,
                                unfocusedBorderColor = DompetColors.BorderSubtle,
                                focusedContainerColor = DompetColors.White,
                                unfocusedContainerColor = DompetColors.White,
                                focusedTextColor = DompetColors.BlackText,
                                unfocusedTextColor = DompetColors.BlackText,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                if (favoritTerfilter.isNotEmpty()) {
                    item {
                        Text(
                            text = "Penerima Tersimpan",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DompetColors.BlackText,
                        )
                    }
                    items(favoritTerfilter, key = { "fav-${it.nomorRekening}" }) { fav ->
                        KartuKontakPenerima(
                            nama = fav.nama,
                            nomorRekening = fav.nomorRekening,
                            adalahFavorit = true,
                            onPilih = { onLanjutNominal(fav.nomorRekening, fav.nama) },
                            onToggleFavorit = { toggleFavorit(fav.nomorRekening, fav.nama) },
                        )
                    }
                }

                if (terbaruTerfilter.isNotEmpty()) {
                    item {
                        Text(
                            text = "Penerima Terbaru",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DompetColors.BlackText,
                        )
                    }
                    items(terbaruTerfilter, key = { "recent-${it.nomorRekeningPenerima}" }) { kontak ->
                        KartuKontakPenerima(
                            nama = kontak.namaPenerima,
                            nomorRekening = kontak.nomorRekeningPenerima,
                            adalahFavorit = false,
                            onPilih = {
                                onLanjutNominal(kontak.nomorRekeningPenerima, kontak.namaPenerima)
                            },
                            onToggleFavorit = {
                                toggleFavorit(kontak.nomorRekeningPenerima, kontak.namaPenerima)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KartuKontakPenerima(
    nama: String,
    nomorRekening: String,
    adalahFavorit: Boolean,
    onPilih: () -> Unit,
    onToggleFavorit: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPilih),
        shape = RoundedCornerShape(18.dp),
        color = DompetColors.White,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (adalahFavorit) Color(0xFFD4AF37).copy(alpha = 0.16f)
                        else DompetColors.PurplePrimary.copy(alpha = 0.12f)
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = nama.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                    color = if (adalahFavorit) Color(0xFF9A5B00) else DompetColors.PurplePrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nama,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = DompetColors.BlackText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Rek. $nomorRekening",
                    fontSize = 13.sp,
                    color = DompetColors.GreyText,
                )
            }
            IconButton(onClick = onToggleFavorit) {
                Icon(
                    imageVector = if (adalahFavorit) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (adalahFavorit) "Hapus dari tersimpan" else "Simpan penerima",
                    tint = if (adalahFavorit) Color(0xFFD4AF37) else DompetColors.GreyText,
                )
            }
        }
    }
}
