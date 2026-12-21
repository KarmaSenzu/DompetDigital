package com.udin.dompetdigital.transaksi;

import com.udin.dompetdigital.user.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entity Transaksi = representasi tabel "transaksi" di PostgreSQL (mirip Model Eloquent di Laravel).
 * Mencatat setiap perpindahan dana antara pengirim dan penerima beserta nominal, status, dan waktunya.
 * Dipakai oleh: TransaksiRepository dan TransaksiService -> hasilnya dikirim ke klien lewat TransaksiResponse.
 * PENTING (Supabase): Setiap tabel baru buatan Hibernate berstatus Unrestricted; aktifkan RLS tanpa policy di Supabase.
 */
@Entity
@Table(name = "transaksi")
public class Transaksi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pengirim_id")
    private User pengirim;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "penerima_id", nullable = false)
    private User penerima;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal jumlah;

    @Column(length = 255)
    private String catatan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private JenisTransaksi jenis = JenisTransaksi.TRANSFER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusTransaksi status;

    @Column(name = "referensi_order_id", unique = true, length = 64)
    private String referensiOrderId;

    @Column(nullable = false)
    private LocalDateTime dibuatPada = LocalDateTime.now();

    public Long getId() { return id; }
    public User getPengirim() { return pengirim; }
    public void setPengirim(User pengirim) { this.pengirim = pengirim; }
    public User getPenerima() { return penerima; }
    public void setPenerima(User penerima) { this.penerima = penerima; }
    public BigDecimal getJumlah() { return jumlah; }
    public void setJumlah(BigDecimal jumlah) { this.jumlah = jumlah; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public JenisTransaksi getJenis() { return jenis; }
    public void setJenis(JenisTransaksi jenis) { this.jenis = jenis; }
    public StatusTransaksi getStatus() { return status; }
    public void setStatus(StatusTransaksi status) { this.status = status; }
    public String getReferensiOrderId() { return referensiOrderId; }
    public void setReferensiOrderId(String referensiOrderId) { this.referensiOrderId = referensiOrderId; }
    public LocalDateTime getDibuatPada() { return dibuatPada; }
}
