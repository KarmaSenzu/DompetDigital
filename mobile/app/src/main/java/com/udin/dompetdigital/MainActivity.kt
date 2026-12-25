package com.udin.dompetdigital

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.udin.dompetdigital.data.local.PenerimaFavoritManager
import com.udin.dompetdigital.data.local.TokenManager
import com.udin.dompetdigital.data.remote.ApiClient
import com.udin.dompetdigital.data.remote.RealtimeNotifikasiClient
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.navigation.DompetNavHost
import com.udin.dompetdigital.ui.theme.DompetDigitalTheme
import com.udin.dompetdigital.util.NotifikasiManager

/**
 * Activity utama aplikasi Android DompetKu.
 * Menginisialisasi TokenManager (EncryptedSharedPreferences), PenerimaFavoritManager,
 * NotifikasiManager (Channel + Popup), ApiService (Retrofit), dan DompetRepository.
 */
class MainActivity : ComponentActivity() {

    private val izinNotifikasiLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        mintaIzinNotifikasiJikaPerlu()

        val tokenManager = TokenManager(applicationContext)
        val favoritManager = PenerimaFavoritManager(applicationContext)
        val notifikasiManager = NotifikasiManager(applicationContext)
        val apiService = ApiClient.buatService(tokenManager)
        val repository = DompetRepository(apiService, tokenManager)
        val realtimeNotifikasiClient = RealtimeNotifikasiClient(tokenManager)

        setContent {
            DompetDigitalTheme {
                DompetNavHost(
                    repository = repository,
                    favoritManager = favoritManager,
                    notifikasiManager = notifikasiManager,
                    realtimeNotifikasiClient = realtimeNotifikasiClient,
                )
            }
        }
    }

    private fun mintaIzinNotifikasiJikaPerlu() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val status = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            if (status != PackageManager.PERMISSION_GRANTED) {
                izinNotifikasiLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
