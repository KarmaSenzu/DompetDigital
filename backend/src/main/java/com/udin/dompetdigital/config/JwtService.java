package com.udin.dompetdigital.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Service khusus urusan token JWT (membuat, memvalidasi, dan membaca isi token).
 * Dipanggil oleh:
 * - AuthController.login() -> membuat token baru saat login sukses.
 * - JwtFilter -> memvalidasi token dan mengambil email dari request yang masuk.
 */
@Service
public class JwtService {

    private final SecretKey kunci;
    private final long masaBerlakuMs;

    /**
     * Constructor: membaca nilai jwt.secret & jwt.expiration-ms dari application.properties (.env),
     * lalu mengubah teks secret menjadi objek SecretKey HMAC-SHA untuk menandatangani token.
     */
    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration-ms}") long masaBerlakuMs) {
        this.kunci = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.masaBerlakuMs = masaBerlakuMs;
    }

    /**
     * Membuat string JWT berisi email (subject), waktu terbit (iat), dan waktu kedaluwarsa (exp).
     * Dipanggil oleh: AuthController.login() -> hasilnya dikirim ke klien dalam response {"token": "..."}.
     */
    public String buatToken(String email) {
        Date sekarang = new Date();
        return Jwts.builder()
                .subject(email)
                .issuedAt(sekarang)
                .expiration(new Date(sekarang.getTime() + masaBerlakuMs))
                .signWith(kunci)
                .compact();
    }

    /**
     * Membaca email (subject) yang tersimpan di dalam payload JWT.
     * Dipanggil oleh: JwtFilter.doFilterInternal() setelah token dinyatakan valid.
     */
    public String ambilEmail(String token) {
        return bacaKlaim(token).getSubject();
    }

    /**
     * Mengecek apakah tanda tangan token asli (cocok dengan jwt.secret) dan belum expired.
     * Dipanggil oleh: JwtFilter.doFilterInternal(). Jika gagal parse/expired, mengembalikan false.
     */
    public boolean tokenValid(String token) {
        try {
            bacaKlaim(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Helper internal untuk memverifikasi signature dan membongkar isi (Claims) JWT.
     */
    private Claims bacaKlaim(String token) {
        return Jwts.parser()
                .verifyWith(kunci)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}