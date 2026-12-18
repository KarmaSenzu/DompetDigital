package com.udin.dompetdigital.user;

import com.udin.dompetdigital.common.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller untuk endpoint akun user (/api/users/**), diproteksi oleh SecurityConfig + JwtFilter.
 * Hanya bisa diakses jika request membawa Bearer token JWT yang valid.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Endpoint GET /api/users/me (mirip auth()->user() di Laravel).
     * Parameter Authentication otomatis diisi Spring dari SecurityContext yang sebelumnya diset JwtFilter.
     * Alur: ambil email dari token -> cari User via UserRepository -> bungkus dengan UserResponse (tanpa password)
     * -> kirim sebagai JSON 200 OK ke klien.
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
}