package com.udin.dompetdigital.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Pusat konfigurasi keamanan Spring Security (mirip gabungan config/auth.php + routes/api.php middleware di Laravel).
 * Mengatur: endpoint mana yang bebas diakses, mana yang wajib token JWT, bagaimana format balasan 401,
 * dan mendaftarkan JwtFilter ke rantai filter Spring Security.
 */
@Configuration
public class SecurityConfig {

    private final JwtFilter jwtFilter;

    public SecurityConfig(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    /**
     * Bean PasswordEncoder memakai BCrypt (mirip Hash::make / Hash::check di Laravel).
     * Dipakai oleh: AuthController untuk hash password saat register dan mencocokkan password saat login.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Mendefinisikan aturan lalu lintas request:
     * 1. Matikan CSRF, HTTP Basic, dan form login bawaan (karena ini REST API stateless pakai JWT).
     * 2. Session STATELESS: server tidak menyimpan session cookie di memori.
     * 3. Jika request belum terautentikasi mencoba masuk ke endpoint tertutup -> balas 401 Unauthorized.
     * 4. /api/auth/** terbuka untuk umum (AuthController); semua URL lain wajib terautentikasi.
     * 5. Pasang JwtFilter sebelum filter login bawaan Spring agar token diperiksa lebih dulu.
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()
                        .requestMatchers("/api/auth/**", "/verifikasi/**", "/api/webhooks/ipaymu").permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}