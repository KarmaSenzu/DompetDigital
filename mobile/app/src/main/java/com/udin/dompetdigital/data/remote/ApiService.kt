package com.udin.dompetdigital.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Definisi endpoint REST API Spring Boot sesuai docs/api-contract.md.
 * Diimplementasikan otomatis oleh Retrofit dan dipanggil melalui DompetRepository.
 */
interface ApiService {

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/auth/lupa-password")
    suspend fun lupaPassword(@Body request: LupaPasswordRequest): Response<PesanResponse>

    @GET("api/users/me")
    suspend fun profilSaya(): Response<UserResponse>

    @GET("api/users/cek-rekening")
    suspend fun cekRekening(@Query("nomor") nomor: String): Response<CekRekeningResponse>

    @PUT("api/users/pin")
    suspend fun aturPinPertama(@Body request: AturPinRequest): Response<PesanResponse>

    @POST("api/users/minta-ganti-pin")
    suspend fun mintaGantiPin(): Response<PesanResponse>

    @POST("api/users/minta-ganti-password")
    suspend fun mintaGantiPassword(): Response<PesanResponse>

    @POST("api/transaksi/transfer")
    suspend fun transfer(@Body request: TransferRequest): Response<TransaksiResponse>

    @POST("api/transaksi/topup")
    suspend fun buatOrderTopUp(@Body request: TopUpRequest): Response<TopUpOrderResponse>

    @GET("api/transaksi/topup")
    suspend fun daftarOrderTopUp(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10,
    ): Response<HalamanResponse<TopUpOrderResponse>>

    @GET("api/transaksi/topup/{orderId}")
    suspend fun cekStatusTopUp(@Path("orderId") orderId: String): Response<TopUpOrderResponse>

    @GET("api/transaksi")
    suspend fun riwayatTransaksi(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10,
    ): Response<HalamanResponse<RiwayatTransaksiResponse>>
}
