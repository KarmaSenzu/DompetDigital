package com.udin.dompetdigital.user;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entity User = representasi tabel "users" di database PostgreSQL (mirip Model Eloquent di Laravel).
 * Dipakai oleh: UserRepository untuk baca/tulis database, serta AuthController & UserController.
 * Catatan keamanan: Entity ini JANGAN langsung dikirim ke API response karena berisi field password.
 * Untuk input pakai RegisterRequest, untuk output pakai UserResponse.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nama;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(name = "nomor_rekening", nullable = false, unique = true, length = 20)
    private String nomorRekening;

    @Column(name = "pin_hash")
    private String pinHash;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal saldo = BigDecimal.ZERO;

    private LocalDateTime dibuatPada = LocalDateTime.now();

    public Long getId() { return id; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getNomorRekening() { return nomorRekening; }
    public void setNomorRekening(String nomorRekening) { this.nomorRekening = nomorRekening; }
    public String getPinHash() { return pinHash; }
    public void setPinHash(String pinHash) { this.pinHash = pinHash; }
    public boolean sudahAturPin() { return pinHash != null && !pinHash.isBlank(); }
    public BigDecimal getSaldo() { return saldo; }
    public void setSaldo(BigDecimal saldo) { this.saldo = saldo; }
    public LocalDateTime getDibuatPada() { return dibuatPada; }
}