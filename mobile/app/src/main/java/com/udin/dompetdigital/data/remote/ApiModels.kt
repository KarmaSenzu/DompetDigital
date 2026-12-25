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
    val nomorRekening: String,
)

data class LoginRequest(
    val email: String,
    val password: String,
)

data class LoginResponse(
    val token: String,
)

data class LupaPasswordRequest(
    val email: String,
)

data class PesanResponse(
    val pesan: String,
)

data class UserResponse(
    val id: Long,
    val nama: String,
    val email: String,
    val nomorRekening: String,
    val sudahAturPin: Boolean,
    val saldo: BigDecimal,
    val dibuatPada: String?,
)

data class CekRekeningResponse(
    val nomorRekening: String,
    val nama: String,
)

data class AturPinRequest(
    val pin: String,
)

data class TransferRequest(
    val nomorRekeningPenerima: String,
    val jumlah: BigDecimal,
    val catatan: String? = null,
    val pin: String,
)

data class TopUpRequest(
    val jumlah: BigDecimal,
    val catatan: String? = null,
    val metodePembayaran: String? = null,
    val channelPembayaran: String? = null,
)

data class TopUpOrderResponse(
    val id: Long,
    val orderId: String,
    val gatewayTransactionId: String?,
    val jumlah: BigDecimal,
    val catatan: String?,
    val metodePembayaran: String?,
    val channelPembayaran: String?,
    val kodePembayaran: String?,
    val qrImageUrl: String?,
    val kadaluarsaPada: String?,
    val snapToken: String?,
    val redirectUrl: String?,
    val status: String,
    val dibuatPada: String,
    val diperbaruiPada: String,
)

data class TransaksiResponse(
    val id: Long,
    val jenis: String,
    val nomorRekeningPengirim: String?,
    val namaPengirim: String?,
    val nomorRekeningPenerima: String,
    val namaPenerima: String,
    val jumlah: BigDecimal,
    val catatan: String?,
    val status: String,
    val dibuatPada: String,
)

data class RiwayatTransaksiResponse(
    val id: Long,
    val jenis: String,
    val arah: String,
    val nomorRekeningPengirim: String?,
    val namaPengirim: String?,
    val nomorRekeningPenerima: String,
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
