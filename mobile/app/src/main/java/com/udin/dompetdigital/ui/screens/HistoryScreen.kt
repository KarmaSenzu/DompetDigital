package com.udin.dompetdigital.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.LuxuryGoldSideOrnament
import com.udin.dompetdigital.ui.components.TransactionItemRow
import com.udin.dompetdigital.ui.theme.DompetColors
import kotlinx.coroutines.launch

/**
 * Layar riwayat transaksi lengkap dengan pagination (GET /api/transaksi?page=0&size=10),
 * terhubung langsung ke cache StateFlow di DompetRepository, mendukung Pull-to-Refresh,
 * dan menjaga posisi scroll saat berpindah antar tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    repository: DompetRepository,
    refreshTrigger: Int,
    onSesiHabis: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val daftarTransaksi by repository.riwayatState.collectAsState()
    val halamanSekarang by repository.riwayatHalamanSaatIni.collectAsState()
    val adaBerikutnya by repository.riwayatAdaBerikutnya.collectAsState()

    var loadingAwal by remember { mutableStateOf(daftarTransaksi.isEmpty()) }
    var sedangRefreshManual by remember { mutableStateOf(false) }
    var loadingBerikutnya by remember { mutableStateOf(false) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    fun muatHalaman(page: Int, paksaRefresh: Boolean, tampilkanIndikatorRefresh: Boolean = false) {
        if (page == 0 && daftarTransaksi.isEmpty()) loadingAwal = true
        if (page == 0 && tampilkanIndikatorRefresh) sedangRefreshManual = true
        if (page > 0) loadingBerikutnya = true
        pesanError = null

        scope.launch {
            when (val hasil = repository.ambilRiwayat(page = page, size = 10, paksaRefresh = paksaRefresh)) {
                is ApiResult.Sukses -> Unit
                is ApiResult.Gagal -> {
                    if (daftarTransaksi.isEmpty() || tampilkanIndikatorRefresh || page > 0) {
                        pesanError = hasil.pesan
                    }
                }
                ApiResult.SesiHabis -> {
                    onSesiHabis()
                    return@launch
                }
            }
            loadingAwal = false
            sedangRefreshManual = false
            loadingBerikutnya = false
        }
    }

    LaunchedEffect(refreshTrigger) {
        muatHalaman(page = 0, paksaRefresh = false, tampilkanIndikatorRefresh = false)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LuxuryGoldSideOrnament(opasitas = 0.12f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Riwayat Transaksi",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DompetColors.BlackText,
                )
                IconButton(
                    onClick = {
                        muatHalaman(page = 0, paksaRefresh = true, tampilkanIndikatorRefresh = true)
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Muat ulang riwayat",
                        tint = DompetColors.BlackText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            PullToRefreshBox(
                isRefreshing = sedangRefreshManual,
                onRefresh = {
                    muatHalaman(page = 0, paksaRefresh = true, tampilkanIndikatorRefresh = true)
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                if (loadingAwal && daftarTransaksi.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DompetColors.GoldPrimary)
                    }
                } else if (!pesanError.isNullOrBlank() && daftarTransaksi.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DompetColors.White,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = pesanError!!,
                            color = DompetColors.RedError,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                } else if (daftarTransaksi.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DompetColors.White,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Belum ada riwayat transaksi.",
                            color = DompetColors.GreyText,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(22.dp),
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DompetColors.White,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            items(daftarTransaksi, key = { it.id }) { item ->
                                TransactionItemRow(item = item)
                                HorizontalDivider(color = DompetColors.BorderSubtle)
                            }

                            if (adaBerikutnya) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (loadingBerikutnya) {
                                            CircularProgressIndicator(color = DompetColors.GoldPrimary)
                                        } else {
                                            OutlinedButton(
                                                onClick = {
                                                    muatHalaman(
                                                        page = halamanSekarang + 1,
                                                        paksaRefresh = true,
                                                        tampilkanIndikatorRefresh = false,
                                                    )
                                                },
                                            ) {
                                                Text("Muat Lebih Banyak", color = DompetColors.GoldDark)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
