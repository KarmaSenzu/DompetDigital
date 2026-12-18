package com.udin.dompetdigital.config;

import com.udin.dompetdigital.user.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Filter keamanan yang mencegat SETIAP HTTP request sebelum sampai ke Controller
 * (mirip Middleware auth di Laravel).
 * Terdaftar di: SecurityConfig.filterChain() tepat sebelum UsernamePasswordAuthenticationFilter.
 * Alur: Request masuk -> JwtFilter cek header Authorization -> minta JwtService validasi token
 *       -> cek ke UserRepository apakah user masih ada di database
 *       -> isi SecurityContextHolder -> teruskan ke SecurityConfig/Controller.
 */
@Component
public class JwtFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    /**
     * Dijalankan 1 kali per request masuk.
     * Jika header Authorization membawa "Bearer &lt;token&gt;" yang valid dan pemilik email-nya masih ada di DB,
     * request ditandai sebagai "sudah login" di SecurityContextHolder lalu diteruskan lewat chain.doFilter().
     * Jika tidak ada, invalid, atau user sudah terhapus, SecurityContext dibiarkan kosong —
     * nanti SecurityConfig yang otomatis menolak (401) apabila endpoint tersebut wajib login.
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7); // buang 7 karakter "Bearer " untuk ambil token mentah
            if (jwtService.tokenValid(token)) {
                String email = jwtService.ambilEmail(token);
                if (SecurityContextHolder.getContext().getAuthentication() == null
                        && userRepository.existsByEmail(email)) {
                    // Simpan identitas user (email) ke SecurityContext agar bisa dibaca Controller via Authentication
                    var auth = new UsernamePasswordAuthenticationToken(email, null, List.of());
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }

        // Lanjutkan request ke filter berikutnya -> lalu ke Controller tujuan (AuthController / UserController)
        chain.doFilter(request, response);
    }
}