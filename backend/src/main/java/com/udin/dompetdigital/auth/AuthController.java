package com.udin.dompetdigital.auth;

import com.udin.dompetdigital.config.JwtService;
import com.udin.dompetdigital.user.User;
import com.udin.dompetdigital.user.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Controller untuk endpoint autentikasi publik (/api/auth/**), dibebaskan oleh SecurityConfig.
 * Menghubungkan klien (Postman/Android) ke UserRepository (database), PasswordEncoder (BCrypt),
 * dan JwtService (pembuat token).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Endpoint POST /api/auth/register.
     * Menerima RegisterRequest -> cek duplikat email via UserRepository -> hash password via PasswordEncoder
     * -> paksa saldo awal 0 -> simpan User ke PostgreSQL -> balas 201 Created {id, email}.
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("pesan", "Email sudah terdaftar"));
        }

        User user = new User();
        user.setNama(request.nama());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setSaldo(BigDecimal.ZERO);

        User tersimpan = userRepository.save(user);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", tersimpan.getId(), "email", tersimpan.getEmail()));
    }

    /**
     * Endpoint POST /api/auth/login.
     * Menerima {email, password} -> cari User di UserRepository -> cocokkan password hash via PasswordEncoder
     * -> jika cocok, minta JwtService.buatToken(email) -> balas 200 OK {token}.
     * Jika email tidak ada atau password salah, balas 401 dengan pesan sama agar tidak membocorkan info akun.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> data) {
        String email = data.get("email");
        String password = data.get("password");

        var user = userRepository.findByEmail(email);
        if (user.isEmpty() || !passwordEncoder.matches(password, user.get().getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("pesan", "Email atau password salah"));
        }

        String token = jwtService.buatToken(email);
        return ResponseEntity.ok(Map.of("token", token));
    }
}