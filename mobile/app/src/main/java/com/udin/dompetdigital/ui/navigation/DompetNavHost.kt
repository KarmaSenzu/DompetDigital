package com.udin.dompetdigital.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.udin.dompetdigital.data.local.PenerimaFavoritManager
import com.udin.dompetdigital.data.remote.RealtimeNotifikasiClient
import com.udin.dompetdigital.data.remote.TopUpOrderResponse
import com.udin.dompetdigital.data.remote.TransaksiResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.DompetFloatingNotificationPopup
import com.udin.dompetdigital.ui.screens.ForgotPasswordScreen
import com.udin.dompetdigital.ui.screens.HomeScreen
import com.udin.dompetdigital.ui.screens.OnboardingScreen
import com.udin.dompetdigital.ui.screens.PinScreen
import com.udin.dompetdigital.ui.screens.SignInScreen
import com.udin.dompetdigital.ui.screens.SignUpScreen
import com.udin.dompetdigital.ui.screens.SplashScreen
import com.udin.dompetdigital.ui.screens.TopUpCheckoutScreen
import com.udin.dompetdigital.ui.screens.TopUpScreen
import com.udin.dompetdigital.ui.screens.TransferAmountScreen
import com.udin.dompetdigital.ui.screens.TransferSuccessScreen
import com.udin.dompetdigital.ui.screens.TransferTargetScreen
import com.udin.dompetdigital.util.NotifikasiManager
import com.udin.dompetdigital.util.RupiahFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal

private object Rute {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val SIGN_IN = "sign_in"
    const val SIGN_UP = "sign_up"
    const val FORGOT_PASSWORD = "forgot_password"
    const val HOME = "home"
    const val ATUR_PIN = "atur_pin"
    const val TOP_UP = "top_up"
    const val TOP_UP_CHECKOUT = "top_up_checkout"
    const val TRANSFER_TARGET = "transfer_target"
    const val TRANSFER_AMOUNT = "transfer_amount"
    const val TRANSFER_PIN = "transfer_pin"
    const val TRANSFER_SUCCESS = "transfer_success"
}

/**
 * Pengatur navigasi antar layar Jetpack Compose.
 * Menjaga alur autentikasi, pengaturan PIN pertama kali, Top Up via iPaymu Direct Payment (VA & QRIS),
 * serta transfer memakai Nomor Rekening + konfirmasi PIN 6-digit.
 */
@Composable
fun DompetNavHost(
    repository: DompetRepository,
    favoritManager: PenerimaFavoritManager,
    notifikasiManager: NotifikasiManager,
    realtimeNotifikasiClient: RealtimeNotifikasiClient,
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val popupAktif by notifikasiManager.popupAktif.collectAsState()

    var nomorRekeningTerpilih by remember { mutableStateOf("") }
    var namaPenerimaTerpilih by remember { mutableStateOf("") }
    var jumlahTransferTerpilih by remember { mutableStateOf(BigDecimal.ZERO) }
    var catatanTransferTerpilih by remember { mutableStateOf<String?>(null) }
    var transaksiTerakhirSukses by remember { mutableStateOf<TransaksiResponse?>(null) }
    var orderTopUpAktif by remember { mutableStateOf<TopUpOrderResponse?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    fun keSignInBersih() {
        realtimeNotifikasiClient.hentikan()
        notifikasiManager.resetSaatLogout()
        navController.navigate(Rute.SIGN_IN) {
            popUpTo(0) { inclusive = true }
        }
    }

    fun mulaiStreamRealtimeJikaLogin() {
        if (!repository.sudahLogin()) return
        realtimeNotifikasiClient.pastikanTerhubung(
            scope = scope,
            onTransaksiMasuk = {
                withContext(Dispatchers.Main) {
                    repository.tandaiMutasiTerjadi()
                    val resProfil = repository.ambilProfil(paksaRefresh = true)
                    if (resProfil is ApiResult.SesiHabis) {
                        keSignInBersih()
                        return@withContext
                    }
                    when (val resRiwayat = repository.ambilRiwayat(page = 0, size = 10, paksaRefresh = true)) {
                        is ApiResult.Sukses -> notifikasiManager.periksaTransaksiBaru(
                            daftar = resRiwayat.data.data,
                            dariRealtime = true,
                        )
                        ApiResult.SesiHabis -> keSignInBersih()
                        is ApiResult.Gagal -> Unit
                    }
                }
            },
            onSesiHabis = {
                withContext(Dispatchers.Main) {
                    repository.logout()
                    keSignInBersih()
                }
            },
        )
    }

    fun keHomeBersih() {
        mulaiStreamRealtimeJikaLogin()
        refreshTrigger++
        navController.navigate(Rute.HOME) {
            popUpTo(0) { inclusive = true }
        }
    }

    LaunchedEffect(Unit) {
        mulaiStreamRealtimeJikaLogin()
    }

    DisposableEffect(Unit) {
        onDispose {
            realtimeNotifikasiClient.hentikan()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Rute.SPLASH,
        ) {
        composable(Rute.SPLASH) {
            SplashScreen(
                sudahLogin = repository.sudahLogin(),
                onKeHome = { keHomeBersih() },
                onKeOnboarding = {
                    navController.navigate(Rute.ONBOARDING) {
                        popUpTo(Rute.SPLASH) { inclusive = true }
                    }
                },
            )
        }

        composable(Rute.ONBOARDING) {
            OnboardingScreen(
                onKeSignUp = { navController.navigate(Rute.SIGN_UP) },
                onKeSignIn = { navController.navigate(Rute.SIGN_IN) },
            )
        }

        composable(Rute.SIGN_IN) {
            SignInScreen(
                repository = repository,
                onLoginSukses = { keHomeBersih() },
                onKeSignUp = { navController.navigate(Rute.SIGN_UP) },
                onKeLupaPassword = { navController.navigate(Rute.FORGOT_PASSWORD) },
            )
        }

        composable(Rute.SIGN_UP) {
            SignUpScreen(
                repository = repository,
                onDaftarDanLoginSukses = { keHomeBersih() },
                onKeSignIn = { navController.navigate(Rute.SIGN_IN) },
            )
        }

        composable(Rute.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                repository = repository,
                onKembali = { navController.popBackStack() },
            )
        }

        composable(Rute.HOME) {
            HomeScreen(
                repository = repository,
                favoritManager = favoritManager,
                notifikasiManager = notifikasiManager,
                refreshTrigger = refreshTrigger,
                onKeTransfer = { nomorRekening, nama ->
                    nomorRekeningTerpilih = nomorRekening.orEmpty()
                    namaPenerimaTerpilih = nama.orEmpty()
                    if (nomorRekening.isNullOrBlank()) {
                        navController.navigate(Rute.TRANSFER_TARGET)
                    } else {
                        navController.navigate(Rute.TRANSFER_AMOUNT)
                    }
                },
                onKeTopUp = { navController.navigate(Rute.TOP_UP) },
                onKeAturPin = { navController.navigate(Rute.ATUR_PIN) },
                onSesiHabis = { keSignInBersih() },
            )
        }

        composable(Rute.ATUR_PIN) {
            var loading by remember { mutableStateOf(false) }
            var pesanError by remember { mutableStateOf<String?>(null) }

            PinScreen(
                judul = "Atur PIN Transaksi",
                subjudul = "Masukkan 6 digit angka untuk PIN transaksi pertamamu",
                loading = loading,
                pesanError = pesanError,
                onPinLengkap = { pin ->
                    loading = true
                    pesanError = null
                    scope.launch {
                        when (val hasil = repository.aturPinPertama(pin)) {
                            is ApiResult.Sukses -> keHomeBersih()
                            is ApiResult.Gagal -> pesanError = hasil.pesan
                            ApiResult.SesiHabis -> keSignInBersih()
                        }
                        loading = false
                    }
                },
                onKembali = { navController.popBackStack() },
            )
        }

        composable(Rute.TOP_UP) {
            TopUpScreen(
                repository = repository,
                onKembali = { navController.popBackStack() },
                onOrderDibuat = { order ->
                    orderTopUpAktif = order
                    navController.navigate(Rute.TOP_UP_CHECKOUT)
                },
                onSesiHabis = { keSignInBersih() },
            )
        }

        composable(Rute.TOP_UP_CHECKOUT) {
            val order = orderTopUpAktif
            if (order != null) {
                TopUpCheckoutScreen(
                    repository = repository,
                    orderAwal = order,
                    onPembayaranBerhasil = { orderSukses ->
                        val jumlahText = RupiahFormatter.format(orderSukses.jumlah)
                        val viaText = orderSukses.metodePembayaran ?: orderSukses.channelPembayaran ?: "iPaymu"
                        notifikasiManager.tampilkanNotifikasiLangsung(
                            judul = "Top Up Saldo Berhasil!",
                            pesan = "+ $jumlahText telah ditambahkan ke rekeningmu via $viaText",
                            positif = true,
                        )
                    },
                    onKembaliBeranda = { keHomeBersih() },
                    onKembali = { navController.popBackStack() },
                    onSesiHabis = { keSignInBersih() },
                )
            }
        }

        composable(Rute.TRANSFER_TARGET) {
            TransferTargetScreen(
                repository = repository,
                favoritManager = favoritManager,
                nomorRekeningAwal = nomorRekeningTerpilih,
                onKembali = { navController.popBackStack() },
                onLanjutNominal = { nomorRekening, namaPenerima ->
                    nomorRekeningTerpilih = nomorRekening
                    namaPenerimaTerpilih = namaPenerima
                    navController.navigate(Rute.TRANSFER_AMOUNT)
                },
                onSesiHabis = { keSignInBersih() },
            )
        }

        composable(Rute.TRANSFER_AMOUNT) {
            TransferAmountScreen(
                nomorRekeningPenerima = nomorRekeningTerpilih,
                namaPenerima = namaPenerimaTerpilih.ifBlank { "Penerima" },
                onKembali = { navController.popBackStack() },
                onLanjutPin = { jumlah, catatan ->
                    jumlahTransferTerpilih = jumlah
                    catatanTransferTerpilih = catatan
                    navController.navigate(Rute.TRANSFER_PIN)
                },
            )
        }

        composable(Rute.TRANSFER_PIN) {
            var loading by remember { mutableStateOf(false) }
            var pesanError by remember { mutableStateOf<String?>(null) }

            PinScreen(
                judul = "Masukkan PIN",
                subjudul = "Konfirmasi transfer ke $namaPenerimaTerpilih",
                loading = loading,
                pesanError = pesanError,
                onPinLengkap = { pin ->
                    loading = true
                    pesanError = null
                    scope.launch {
                        val hasil = repository.transfer(
                            nomorRekeningPenerima = nomorRekeningTerpilih,
                            jumlah = jumlahTransferTerpilih,
                            catatan = catatanTransferTerpilih,
                            pin = pin,
                        )
                        when (hasil) {
                            is ApiResult.Sukses -> {
                                transaksiTerakhirSukses = hasil.data
                                notifikasiManager.tampilkanNotifikasiLangsung(
                                    judul = "Transfer Berhasil!",
                                    pesan = "${RupiahFormatter.format(hasil.data.jumlah)} terkirim ke ${hasil.data.namaPenerima}",
                                    positif = false,
                                )
                                navController.navigate(Rute.TRANSFER_SUCCESS) {
                                    popUpTo(Rute.HOME)
                                }
                            }
                            is ApiResult.Gagal -> pesanError = hasil.pesan
                            ApiResult.SesiHabis -> keSignInBersih()
                        }
                        loading = false
                    }
                },
                onKembali = { navController.popBackStack() },
            )
        }

        composable(Rute.TRANSFER_SUCCESS) {
            val transaksi = transaksiTerakhirSukses
            if (transaksi != null) {
                TransferSuccessScreen(
                    transaksi = transaksi,
                    onKembaliBeranda = { keHomeBersih() },
                )
            }
        }
        }

        DompetFloatingNotificationPopup(
            popup = popupAktif,
            onTutup = { notifikasiManager.tutupPopup() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}
