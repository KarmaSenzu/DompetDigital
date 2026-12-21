package com.udin.dompetdigital.user;

import com.udin.dompetdigital.common.ApiError;
import com.udin.dompetdigital.common.ApiException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controller untuk endpoint akun user (/api/users/**), diproteksi oleh SecurityConfig + JwtFilter.
 * Hanya bisa diakses jika request membawa Bearer token JWT yang valid.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Endpoint GET /api/users/me (mirip auth()->user() di Laravel).
     * Parameter Authentication otomatis diisi Spring dari SecurityContext yang sebelumnya diset JwtFilter.
     * Alur: ambil email dari token -> cari User via UserRepository -> bungkus dengan UserResponse
     * (beserta nomorRekening &amp; sudahAturPin, tanpa password/pinHash) -> kirim JSON 200 OK.
     */
    @GetMapping("/me")
    public ResponseEntity<?> profilSaya(Authentication authentication) {
        String email = authentication.getName();
        var user = userRepository.findByEmail(email);
        if (user.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiError.dari(HttpStatus.UNAUTHORIZED.value(), "User tidak ditemukan"));
        }

        return ResponseEntity.ok(UserResponse.dari(user.get()));
    }

    /**
     * Endpoint GET /api/users/cek-rekening?nomor=...
     * Pratinjau nama pemilik rekening tujuan sebelum user mengirim uang (tanpa membocorkan email/saldo).
     */
    @GetMapping("/cek-rekening")
    public ResponseEntity<CekRekeningResponse> cekRekening(Authentication authentication,
                                                           @RequestParam String nomor) {
        String nomorBersih = nomor.trim();
        if (!nomorBersih.matches("\\d{10,20}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Format nomor rekening harus 10 sampai 20 digit angka");
        }

        User target = userRepository.findByNomorRekening(nomorBersih)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Nomor rekening tidak ditemukan"));

        if (target.getEmail().equalsIgnoreCase(authentication.getName())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Tidak bisa transfer ke rekening sendiri");
        }

        return ResponseEntity.ok(new CekRekeningResponse(target.getNomorRekening(), target.getNama()));
    }

    /**
     * Endpoint PUT /api/users/pin.
     * Mengatur PIN transaksi 6-digit pertama kali atau mengubah PIN lama.
     * PIN selalu di-hash memakai BCrypt sebelum disimpan ke kolom pin_hash.
     */
    @PutMapping("/pin")
    public ResponseEntity<Map<String, String>> aturPin(Authentication authentication,
                                                       @Valid @RequestBody AturPinRequest request) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User tidak ditemukan"));

        if (user.sudahAturPin()) {
            if (request.pinLama() == null || !passwordEncoder.matches(request.pinLama(), user.getPinHash())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "PIN lama wajib diisi dan harus sesuai");
            }
        }

        user.setPinHash(passwordEncoder.encode(request.pin()));
        userRepository.save(user);
        return ResponseEntity.ok(Map.of("pesan", "PIN transaksi berhasil disimpan"));
    }
}
