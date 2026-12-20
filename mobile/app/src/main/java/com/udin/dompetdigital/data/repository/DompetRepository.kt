package com.udin.dompetdigital.data.repository

import com.udin.dompetdigital.data.local.TokenManager
import com.udin.dompetdigital.data.remote.ApiClient
import com.udin.dompetdigital.data.remote.ApiError
import com.udin.dompetdigital.data.remote.ApiService
import com.udin.dompetdigital.data.remote.HalamanResponse
import com.udin.dompetdigital.data.remote.LoginRequest
import com.udin.dompetdigital.data.remote.RegisterRequest
import com.udin.dompetdigital.data.remote.RegisterResponse
import com.udin.dompetdigital.data.remote.RiwayatTransaksiResponse
import com.udin.dompetdigital.data.remote.TransaksiResponse
import com.udin.dompetdigital.data.remote.TransferRequest
import com.udin.dompetdigital.data.remote.UserResponse
import retrofit2.Response
import java.io.IOException
import java.math.BigDecimal

/**
 * Pembungkus hasil pemanggilan API agar UI mudah membedakan Sukses, Error (beserta rincian per-field),
 * dan Unauthorized (401 -> token habis/tidak valid, harus kembali ke layar Login).
 */
sealed interface ApiResult<out T> {
    data class Sukses<T>(val data: T) : ApiResult<T>
    data class Gagal(
        val pesan: String,
        val fieldErrors: Map<String, String> = emptyMap(),
    ) : ApiResult<Nothing>
    data object SesiHabis : ApiResult<Nothing>
}

/**
 * Repository tunggal penghubung antara UI Jetpack Compose dengan REST API (ApiService) & TokenManager.
 * Memastikan aturan di docs/api-contract.md terpenuhi, termasuk penanganan 401 dengan body kosong
 * pada endpoint terproteksi agar aplikasi tidak crash saat parsing JSON error.
 */
class DompetRepository(
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
) {

    fun sudahLogin(): Boolean = !tokenManager.ambilToken().isNullOrBlank()

    fun logout() {
        tokenManager.hapusToken()
    }

    suspend fun register(nama: String, email: String, password: String): ApiResult<RegisterResponse> {
        return eksekusiPublik {
            apiService.register(RegisterRequest(nama = nama, email = email, password = password))
        }
    }

    suspend fun login(email: String, password: String): ApiResult<Unit> {
        return when (val hasil = eksekusiPublik { apiService.login(LoginRequest(email, password)) }) {
            is ApiResult.Sukses -> {
                tokenManager.simpanToken(hasil.data.token)
                ApiResult.Sukses(Unit)
            }
            is ApiResult.Gagal -> hasil
            ApiResult.SesiHabis -> ApiResult.Gagal("Email atau password salah")
        }
    }

    suspend fun ambilProfil(): ApiResult<UserResponse> = eksekusiTerproteksi {
        apiService.profilSaya()
    }

    suspend fun transfer(
        emailPenerima: String,
        jumlah: BigDecimal,
        catatan: String?,
    ): ApiResult<TransaksiResponse> = eksekusiTerproteksi {
        apiService.transfer(TransferRequest(emailPenerima, jumlah, catatan))
    }

    suspend fun ambilRiwayat(page: Int, size: Int = 10): ApiResult<HalamanResponse<RiwayatTransaksiResponse>> =
        eksekusiTerproteksi {
            apiService.riwayatTransaksi(page = page, size = size)
        }

    private suspend fun <T> eksekusiPublik(call: suspend () -> Response<T>): ApiResult<T> {
        return try {
            val response = call()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiResult.Sukses(body)
            } else {
                parseErrorBody(response)
            }
        } catch (e: IOException) {
            ApiResult.Gagal("Tidak dapat terhubung ke server. Pastikan backend menyala.")
        } catch (e: Exception) {
            ApiResult.Gagal("Terjadi kesalahan: ${e.localizedMessage ?: "tidak diketahui"}")
        }
    }

    private suspend fun <T> eksekusiTerproteksi(call: suspend () -> Response<T>): ApiResult<T> {
        return try {
            val response = call()
            // Penting sesuai docs/api-contract.md: cek 401 sebelum parse errorBody karena endpoint terproteksi
            // bisa membalas 401 dengan body kosong dari SecurityConfig/JwtFilter.
            if (response.code() == 401) {
                tokenManager.hapusToken()
                return ApiResult.SesiHabis
            }
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiResult.Sukses(body)
            } else {
                parseErrorBody(response)
            }
        } catch (e: IOException) {
            ApiResult.Gagal("Tidak dapat terhubung ke server. Pastikan backend menyala.")
        } catch (e: Exception) {
            ApiResult.Gagal("Terjadi kesalahan: ${e.localizedMessage ?: "tidak diketahui"}")
        }
    }

    private fun <T> parseErrorBody(response: Response<T>): ApiResult.Gagal {
        val raw = response.errorBody()?.string().orEmpty()
        if (raw.isBlank()) {
            return ApiResult.Gagal("Permintaan gagal (kode ${response.code()})")
        }
        return try {
            val error = ApiClient.gson.fromJson(raw, ApiError::class.java)
            ApiResult.Gagal(
                pesan = error?.pesan?.ifBlank { "Permintaan gagal" } ?: "Permintaan gagal",
                fieldErrors = error?.errors ?: emptyMap(),
            )
        } catch (_: Exception) {
            ApiResult.Gagal("Permintaan gagal (kode ${response.code()})")
        }
    }
}
