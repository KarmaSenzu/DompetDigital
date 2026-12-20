package com.udin.dompetdigital.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.udin.dompetdigital.data.remote.TransaksiResponse
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.screens.HomeScreen
import com.udin.dompetdigital.ui.screens.OnboardingScreen
import com.udin.dompetdigital.ui.screens.SignInScreen
import com.udin.dompetdigital.ui.screens.SignUpScreen
import com.udin.dompetdigital.ui.screens.SplashScreen
import com.udin.dompetdigital.ui.screens.TransferAmountScreen
import com.udin.dompetdigital.ui.screens.TransferSuccessScreen
import com.udin.dompetdigital.ui.screens.TransferTargetScreen

private object Rute {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val SIGN_IN = "sign_in"
    const val SIGN_UP = "sign_up"
    const val HOME = "home"
    const val TRANSFER_TARGET = "transfer_target"
    const val TRANSFER_AMOUNT = "transfer_amount"
    const val TRANSFER_SUCCESS = "transfer_success"
}

/**
 * Pengatur navigasi antar layar Jetpack Compose.
 * Menjaga alur autentikasi (Splash -> Onboarding/SignIn -> Home -> Transfer -> Success)
 * serta mengarahkan user kembali ke SignIn jika terjadi 401 SesiHabis.
 */
@Composable
fun DompetNavHost(repository: DompetRepository) {
    val navController = rememberNavController()
    var emailPenerimaTerpilih by remember { mutableStateOf<String?>(null) }
    var transaksiTerakhirSukses by remember { mutableStateOf<TransaksiResponse?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    fun keSignInBersih() {
        navController.navigate(Rute.SIGN_IN) {
            popUpTo(0) { inclusive = true }
        }
    }

    fun keHomeBersih() {
        refreshTrigger++
        navController.navigate(Rute.HOME) {
            popUpTo(0) { inclusive = true }
        }
    }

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
            )
        }

        composable(Rute.SIGN_UP) {
            SignUpScreen(
                repository = repository,
                onDaftarDanLoginSukses = { keHomeBersih() },
                onKeSignIn = { navController.navigate(Rute.SIGN_IN) },
            )
        }

        composable(Rute.HOME) {
            HomeScreen(
                repository = repository,
                refreshTrigger = refreshTrigger,
                onKeTransfer = { emailAwal ->
                    emailPenerimaTerpilih = emailAwal
                    if (emailAwal.isNullOrBlank()) {
                        navController.navigate(Rute.TRANSFER_TARGET)
                    } else {
                        navController.navigate(Rute.TRANSFER_AMOUNT)
                    }
                },
                onSesiHabis = { keSignInBersih() },
            )
        }

        composable(Rute.TRANSFER_TARGET) {
            TransferTargetScreen(
                repository = repository,
                emailAwal = emailPenerimaTerpilih,
                onKembali = { navController.popBackStack() },
                onLanjutNominal = { email ->
                    emailPenerimaTerpilih = email
                    navController.navigate(Rute.TRANSFER_AMOUNT)
                },
                onSesiHabis = { keSignInBersih() },
            )
        }

        composable(Rute.TRANSFER_AMOUNT) {
            val emailTujuan = emailPenerimaTerpilih.orEmpty()
            TransferAmountScreen(
                repository = repository,
                emailPenerima = emailTujuan,
                onKembali = { navController.popBackStack() },
                onTransferSukses = { transaksi ->
                    transaksiTerakhirSukses = transaksi
                    navController.navigate(Rute.TRANSFER_SUCCESS) {
                        popUpTo(Rute.HOME)
                    }
                },
                onSesiHabis = { keSignInBersih() },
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
}
