package com.udin.dompetdigital.verifikasi;

import com.udin.dompetdigital.common.ApiException;
import com.udin.dompetdigital.user.User;
import com.udin.dompetdigital.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Layer logika bisnis untuk penerbitan dan verifikasi token link email (ganti password &amp; ganti PIN).
 * Alur keamanan:
 * 1. Token acak 32-byte (SecureRandom) dikirim lewat link email; hanya hash SHA-256 yang disimpan di PostgreSQL.
 * 2. Setiap kali meminta link baru, token lama yang belum terpakai otomatis dinonaktifkan.
 * 3. Token berlaku 15 menit dan langsung ditandai sudah_dipakai = true setelah digunakan.
 */
@Service
public class VerifikasiService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MASA_BERLAKU_MENIT = 15;

    private final TokenVerifikasiRepository tokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final String baseUrl;

    public VerifikasiService(TokenVerifikasiRepository tokenRepository,
                             UserRepository userRepository,
                             PasswordEncoder passwordEncoder,
                             EmailService emailService,
                             @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /**
     * Meminta link reset password (bisa dipanggil dari layar Lupa Password atau dari menu user yang sudah login).
     * Untuk endpoint publik, Controller selalu membalas pesan generik agar tidak membocorkan apakah email terdaftar.
     */
    @Transactional
    public void mintaResetPassword(String emailAsli) {
        String email = emailAsli.trim().toLowerCase(Locale.ROOT);
        var userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return;
        }
        terbitkanDanKirimLink(userOpt.get(), JenisTokenVerifikasi.RESET_PASSWORD);
    }

    /**
     * Meminta link ganti PIN untuk user yang sedang login.
     * Syarat: user harus sudah pernah mengatur PIN pertama kali via PUT /api/users/pin.
     */
    @Transactional
    public void mintaGantiPin(String emailAsli) {
        String email = emailAsli.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User tidak ditemukan"));

        if (!user.sudahAturPin()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "PIN belum pernah diatur. Silakan atur PIN pertama kali terlebih dahulu.");
        }

        terbitkanDanKirimLink(user, JenisTokenVerifikasi.GANTI_PIN);
    }

    /**
     * Mengecek apakah token masih valid untuk ditampilkan pada halaman form web.
     */
    @Transactional(readOnly = true)
    public void validasiTokenAktif(String tokenMentah, JenisTokenVerifikasi jenis) {
        ambilTokenValid(tokenMentah, jenis);
    }

    /**
     * Mengubah password user memakai token verifikasi RESET_PASSWORD yang valid lalu menandai token sudah dipakai.
     */
    @Transactional
    public void resetPassword(String tokenMentah, String passwordBaru) {
        TokenVerifikasi tokenEntity = ambilTokenValid(tokenMentah, JenisTokenVerifikasi.RESET_PASSWORD);
        User user = tokenEntity.getUser();

        user.setPassword(passwordEncoder.encode(passwordBaru));
        userRepository.save(user);

        tokenEntity.setSudahDipakai(true);
        tokenRepository.save(tokenEntity);
    }

    /**
     * Mengubah PIN 6-digit user memakai token verifikasi GANTI_PIN yang valid lalu menandai token sudah dipakai.
     */
    @Transactional
    public void gantiPin(String tokenMentah, String pinBaru) {
        TokenVerifikasi tokenEntity = ambilTokenValid(tokenMentah, JenisTokenVerifikasi.GANTI_PIN);
        User user = tokenEntity.getUser();

        user.setPinHash(passwordEncoder.encode(pinBaru));
        userRepository.save(user);

        tokenEntity.setSudahDipakai(true);
        tokenRepository.save(tokenEntity);
    }

    private void terbitkanDanKirimLink(User user, JenisTokenVerifikasi jenis) {
        tokenRepository.nonaktifkanTokenLama(user.getId(), jenis);

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String tokenMentah = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        TokenVerifikasi entity = new TokenVerifikasi();
        entity.setUser(user);
        entity.setTokenHash(sha256Hex(tokenMentah));
        entity.setJenis(jenis);
        entity.setKedaluwarsaPada(LocalDateTime.now().plusMinutes(MASA_BERLAKU_MENIT));
        entity.setSudahDipakai(false);
        tokenRepository.save(entity);

        String path = jenis == JenisTokenVerifikasi.RESET_PASSWORD
                ? "/verifikasi/reset-password?token="
                : "/verifikasi/ganti-pin?token=";
        String link = baseUrl + path + tokenMentah;

        emailService.kirimLinkVerifikasi(user.getEmail(), user.getNama(), jenis, link);
    }

    private TokenVerifikasi ambilTokenValid(String tokenMentah, JenisTokenVerifikasi jenis) {
        if (tokenMentah == null || tokenMentah.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Token verifikasi tidak valid");
        }

        TokenVerifikasi entity = tokenRepository.findByTokenHashWithUser(sha256Hex(tokenMentah.trim()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Link verifikasi tidak ditemukan atau tidak valid"));

        if (entity.getJenis() != jenis) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis token verifikasi tidak sesuai");
        }
        if (entity.isSudahDipakai()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Link verifikasi sudah pernah digunakan");
        }
        if (entity.getKedaluwarsaPada().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Link verifikasi sudah kedaluwarsa. Silakan minta link baru.");
        }
        return entity;
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algoritma SHA-256 tidak tersedia", ex);
        }
    }
}
