package com.udin.dompetdigital.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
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

    @GET("api/users/me")
    suspend fun profilSaya(): Response<UserResponse>

    @POST("api/transaksi/transfer")
    suspend fun transfer(@Body request: TransferRequest): Response<TransaksiResponse>

    @GET("api/transaksi")
    suspend fun riwayatTransaksi(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10,
    ): Response<HalamanResponse<RiwayatTransaksiResponse>>
}
