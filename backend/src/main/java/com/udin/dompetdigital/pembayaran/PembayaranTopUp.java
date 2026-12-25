package com.udin.dompetdigital.pembayaran;

import com.udin.dompetdigital.user.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entity PembayaranTopUp = representasi tabel "pembayaran_topup" di PostgreSQL.
 * Menyimpan order iPaymu Direct Payment (nomor Virtual Account / QRIS string, TransactionId iPaymu, dan status).
 * Saldo user hanya boleh bertambah ketika order ini berstatus BERHASIL dari verifikasi iPaymu.
 * PENTING (Supabase): Tabel pembayaran_topup sudah memiliki RLS aktif dari V4; V5 hanya menambah kolom.
 */
@Entity
@Table(name = "pembayaran_topup")
public class PembayaranTopUp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "order_id", nullable = false, unique = true, length = 64)
    private String orderId;

    @Column(name = "gateway_transaction_id", length = 64)
    private String gatewayTransactionId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal jumlah;

    @Column(length = 255)
    private String catatan;

    @Column(name = "metode_pembayaran", length = 50)
    private String metodePembayaran;

    @Column(name = "channel_pembayaran", length = 50)
    private String channelPembayaran;

    @Column(name = "kode_pembayaran", length = 512)
    private String kodePembayaran;

    @Column(name = "qr_image_url", length = 512)
    private String qrImageUrl;

    @Column(name = "kadaluarsa_pada", length = 64)
    private String kadaluarsaPada;

    @Column(name = "snap_token", length = 255)
    private String snapToken;

    @Column(name = "redirect_url", length = 512)
    private String redirectUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusPembayaranTopUp status = StatusPembayaranTopUp.PENDING;

    @Column(name = "dibuat_pada", nullable = false)
    private LocalDateTime dibuatPada = LocalDateTime.now();

    @Column(name = "diperbarui_pada", nullable = false)
    private LocalDateTime diperbaruiPada = LocalDateTime.now();

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public String getGatewayTransactionId() { return gatewayTransactionId; }
    public void setGatewayTransactionId(String gatewayTransactionId) { this.gatewayTransactionId = gatewayTransactionId; }
    public BigDecimal getJumlah() { return jumlah; }
    public void setJumlah(BigDecimal jumlah) { this.jumlah = jumlah; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public String getMetodePembayaran() { return metodePembayaran; }
    public void setMetodePembayaran(String metodePembayaran) { this.metodePembayaran = metodePembayaran; }
    public String getChannelPembayaran() { return channelPembayaran; }
    public void setChannelPembayaran(String channelPembayaran) { this.channelPembayaran = channelPembayaran; }
    public String getKodePembayaran() { return kodePembayaran; }
    public void setKodePembayaran(String kodePembayaran) { this.kodePembayaran = kodePembayaran; }
    public String getQrImageUrl() { return qrImageUrl; }
    public void setQrImageUrl(String qrImageUrl) { this.qrImageUrl = qrImageUrl; }
    public String getKadaluarsaPada() { return kadaluarsaPada; }
    public void setKadaluarsaPada(String kadaluarsaPada) { this.kadaluarsaPada = kadaluarsaPada; }
    public String getSnapToken() { return snapToken; }
    public void setSnapToken(String snapToken) { this.snapToken = snapToken; }
    public String getRedirectUrl() { return redirectUrl; }
    public void setRedirectUrl(String redirectUrl) { this.redirectUrl = redirectUrl; }
    public StatusPembayaranTopUp getStatus() { return status; }
    public void setStatus(StatusPembayaranTopUp status) { this.status = status; }
    public LocalDateTime getDibuatPada() { return dibuatPada; }
    public LocalDateTime getDiperbaruiPada() { return diperbaruiPada; }
    public void setDiperbaruiPada(LocalDateTime diperbaruiPada) { this.diperbaruiPada = diperbaruiPada; }
}
