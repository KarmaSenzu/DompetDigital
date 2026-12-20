package com.udin.dompetdigital.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Pengelola penyimpanan JWT Bearer token secara aman di perangkat Android.
 * Memakai EncryptedSharedPreferences dengan MasterKey AES256_GCM dari Android Keystore,
 * sehingga token tidak tersimpan dalam teks biasa.
 * Dipakai oleh: ApiClient (AuthInterceptor), DompetRepository, dan DompetNavHost.
 */
class TokenManager(context: Context) {

    private val prefs: SharedPreferences = buatEncryptedPrefs(context.applicationContext)

    private fun buatEncryptedPrefs(appContext: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            appContext,
            NAMA_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    /** Menyimpan token JWT setelah login berhasil. */
    fun simpanToken(token: String) {
        prefs.edit().putString(KUNCI_TOKEN, token).apply()
    }

    /** Mengambil token JWT yang tersimpan, atau null jika belum login / sudah logout. */
    fun ambilToken(): String? = prefs.getString(KUNCI_TOKEN, null)

    /** Menghapus token JWT saat user logout atau saat token ditolak 401 oleh backend. */
    fun hapusToken() {
        prefs.edit().remove(KUNCI_TOKEN).apply()
    }

    companion object {
        private const val NAMA_FILE = "dompet_digital_secure_prefs"
        private const val KUNCI_TOKEN = "jwt_token"
    }
}
