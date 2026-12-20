package com.udin.dompetdigital.data.remote

import com.google.gson.Gson
import com.udin.dompetdigital.BuildConfig
import com.udin.dompetdigital.data.local.TokenManager
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Pembuat instance Retrofit & OkHttpClient.
 * Tugas AuthInterceptor: menyisipkan header "Authorization: Bearer <token>" ke setiap request terproteksi,
 * kecuali endpoint publik /api/auth/register dan /api/auth/login.
 */
object ApiClient {

    val gson = Gson()

    fun buatService(tokenManager: TokenManager): ApiService {
        val authInterceptor = Interceptor { chain ->
            val original = chain.request()
            val path = original.url.encodedPath
            val token = tokenManager.ambilToken()

            val requestBaru = if (!path.startsWith("/api/auth/") && !token.isNullOrBlank()) {
                original.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                original
            }
            chain.proceed(requestBaru)
        }

        val logging = HttpLoggingInterceptor().apply {
            // Hanya aktifkan body logging di build DEBUG; redact Authorization agar token tidak tercetak ke Logcat
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("Authorization")
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiService::class.java)
    }
}
