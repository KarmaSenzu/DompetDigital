package com.udin.dompetdigital.data.remote

import java.math.BigDecimal

/**
 * Kumpulan DTO request & response yang sesuai 100% dengan kontrak di docs/api-contract.md.
 * Nominal uang memakai BigDecimal agar presisi tidak rusak oleh floating point.
 */

data class RegisterRequest(
    val nama: String,
    val email: String,
    val password: String,
)

data class RegisterResponse(
    val id: Long,
    val email: String,
)

data class LoginRequest(
    val email: String,
    val password: String,
)

data class LoginResponse(
    val token: String,
)

data class UserResponse(
    val id: Long,
    val nama: String,
    val email: String,
    val saldo: BigDecimal,
    val dibuatPada: String?,
)

data class TransferRequest(
    val emailPenerima: String,
    val jumlah: BigDecimal,
    val catatan: String? = null,
)

data class TransaksiResponse(
    val id: Long,
    val emailPengirim: String,
    val namaPengirim: String,
    val emailPenerima: String,
    val namaPenerima: String,
    val jumlah: BigDecimal,
    val catatan: String?,
    val status: String,
    val dibuatPada: String,
)

data class RiwayatTransaksiResponse(
    val id: Long,
    val arah: String,
    val emailPengirim: String,
    val namaPengirim: String,
    val emailPenerima: String,
    val namaPenerima: String,
    val jumlah: BigDecimal,
    val catatan: String?,
    val status: String,
    val dibuatPada: String,
)

data class HalamanResponse<T>(
    val data: List<T>,
    val halaman: Int,
    val ukuran: Int,
    val totalData: Long,
    val totalHalaman: Int,
    val adaBerikutnya: Boolean,
)

data class ApiError(
    val status: Int = 0,
    val pesan: String = "Terjadi kesalahan",
    val errors: Map<String, String> = emptyMap(),
    val waktu: String? = null,
)
