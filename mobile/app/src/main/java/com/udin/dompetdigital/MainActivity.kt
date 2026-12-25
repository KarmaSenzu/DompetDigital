package com.udin.dompetdigital

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.udin.dompetdigital.data.local.PenerimaFavoritManager
import com.udin.dompetdigital.data.local.TokenManager
import com.udin.dompetdigital.data.remote.ApiClient
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.navigation.DompetNavHost
import com.udin.dompetdigital.ui.theme.DompetDigitalTheme

/**
 * Activity utama aplikasi Android Dompet Digital.
 * Menginisialisasi TokenManager (EncryptedSharedPreferences), PenerimaFavoritManager, ApiService (Retrofit),
 * dan DompetRepository, lalu memasang seluruh UI Jetpack Compose melalui DompetNavHost.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val tokenManager = TokenManager(applicationContext)
        val favoritManager = PenerimaFavoritManager(applicationContext)
        val apiService = ApiClient.buatService(tokenManager)
        val repository = DompetRepository(apiService, tokenManager)

        setContent {
            DompetDigitalTheme {
                DompetNavHost(
                    repository = repository,
                    favoritManager = favoritManager,
                )
            }
        }
    }
}
