package com.udin.dompetdigital.auth;

import com.udin.dompetdigital.common.ApiError;
import com.udin.dompetdigital.config.JwtService;
import com.udin.dompetdigital.user.User;
import com.udin.dompetdigital.user.UserRepository;
import com.udin.dompetdigital.verifikasi.GantiPinVerifikasiRequest;
import com.udin.dompetdigital.verifikasi.LupaPasswordRequest;
import com.udin.dompetdigital.verifikasi.ResetPasswordRequest;
import com.udin.dompetdigital.verifikasi.VerifikasiService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Controller untuk endpoint autentikasi publik (/api/auth/**), dibebaskan oleh SecurityConfig.
 * Menghubungkan klien (Postman/Android) ke UserRepository (database), PasswordEncoder (BCrypt),
 * dan JwtService (pembuat token).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final VerifikasiService verifikasiService;

    public AuthController(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService,
                          VerifikasiService verifikasiService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.verifikasiService = verifikasiService;
    }

    /**
     * Endpoint POST /api/auth/register.
     * Menerima RegisterRequest yang sudah divalidasi (@Valid) -> rapikan spasi &amp; huruf kecil email
     * -> cek duplikat email via UserRepository -> hash password via PasswordEncoder
     * -> paksa saldo awal 0 -> buat nomor rekening unik (88 + 6 digit acak + 2 digit akhir ID)
     * -> simpan User ke PostgreSQL -> balas 201 Created {id, email, nomorRekening}.
     */
    @Transactional
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.findByEmail(email).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiError.dari(HttpStatus.CONFLICT.value(), "Email sudah terdaftar"));
        }

        User user = new User();
        user.setNama(request.nama().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setSaldo(BigDecimal.ZERO);
        // Nilai sementara agar lolos constraint NOT NULL sebelum ID auto-increment diperoleh
        user.setNomorRekening("TMP-" + UUID.randomUUID().toString().substring(0, 12));

        User tersimpan = userRepository.saveAndFlush(user);
        tersimpan.setNomorRekening(buatNomorRekeningUnik(tersimpan.getId()));
        tersimpan = userRepository.save(tersimpan);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of(
                        "id", tersimpan.getId(),
                        "email", tersimpan.getEmail(),
                        "nomorRekening", tersimpan.getNomorRekening()
                ));
    }

    /**
     * Endpoint POST /api/auth/login.
     * Menerima LoginRequest yang sudah divalidasi (@Valid) -> cari User di UserRepository
     * -> cocokkan password hash via PasswordEncoder -> jika cocok, minta JwtService.buatToken(email)
     * -> balas 200 OK {token}.
     * Jika email tidak ada atau password salah, balas 401 dengan pesan sama agar tidak membocorkan info akun.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        var user = userRepository.findByEmail(email);
        if (user.isEmpty() || !passwordEncoder.matches(request.password(), user.get().getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiError.dari(HttpStatus.UNAUTHORIZED.value(), "Email atau password salah"));
        }

        String token = jwtService.buatToken(email);
        return ResponseEntity.ok(Map.of("token", token));
    }

    /**
     * Endpoint POST /api/auth/lupa-password (publik, tanpa login).
     * Mengirim link reset password ke email jika akun terdaftar.
     * Sengaja selalu membalas 200 OK dengan pesan generik agar penyerang tidak bisa menebak email yang terdaftar.
     */
    @PostMapping("/lupa-password")
    public ResponseEntity<Map<String, String>> lupaPassword(@Valid @RequestBody LupaPasswordRequest request) {
        verifikasiService.mintaResetPassword(request.email());
        return ResponseEntity.ok(Map.of(
                "pesan", "Jika email terdaftar, link verifikasi reset password telah dikirim ke email tersebut"
        ));
    }

    /**
     * Endpoint POST /api/auth/reset-password (publik, memakai token dari link email).
     * Alternatif JSON untuk Postman/Android selain halaman web /verifikasi/reset-password.
     */
    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        verifikasiService.resetPassword(request.token(), request.passwordBaru());
        return ResponseEntity.ok(Map.of("pesan", "Password berhasil diubah"));
    }

    /**
     * Endpoint POST /api/auth/ganti-pin (publik, memakai token dari link email).
     * Alternatif JSON untuk Postman/Android selain halaman web /verifikasi/ganti-pin.
     */
    @PostMapping("/ganti-pin")
    public ResponseEntity<Map<String, String>> gantiPin(@Valid @RequestBody GantiPinVerifikasiRequest request) {
        verifikasiService.gantiPin(request.token(), request.pinBaru());
        return ResponseEntity.ok(Map.of("pesan", "PIN transaksi berhasil diubah"));
    }

    /**
     * Menghasilkan nomor rekening 10 digit: '88' + 6 digit acak (100000..999999) + 2 digit akhir ID user.
     * Contoh: user ID 4 -> 8849271504 (tengah bervariasi, akhiran konsisten 04).
     */
    private String buatNomorRekeningUnik(Long userId) {
        String akhiranId = String.format("%02d", userId % 100);
        String kandidat;
        do {
            int acak = 100_000 + RANDOM.nextInt(900_000);
            kandidat = "88" + acak + akhiranId;
        } while (userRepository.existsByNomorRekening(kandidat));
        return kandidat;
    }
}
