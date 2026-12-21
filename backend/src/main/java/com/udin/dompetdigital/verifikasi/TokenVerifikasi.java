package com.udin.dompetdigital.verifikasi;

import com.udin.dompetdigital.user.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entity TokenVerifikasi = representasi tabel "token_verifikasi" di PostgreSQL.
 * Menyimpan hash SHA-256 token sekali pakai beserta batas waktu berlaku (15 menit)
 * untuk alur ganti password dan ganti PIN via link email.
 * PENTING (Supabase): Aktifkan RLS tanpa policy pada tabel token_verifikasi setelah dibuat Flyway.
 */
@Entity
@Table(name = "token_verifikasi")
public class TokenVerifikasi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private JenisTokenVerifikasi jenis;

    @Column(name = "kedaluwarsa_pada", nullable = false)
    private LocalDateTime kedaluwarsaPada;

    @Column(name = "sudah_dipakai", nullable = false)
    private boolean sudahDipakai = false;

    @Column(name = "dibuat_pada", nullable = false)
    private LocalDateTime dibuatPada = LocalDateTime.now();

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public JenisTokenVerifikasi getJenis() { return jenis; }
    public void setJenis(JenisTokenVerifikasi jenis) { this.jenis = jenis; }
    public LocalDateTime getKedaluwarsaPada() { return kedaluwarsaPada; }
    public void setKedaluwarsaPada(LocalDateTime kedaluwarsaPada) { this.kedaluwarsaPada = kedaluwarsaPada; }
    public boolean isSudahDipakai() { return sudahDipakai; }
    public void setSudahDipakai(boolean sudahDipakai) { this.sudahDipakai = sudahDipakai; }
    public LocalDateTime getDibuatPada() { return dibuatPada; }
}
