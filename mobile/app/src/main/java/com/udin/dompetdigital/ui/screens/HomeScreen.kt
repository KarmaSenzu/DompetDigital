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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.data.remote.RiwayatTransaksiResponse
import com.udin.dompetdigital.data.remote.UserResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.BankShaWalletCard
import com.udin.dompetdigital.ui.components.QuickServiceButton
import com.udin.dompetdigital.ui.components.TransactionItemRow
import com.udin.dompetdigital.ui.theme.DompetColors
import kotlinx.coroutines.launch
import java.math.BigDecimal

/**
 * Layar utama dengan 3 tab (Beranda, Riwayat, Profil) + tombol aksi cepat Transfer.
 * Mengacu pada layout HomePage Bank Sha dengan kartu Nomor Rekening, Top Up aktif, dan pengingat atur PIN.
 */
@Composable
fun HomeScreen(
    repository: DompetRepository,
    refreshTrigger: Int,
    onKeTransfer: (nomorRekeningAwal: String?, namaAwal: String?) -> Unit,
    onKeTopUp: () -> Unit,
    onKeAturPin: () -> Unit,
    onSesiHabis: () -> Unit,
) {
    var tabAktif by remember { mutableIntStateOf(0) }
    var profil by remember { mutableStateOf<UserResponse?>(null) }
    var transaksiTerbaru by remember { mutableStateOf<List<RiwayatTransaksiResponse>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun muatDataBeranda() {
        loading = true
        pesanError = null
        scope.launch {
            when (val resProfil = repository.ambilProfil()) {
                is ApiResult.Sukses -> profil = resProfil.data
                is ApiResult.Gagal -> pesanError = resProfil.pesan
                ApiResult.SesiHabis -> {
                    onSesiHabis()
                    return@launch
                }
            }

            when (val resRiwayat = repository.ambilRiwayat(page = 0, size = 10)) {
                is ApiResult.Sukses -> transaksiTerbaru = resRiwayat.data.data
                is ApiResult.Gagal -> if (pesanError == null) pesanError = resRiwayat.pesan
                ApiResult.SesiHabis -> {
                    onSesiHabis()
                    return@launch
                }
            }
            loading = false
        }
    }

    fun mulaiTransfer(nomorRekening: String?, nama: String?) {
        if (profil?.sudahAturPin == false) {
            onKeAturPin()
        } else {
            onKeTransfer(nomorRekening, nama)
        }
    }

    LaunchedEffect(refreshTrigger) {
        muatDataBeranda()
    }

    Scaffold(
        containerColor = DompetColors.LightBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { mulaiTransfer(null, null) },
                shape = CircleShape,
                containerColor = DompetColors.PurplePrimary,
                contentColor = DompetColors.White,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = "Transfer Cepat",
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = DompetColors.White) {
                NavigationBarItem(
                    selected = tabAktif == 0,
                    onClick = { tabAktif = 0 },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = "Beranda") },
                    label = { Text("Beranda", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DompetColors.BlueAccent,
                        selectedTextColor = DompetColors.BlueAccent,
                        unselectedIconColor = DompetColors.BlackText,
                        unselectedTextColor = DompetColors.BlackText,
                        indicatorColor = DompetColors.BlueAccent.copy(alpha = 0.12f),
                    ),
                )
                NavigationBarItem(
                    selected = tabAktif == 1,
                    onClick = { tabAktif = 1 },
                    icon = { Icon(Icons.Rounded.History, contentDescription = "Riwayat") },
                    label = { Text("Riwayat", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DompetColors.BlueAccent,
                        selectedTextColor = DompetColors.BlueAccent,
                        unselectedIconColor = DompetColors.BlackText,
                        unselectedTextColor = DompetColors.BlackText,
                        indicatorColor = DompetColors.BlueAccent.copy(alpha = 0.12f),
                    ),
                )
                NavigationBarItem(
                    selected = tabAktif == 2,
                    onClick = { tabAktif = 2 },
                    icon = { Icon(Icons.Rounded.Person, contentDescription = "Profil") },
                    label = { Text("Profil", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DompetColors.BlueAccent,
                        selectedTextColor = DompetColors.BlueAccent,
                        unselectedIconColor = DompetColors.BlackText,
                        unselectedTextColor = DompetColors.BlackText,
                        indicatorColor = DompetColors.BlueAccent.copy(alpha = 0.12f),
                    ),
                )
            }
        },
    ) { innerPadding ->
        when (tabAktif) {
            0 -> BerandaTab(
                modifier = Modifier.padding(innerPadding),
                profil = profil,
                transaksiTerbaru = transaksiTerbaru,
                loading = loading,
                pesanError = pesanError,
                onRefresh = { muatDataBeranda() },
                onSalinRekening = {
                    scope.launch {
                        snackbarHostState.showSnackbar("Nomor rekening berhasil disalin")
                    }
                },
                onKeTransfer = { nomor, nama -> mulaiTransfer(nomor, nama) },
                onKeTopUp = onKeTopUp,
                onKeAturPin = onKeAturPin,
                onKeRiwayat = { tabAktif = 1 },
                onKeProfil = { tabAktif = 2 },
            )
            1 -> HistoryScreen(
                modifier = Modifier.padding(innerPadding),
                repository = repository,
                refreshTrigger = refreshTrigger,
                onSesiHabis = onSesiHabis,
            )
            2 -> ProfileScreen(
                modifier = Modifier.padding(innerPadding),
                repository = repository,
                profil = profil,
                onKeAturPin = onKeAturPin,
                onSesiHabis = onSesiHabis,
                onLogout = {
                    repository.logout()
                    onSesiHabis()
                },
            )
        }
    }
}

@Composable
private fun BerandaTab(
    modifier: Modifier = Modifier,
    profil: UserResponse?,
    transaksiTerbaru: List<RiwayatTransaksiResponse>,
    loading: Boolean,
    pesanError: String?,
    onRefresh: () -> Unit,
    onSalinRekening: () -> Unit,
    onKeTransfer: (String?, String?) -> Unit,
    onKeTopUp: () -> Unit,
    onKeAturPin: () -> Unit,
    onKeRiwayat: () -> Unit,
    onKeProfil: () -> Unit,
) {
    // Daftar penerima unik dari transaksi TRANSFER KELUAR untuk bagian "Kirim Lagi"
    val penerimaTerakhir = remember(transaksiTerbaru) {
        transaksiTerbaru
            .filter {
                it.jenis.equals("TRANSFER", ignoreCase = true)
                        && it.arah.equals("KELUAR", ignoreCase = true)
            }
            .distinctBy { it.nomorRekeningPenerima }
            .take(6)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Halo,",
                        fontSize = 15.sp,
                        color = DompetColors.GreyText,
                    )
                    Text(
                        text = profil?.nama ?: "Memuat...",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DompetColors.BlackText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Muat ulang saldo",
                            tint = DompetColors.BlackText,
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    val inisial = profil?.nama?.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(DompetColors.PurplePrimary)
                            .clickable(onClick = onKeProfil),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = inisial,
                            color = DompetColors.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        if (loading && profil == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = DompetColors.PurplePrimary)
                }
            }
        } else {
            item {
                BankShaWalletCard(
                    nama = profil?.nama ?: "Pengguna",
                    nomorRekening = profil?.nomorRekening.orEmpty(),
                    saldo = profil?.saldo ?: BigDecimal.ZERO,
                    onSalinRekening = onSalinRekening,
                )
            }
        }

        if (profil != null && !profil.sudahAturPin) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DompetColors.PurplePrimary.copy(alpha = 0.1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onKeAturPin),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = DompetColors.PurplePrimary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Atur PIN Transaksi 6-Digit",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DompetColors.BlackText,
                            )
                            Text(
                                text = "Wajib diatur sebelum melakukan transfer. Ketuk di sini.",
                                fontSize = 12.sp,
                                color = DompetColors.GreyText,
                            )
                        }
                    }
                }
            }
        }

        if (!pesanError.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DompetColors.RedError.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = pesanError,
                        color = DompetColors.RedError,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        item {
            Column {
                Text(
                    text = "Layanan Cepat",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DompetColors.BlackText,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    QuickServiceButton(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        label = "Top Up",
                        onClick = onKeTopUp,
                    )
                    QuickServiceButton(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        label = "Transfer",
                        onClick = { onKeTransfer(null, null) },
                    )
                    QuickServiceButton(
                        icon = Icons.Rounded.History,
                        label = "Riwayat",
                        onClick = onKeRiwayat,
                    )
                    QuickServiceButton(
                        icon = Icons.Rounded.Person,
                        label = "Profil",
                        onClick = onKeProfil,
                    )
                }
            }
        }

        if (penerimaTerakhir.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = "Kirim Lagi",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DompetColors.BlackText,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(penerimaTerakhir, key = { it.nomorRekeningPenerima }) { item ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = DompetColors.White,
                                modifier = Modifier
                                    .width(114.dp)
                                    .clickable {
                                        onKeTransfer(item.nomorRekeningPenerima, item.namaPenerima)
                                    },
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 16.dp, horizontal = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(DompetColors.BlueAccent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = item.namaPenerima.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                            color = DompetColors.PurplePrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = item.namaPenerima,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DompetColors.BlackText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.nomorRekeningPenerima,
                                        fontSize = 10.sp,
                                        color = DompetColors.GreyText,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Transaksi Terbaru",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DompetColors.BlackText,
                    )
                    TextButton(onClick = onKeRiwayat) {
                        Text(
                            text = "Lihat Semua",
                            fontSize = 13.sp,
                            color = DompetColors.PurplePrimary,
                        )
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = DompetColors.White,
                ) {
                    if (transaksiTerbaru.isEmpty()) {
                        Text(
                            text = "Belum ada transaksi. Coba isi saldo lewat Top Up atau transfer ke rekening lain.",
                            color = DompetColors.GreyText,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(20.dp),
                        )
                    } else {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                            transaksiTerbaru.take(5).forEach { item ->
                                TransactionItemRow(item = item)
                            }
                        }
                    }
                }
            }
        }
    }
}
