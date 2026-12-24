package com.udin.dompetdigital.data.repository

import com.udin.dompetdigital.data.local.TokenManager
import com.udin.dompetdigital.data.remote.ApiClient
import com.udin.dompetdigital.data.remote.ApiError
import com.udin.dompetdigital.data.remote.ApiService
import com.udin.dompetdigital.data.remote.AturPinRequest
import com.udin.dompetdigital.data.remote.CekRekeningResponse
import com.udin.dompetdigital.data.remote.HalamanResponse
import com.udin.dompetdigital.data.remote.LoginRequest
import com.udin.dompetdigital.data.remote.LupaPasswordRequest
import com.udin.dompetdigital.data.remote.PesanResponse
import com.udin.dompetdigital.data.remote.RegisterRequest
import com.udin.dompetdigital.data.remote.RegisterResponse
import com.udin.dompetdigital.data.remote.RiwayatTransaksiResponse
import com.udin.dompetdigital.data.remote.TopUpOrderResponse
import com.udin.dompetdigital.data.remote.TopUpRequest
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

    suspend fun lupaPassword(email: String): ApiResult<PesanResponse> = eksekusiPublik {
        apiService.lupaPassword(LupaPasswordRequest(email = email))
    }

    suspend fun ambilProfil(): ApiResult<UserResponse> = eksekusiTerproteksi {
        apiService.profilSaya()
    }

    suspend fun cekRekening(nomor: String): ApiResult<CekRekeningResponse> = eksekusiTerproteksi {
        apiService.cekRekening(nomor.trim())
    }

    suspend fun aturPinPertama(pin: String): ApiResult<PesanResponse> = eksekusiTerproteksi {
        apiService.aturPinPertama(AturPinRequest(pin))
    }

    suspend fun mintaGantiPin(): ApiResult<PesanResponse> = eksekusiTerproteksi {
        apiService.mintaGantiPin()
    }

    suspend fun mintaGantiPassword(): ApiResult<PesanResponse> = eksekusiTerproteksi {
        apiService.mintaGantiPassword()
    }

    suspend fun transfer(
        nomorRekeningPenerima: String,
        jumlah: BigDecimal,
        catatan: String?,
        pin: String,
    ): ApiResult<TransaksiResponse> {
        return try {
            val response = apiService.transfer(TransferRequest(nomorRekeningPenerima, jumlah, catatan, pin))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiResult.Sukses(body)
            } else if (response.code() == 401) {
                // Khusus endpoint transfer: 401 bisa berarti "PIN transaksi salah" (body JSON ApiError)
                // atau JWT expired (body kosong). Jangan hapus token jika pesan berasal dari PIN salah.
                val raw = response.errorBody()?.string().orEmpty()
                if (raw.isBlank()) {
                    tokenManager.hapusToken()
                    ApiResult.SesiHabis
                } else {
                    parseRawError(raw, 401)
                }
            } else {
                parseErrorBody(response)
            }
        } catch (e: IOException) {
            ApiResult.Gagal("Tidak dapat terhubung ke server. Pastikan backend menyala.")
        } catch (e: Exception) {
            ApiResult.Gagal("Terjadi kesalahan: ${e.localizedMessage ?: "tidak diketahui"}")
        }
    }

    suspend fun buatOrderTopUp(jumlah: BigDecimal, catatan: String?): ApiResult<TopUpOrderResponse> =
        eksekusiTerproteksi {
            apiService.buatOrderTopUp(TopUpRequest(jumlah = jumlah, catatan = catatan))
        }

    suspend fun daftarOrderTopUp(page: Int = 0, size: Int = 10): ApiResult<HalamanResponse<TopUpOrderResponse>> =
        eksekusiTerproteksi {
            apiService.daftarOrderTopUp(page = page, size = size)
        }

    suspend fun cekStatusTopUp(orderId: String): ApiResult<TopUpOrderResponse> =
        eksekusiTerproteksi {
            apiService.cekStatusTopUp(orderId)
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
        return parseRawError(raw, response.code())
    }

    private fun parseRawError(raw: String, statusCode: Int): ApiResult.Gagal {
        if (raw.isBlank()) {
            return ApiResult.Gagal("Permintaan gagal (kode $statusCode)")
        }
        return try {
            val error = ApiClient.gson.fromJson(raw, ApiError::class.java)
            ApiResult.Gagal(
                pesan = error?.pesan?.ifBlank { "Permintaan gagal" } ?: "Permintaan gagal",
                fieldErrors = error?.errors ?: emptyMap(),
            )
        } catch (_: Exception) {
            ApiResult.Gagal("Permintaan gagal (kode $statusCode)")
        }
    }
}
