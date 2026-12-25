package com.udin.dompetdigital.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.udin.dompetdigital.R
import com.udin.dompetdigital.data.local.PenerimaFavoritManager
import com.udin.dompetdigital.data.remote.RiwayatTransaksiResponse
import com.udin.dompetdigital.data.remote.UserResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.BankShaWalletCard
import com.udin.dompetdigital.ui.components.DompetNavyCurvedHeader
import com.udin.dompetdigital.ui.components.DompetNotifikasiPopupDialog
import com.udin.dompetdigital.ui.components.QuickServiceButton
import com.udin.dompetdigital.ui.components.TransactionItemRow
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.NotifikasiManager
import kotlinx.coroutines.launch
import java.math.BigDecimal

/**
 * Layar utama DompetKu dengan 3 tab (Beranda, Riwayat, Profil) bertema mewah Navy-Gold.
 * Header lengkung Navy + batik emas, kartu saldo dengan hide/show & copy rekening,
 * layanan cepat 4 kartu putih, dan bottom bar Navy dengan indikator emas aktif.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    repository: DompetRepository,
    favoritManager: PenerimaFavoritManager,
    notifikasiManager: NotifikasiManager,
    refreshTrigger: Int,
    onKeTransfer: (nomorRekeningAwal: String?, namaAwal: String?) -> Unit,
    onKeTopUp: () -> Unit,
    onKeAturPin: () -> Unit,
    onSesiHabis: () -> Unit,
) {
    var tabAktif by remember { mutableIntStateOf(0) }
    val profil by repository.profilState.collectAsState()
    val transaksiTerbaru by repository.riwayatState.collectAsState()
    val terakhirDibacaId by notifikasiManager.terakhirDibacaId.collectAsState()
    val jumlahBelumDibaca = remember(transaksiTerbaru, terakhirDibacaId) {
        notifikasiManager.hitungBelumDibaca(transaksiTerbaru)
    }
    var sedangRefreshManual by remember { mutableStateOf(false) }
    var loadingAwal by remember { mutableStateOf(profil == null) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    var tampilNotifikasi by remember { mutableStateOf(false) }
    val saveableStateHolder = rememberSaveableStateHolder()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var terakhirSinkronMs by remember { mutableLongStateOf(0L) }

    fun muatDataBeranda(paksaRefresh: Boolean = false, tampilkanIndikatorRefresh: Boolean = false) {
        if (profil == null) loadingAwal = true
        if (tampilkanIndikatorRefresh) sedangRefreshManual = true
        pesanError = null
        terakhirSinkronMs = System.currentTimeMillis()
        scope.launch {
            when (val resProfil = repository.ambilProfil(paksaRefresh = paksaRefresh)) {
                is ApiResult.Sukses -> Unit
                is ApiResult.Gagal -> if (profil == null || tampilkanIndikatorRefresh) pesanError = resProfil.pesan
                ApiResult.SesiHabis -> {
                    onSesiHabis()
                    return@launch
                }
            }

            when (val resRiwayat = repository.ambilRiwayat(page = 0, size = 10, paksaRefresh = paksaRefresh)) {
                is ApiResult.Sukses -> notifikasiManager.periksaTransaksiBaru(resRiwayat.data.data)
                is ApiResult.Gagal -> if (pesanError == null && (transaksiTerbaru.isEmpty() || tampilkanIndikatorRefresh)) {
                    pesanError = resRiwayat.pesan
                }
                ApiResult.SesiHabis -> {
                    onSesiHabis()
                    return@launch
                }
            }
            loadingAwal = false
            sedangRefreshManual = false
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
        muatDataBeranda(paksaRefresh = false, tampilkanIndikatorRefresh = false)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val lewatJedaMinimal = (System.currentTimeMillis() - terakhirSinkronMs) > 2_000L
                if (terakhirSinkronMs > 0L && lewatJedaMinimal) {
                    muatDataBeranda(paksaRefresh = true, tampilkanIndikatorRefresh = false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        containerColor = DompetColors.LightBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            DompetNavyBottomBar(
                tabAktif = tabAktif,
                onPilihTab = { tabAktif = it },
            )
        },
    ) { innerPadding ->
        saveableStateHolder.SaveableStateProvider(key = tabAktif) {
            when (tabAktif) {
                0 -> BerandaTab(
                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                    profil = profil,
                    transaksiTerbaru = transaksiTerbaru,
                    favoritManager = favoritManager,
                    loadingAwal = loadingAwal && profil == null,
                    sedangRefreshManual = sedangRefreshManual,
                    jumlahNotifBelumDibaca = jumlahBelumDibaca,
                    pesanError = pesanError,
                    onRefresh = { muatDataBeranda(paksaRefresh = true, tampilkanIndikatorRefresh = true) },
                    onBukaNotifikasi = { tampilNotifikasi = true },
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

    if (tampilNotifikasi) {
        DompetNotifikasiPopupDialog(
            daftarTransaksi = transaksiTerbaru,
            terakhirDibacaId = terakhirDibacaId,
            onTandaiSemuaDibaca = { notifikasiManager.tandaiSemuaDibaca(transaksiTerbaru) },
            onTutup = { tampilNotifikasi = false },
        )
    }
}

@Composable
private fun DompetNavyBottomBar(
    tabAktif: Int,
    onPilihTab: (Int) -> Unit,
) {
    Surface(
        color = DompetColors.NavyDark,
        shadowElevation = 12.dp,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                DompetColors.NavyDark,
                                DompetColors.GoldBright.copy(alpha = 0.8f),
                                DompetColors.NavyDark,
                            ),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ItemBottomNav(
                    icon = Icons.Rounded.Home,
                    label = "Beranda",
                    aktif = tabAktif == 0,
                    onClick = { onPilihTab(0) },
                )
                ItemBottomNav(
                    icon = Icons.Rounded.History,
                    label = "Riwayat",
                    aktif = tabAktif == 1,
                    onClick = { onPilihTab(1) },
                )
                ItemBottomNav(
                    icon = Icons.Rounded.Person,
                    label = "Profil",
                    aktif = tabAktif == 2,
                    onClick = { onPilihTab(2) },
                )
            }
        }
    }
}

@Composable
private fun ItemBottomNav(
    icon: ImageVector,
    label: String,
    aktif: Boolean,
    onClick: () -> Unit,
) {
    val warna = if (aktif) DompetColors.GoldBright else DompetColors.White.copy(alpha = 0.65f)
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = warna,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = warna,
            fontSize = 11.sp,
            fontWeight = if (aktif) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BerandaTab(
    modifier: Modifier = Modifier,
    profil: UserResponse?,
    transaksiTerbaru: List<RiwayatTransaksiResponse>,
    favoritManager: PenerimaFavoritManager,
    loadingAwal: Boolean,
    sedangRefreshManual: Boolean,
    jumlahNotifBelumDibaca: Int,
    pesanError: String?,
    onRefresh: () -> Unit,
    onBukaNotifikasi: () -> Unit,
    onSalinRekening: () -> Unit,
    onKeTransfer: (String?, String?) -> Unit,
    onKeTopUp: () -> Unit,
    onKeAturPin: () -> Unit,
    onKeRiwayat: () -> Unit,
    onKeProfil: () -> Unit,
) {
    val listState = rememberLazyListState()
    val penerimaTerakhir = remember(transaksiTerbaru, profil) {
        val favorit = favoritManager.ambilSemua().map {
            Triple(it.nomorRekening, it.nama, true)
        }
        val nomorFavorit = favorit.map { it.first }.toSet()
        val terbaru = transaksiTerbaru
            .filter {
                it.jenis.equals("TRANSFER", ignoreCase = true)
                        && it.arah.equals("KELUAR", ignoreCase = true)
                        && !nomorFavorit.contains(it.nomorRekeningPenerima)
            }
            .distinctBy { it.nomorRekeningPenerima }
            .map { Triple(it.nomorRekeningPenerima, it.namaPenerima, false) }
        (favorit + terbaru).take(8)
    }

    PullToRefreshBox(
        isRefreshing = sedangRefreshManual,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        // Ornamen batik emas halus di pojok kanan bawah latar terang
        Image(
            painter = painterResource(id = R.drawable.ornament_batik_corner_br),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(165.dp)
                .alpha(0.18f),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    DompetNavyCurvedHeader(
                        tinggi = 258.dp,
                        tampilkanBatikKiriAtas = true,
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 24.dp)
                            .padding(top = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Halo,",
                                    fontSize = 14.sp,
                                    color = DompetColors.White.copy(alpha = 0.78f),
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = profil?.nama ?: "Memuat...",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DompetColors.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_dompetku_gold),
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onBukaNotifikasi) {
                                    if (jumlahNotifBelumDibaca > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = DompetColors.GoldPrimary) {
                                                    Text(
                                                        text = if (jumlahNotifBelumDibaca > 9) "9+" else jumlahNotifBelumDibaca.toString(),
                                                        color = DompetColors.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Notifications,
                                                contentDescription = "Notifikasi",
                                                tint = DompetColors.White,
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Notifications,
                                            contentDescription = "Notifikasi",
                                            tint = DompetColors.White,
                                        )
                                    }
                                }
                                IconButton(onClick = onRefresh) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Muat ulang saldo",
                                        tint = DompetColors.White,
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                val inisial = profil?.nama?.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(DompetColors.GoldPrimary)
                                        .clickable(onClick = onKeProfil),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = inisial,
                                        color = DompetColors.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        if (loadingAwal) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(214.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = DompetColors.GoldBright)
                            }
                        } else {
                            BankShaWalletCard(
                                nama = profil?.nama ?: "Pengguna",
                                nomorRekening = profil?.nomorRekening.orEmpty(),
                                saldo = profil?.saldo ?: BigDecimal.ZERO,
                                onSalinRekening = onSalinRekening,
                            )
                        }
                    }
                }
            }

            if (profil != null && !profil.sudahAturPin) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DompetColors.GoldSoftBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .clickable(onClick = onKeAturPin),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = DompetColors.GoldDark,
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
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
                Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                    Text(
                        text = "Layanan Cepat",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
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
                    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                        Text(
                            text = "Kirim Lagi",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = DompetColors.BlackText,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(penerimaTerakhir, key = { it.first }) { (nomorRek, namaPenerima, adalahFavorit) ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = DompetColors.White,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .width(114.dp)
                                        .clickable {
                                            onKeTransfer(nomorRek, namaPenerima)
                                        },
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Box(
                                            modifier = Modifier.size(46.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (adalahFavorit) DompetColors.GoldSoftBg
                                                        else DompetColors.NavyPrimary.copy(alpha = 0.08f)
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = namaPenerima.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                                    color = if (adalahFavorit) DompetColors.GoldDark else DompetColors.NavyPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 17.sp,
                                                )
                                            }
                                            if (adalahFavorit) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Bookmark,
                                                    contentDescription = "Favorit",
                                                    tint = DompetColors.GoldPrimary,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(16.dp),
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = namaPenerima,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DompetColors.BlackText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = nomorRek,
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
                Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Transaksi Terbaru",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = DompetColors.BlackText,
                        )
                        TextButton(onClick = onKeRiwayat) {
                            Text(
                                text = "Lihat Semua",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DompetColors.GoldDark,
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(6.dp, RoundedCornerShape(20.dp), spotColor = DompetColors.NavyDark.copy(alpha = 0.08f)),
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
                                val limaTerakhir = transaksiTerbaru.take(5)
                                limaTerakhir.forEachIndexed { index, item ->
                                    TransactionItemRow(item = item)
                                    if (index < limaTerakhir.lastIndex) {
                                        HorizontalDivider(color = DompetColors.BorderSubtle)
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
