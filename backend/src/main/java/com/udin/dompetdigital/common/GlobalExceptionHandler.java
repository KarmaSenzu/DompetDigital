package com.udin.dompetdigital.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Penangkap error terpusat untuk semua Controller REST (mirip Exception Handler di Laravel).
 * Dengan @RestControllerAdvice, error validasi atau JSON rusak tidak lagi melempar HTML/stack trace bawaan Spring,
 * melainkan diubah menjadi objek ApiError berformat JSON yang rapi.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Menangani kegagalan validasi @Valid pada DTO (@NotBlank, @Email, @Size, dll.).
     * Mengumpulkan nama field beserta pesan errornya lalu membalas 400 Bad Request.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> tanganiValidasi(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage())
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.validasi(HttpStatus.BAD_REQUEST.value(), "Data input tidak valid", fieldErrors));
    }

    /**
     * Menangani request body yang kosong atau bukan format JSON yang sah (misalnya koma kurang atau tipe data salah).
     * Membalas 400 Bad Request tanpa membocorkan detail parsing internal ke klien.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> tanganiJsonRusak(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.dari(HttpStatus.BAD_REQUEST.value(), "Format JSON tidak valid atau body kosong"));
    }

    /**
     * Menangani parameter query/path yang tipe datanya salah (misal ?page=abc padahal harus angka).
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> tanganiParameterSalah(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.dari(HttpStatus.BAD_REQUEST.value(),
                        "Format parameter '" + ex.getName() + "' tidak valid"));
    }

    /**
     * Menangani ApiException dari layer Service (misal 400 saldo kurang, 404 penerima tidak ditemukan).
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> tanganiApiException(ApiException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(ApiError.dari(ex.getStatus().value(), ex.getMessage()));
    }

    /**
     * Jaring pengaman terakhir untuk error tak terduga agar server tidak membocorkan stack trace internal ke luar.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> tanganiErrorUmum(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiError.dari(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Terjadi kesalahan pada server"));
    }
}
