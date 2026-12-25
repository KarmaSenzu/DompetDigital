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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
 * Repository tunggal (Single Source of Truth) penghubung antara UI Jetpack Compose dengan REST API
 * dan TokenManager. Menyimpan cache in-memory berbasis StateFlow (SWR TTL 30 detik + invalidasi mutasi)
 * agar perpindahan tab Beranda/Riwayat/Profil & layar lain terasa instan tanpa loading berulang.
 */
class DompetRepository(
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
) {

    private val _profilState = MutableStateFlow<UserResponse?>(null)
    val profilState: StateFlow<UserResponse?> = _profilState.asStateFlow()

    private val _riwayatState = MutableStateFlow<List<RiwayatTransaksiResponse>>(emptyList())
    val riwayatState: StateFlow<List<RiwayatTransaksiResponse>> = _riwayatState.asStateFlow()

    private val _riwayatHalamanSaatIni = MutableStateFlow(0)
    val riwayatHalamanSaatIni: StateFlow<Int> = _riwayatHalamanSaatIni.asStateFlow()

    private val _riwayatAdaBerikutnya = MutableStateFlow(false)
    val riwayatAdaBerikutnya: StateFlow<Boolean> = _riwayatAdaBerikutnya.asStateFlow()

    private val _orderPendingState = MutableStateFlow<List<TopUpOrderResponse>>(emptyList())
    val orderPendingState: StateFlow<List<TopUpOrderResponse>> = _orderPendingState.asStateFlow()

    private var waktuProfilMs: Long = 0L
    private var waktuRiwayatMs: Long = 0L
    private var waktuOrderMs: Long = 0L

    fun sudahLogin(): Boolean = !tokenManager.ambilToken().isNullOrBlank()

    fun logout() {
        tokenManager.hapusToken()
        bersihkanCache()
    }

    /** Menghapus seluruh cache in-memory saat logout, ganti akun, atau 401 SesiHabis. */
    private fun bersihkanCache() {
        _profilState.value = null
        _riwayatState.value = emptyList()
        _riwayatHalamanSaatIni.value = 0
        _riwayatAdaBerikutnya.value = false
        _orderPendingState.value = emptyList()
        tandaiMutasiTerjadi()
    }

    /** Menandai data perlu disinkronkan di background pada pembacaan berikutnya tanpa menghapus UI lama. */
    fun tandaiMutasiTerjadi() {
        waktuProfilMs = 0L
        waktuRiwayatMs = 0L
        waktuOrderMs = 0L
    }

    private fun masihSegar(terakhirDiambilMs: Long): Boolean {
        return terakhirDiambilMs > 0L && (System.currentTimeMillis() - terakhirDiambilMs) < CACHE_TTL_MS
    }

    suspend fun register(nama: String, email: String, password: String): ApiResult<RegisterResponse> {
        return eksekusiPublik {
            apiService.register(RegisterRequest(nama = nama, email = email, password = password))
        }
    }

    suspend fun login(email: String, password: String): ApiResult<Unit> {
        return when (val hasil = eksekusiPublik { apiService.login(LoginRequest(email, password)) }) {
            is ApiResult.Sukses -> {
                bersihkanCache()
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

    suspend fun ambilProfil(paksaRefresh: Boolean = false): ApiResult<UserResponse> {
        val cache = _profilState.value
        if (!paksaRefresh && cache != null && masihSegar(waktuProfilMs)) {
            return ApiResult.Sukses(cache)
        }

        val hasil = eksekusiTerproteksi { apiService.profilSaya() }
        if (hasil is ApiResult.Sukses) {
            _profilState.value = hasil.data
            waktuProfilMs = System.currentTimeMillis()
        }
        return hasil
    }

    suspend fun cekRekening(nomor: String): ApiResult<CekRekeningResponse> = eksekusiTerproteksi {
        apiService.cekRekening(nomor.trim())
    }

    suspend fun aturPinPertama(pin: String): ApiResult<PesanResponse> {
        val hasil = eksekusiTerproteksi { apiService.aturPinPertama(AturPinRequest(pin)) }
        if (hasil is ApiResult.Sukses) {
            _profilState.value = _profilState.value?.copy(sudahAturPin = true)
            waktuProfilMs = 0L
        }
        return hasil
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
                // Write-through ke cache agar Beranda langsung akurat sebelum sync background selesai
                _profilState.value = _profilState.value?.let { profil ->
                    profil.copy(saldo = profil.saldo.subtract(jumlah))
                }
                val itemBaru = RiwayatTransaksiResponse(
                    id = body.id,
                    jenis = body.jenis,
                    arah = "KELUAR",
                    nomorRekeningPengirim = body.nomorRekeningPengirim,
                    namaPengirim = body.namaPengirim,
                    nomorRekeningPenerima = body.nomorRekeningPenerima,
                    namaPenerima = body.namaPenerima,
                    jumlah = body.jumlah,
                    catatan = body.catatan,
                    status = body.status,
                    dibuatPada = body.dibuatPada,
                )
                _riwayatState.value = listOf(itemBaru) + _riwayatState.value.filterNot { it.id == itemBaru.id }
                tandaiMutasiTerjadi()
                ApiResult.Sukses(body)
            } else if (response.code() == 401) {
                val raw = response.errorBody()?.string().orEmpty()
                if (raw.isBlank()) {
                    logout()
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

    suspend fun buatOrderTopUp(
        jumlah: BigDecimal,
        catatan: String?,
        metodePembayaran: String,
        channelPembayaran: String,
    ): ApiResult<TopUpOrderResponse> {
        val hasil = eksekusiTerproteksi {
            apiService.buatOrderTopUp(
                TopUpRequest(
                    jumlah = jumlah,
                    catatan = catatan,
                    metodePembayaran = metodePembayaran,
                    channelPembayaran = channelPembayaran,
                )
            )
        }
        if (hasil is ApiResult.Sukses) {
            val baru = hasil.data
            _orderPendingState.value = listOf(baru) + _orderPendingState.value.filterNot { it.orderId == baru.orderId }
            waktuOrderMs = System.currentTimeMillis()
        }
        return hasil
    }

    suspend fun daftarOrderTopUp(
        page: Int = 0,
        size: Int = 10,
        paksaRefresh: Boolean = false,
    ): ApiResult<HalamanResponse<TopUpOrderResponse>> {
        if (page == 0 && !paksaRefresh && masihSegar(waktuOrderMs)) {
            val cached = _orderPendingState.value
            return ApiResult.Sukses(
                HalamanResponse(
                    data = cached,
                    halaman = 0,
                    ukuran = size,
                    totalData = cached.size.toLong(),
                    totalHalaman = 1,
                    adaBerikutnya = false,
                )
            )
        }

        val hasil = eksekusiTerproteksi { apiService.daftarOrderTopUp(page = page, size = size) }
        if (hasil is ApiResult.Sukses && page == 0) {
            _orderPendingState.value = hasil.data.data.filter { it.status.equals("PENDING", ignoreCase = true) }
            waktuOrderMs = System.currentTimeMillis()
        }
        return hasil
    }

    suspend fun cekStatusTopUp(orderId: String): ApiResult<TopUpOrderResponse> {
        val hasil = eksekusiTerproteksi { apiService.cekStatusTopUp(orderId) }
        if (hasil is ApiResult.Sukses) {
            val order = hasil.data
            if (!order.status.equals("PENDING", ignoreCase = true)) {
                _orderPendingState.value = _orderPendingState.value.filterNot { it.orderId == order.orderId }
                if (order.status.equals("BERHASIL", ignoreCase = true)) {
                    tandaiMutasiTerjadi()
                }
            }
        }
        return hasil
    }

    suspend fun ambilRiwayat(
        page: Int,
        size: Int = 10,
        paksaRefresh: Boolean = false,
    ): ApiResult<HalamanResponse<RiwayatTransaksiResponse>> {
        val cache = _riwayatState.value
        if (page == 0 && !paksaRefresh && cache.isNotEmpty() && masihSegar(waktuRiwayatMs)) {
            return ApiResult.Sukses(
                HalamanResponse(
                    data = cache,
                    halaman = _riwayatHalamanSaatIni.value,
                    ukuran = size,
                    totalData = cache.size.toLong(),
                    totalHalaman = _riwayatHalamanSaatIni.value + if (_riwayatAdaBerikutnya.value) 2 else 1,
                    adaBerikutnya = _riwayatAdaBerikutnya.value,
                )
            )
        }

        val hasil = eksekusiTerproteksi { apiService.riwayatTransaksi(page = page, size = size) }
        if (hasil is ApiResult.Sukses) {
            val halaman = hasil.data
            if (page == 0) {
                _riwayatState.value = halaman.data
                waktuRiwayatMs = System.currentTimeMillis()
            } else {
                val idsLama = _riwayatState.value.map { it.id }.toSet()
                val tambahan = halaman.data.filterNot { idsLama.contains(it.id) }
                _riwayatState.value = _riwayatState.value + tambahan
            }
            _riwayatHalamanSaatIni.value = halaman.halaman
            _riwayatAdaBerikutnya.value = halaman.adaBerikutnya
        }
        return hasil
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
                logout()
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
                pesan = error?.pesan ?: "Permintaan gagal (kode $statusCode)",
                fieldErrors = error?.errors ?: emptyMap(),
            )
        } catch (_: Exception) {
            ApiResult.Gagal("Permintaan gagal (kode $statusCode)")
        }
    }

    companion object {
        // Soft TTL 30 detik (Stale-While-Revalidate): pindah tab instan tanpa request berulang,
        // kecuali setelah mutasi (Transfer/Top Up/Atur PIN) atau saat user Pull-to-Refresh manual.
        private const val CACHE_TTL_MS = 30_000L
    }
}
