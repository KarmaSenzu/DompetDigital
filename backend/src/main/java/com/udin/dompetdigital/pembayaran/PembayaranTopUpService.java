package com.udin.dompetdigital.pembayaran;

import com.udin.dompetdigital.common.ApiException;
import com.udin.dompetdigital.common.HalamanResponse;
import com.udin.dompetdigital.transaksi.JenisTransaksi;
import com.udin.dompetdigital.transaksi.StatusTransaksi;
import com.udin.dompetdigital.transaksi.Transaksi;
import com.udin.dompetdigital.transaksi.TransaksiRepository;
import com.udin.dompetdigital.user.User;
import com.udin.dompetdigital.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Layer logika bisnis untuk Top Up Saldo eksklusif melalui Payment Gateway Midtrans Sandbox.
 * Menjamin saldo HANYA bertambah setelah verifikasi signature webhook SHA-512 atau Status API Midtrans,
 * dengan locking PESSIMISTIC_WRITE dan idempotency agar saldo tidak pernah bertambah ganda.
 */
@Service
public class PembayaranTopUpService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final PembayaranTopUpRepository pembayaranRepository;
    private final UserRepository userRepository;
    private final TransaksiRepository transaksiRepository;
    private final MidtransClient midtransClient;
    private final String serverKey;

    public PembayaranTopUpService(
            PembayaranTopUpRepository pembayaranRepository,
            UserRepository userRepository,
            TransaksiRepository transaksiRepository,
            MidtransClient midtransClient,
            @Value("${midtrans.server-key:}") String serverKey) {
        this.pembayaranRepository = pembayaranRepository;
        this.userRepository = userRepository;
        this.transaksiRepository = transaksiRepository;
        this.midtransClient = midtransClient;
        this.serverKey = serverKey;
    }

    /**
     * Membuat order Top Up di Midtrans Snap dan menyimpannya dengan status PENDING.
     * Saldo user BELUM bertambah pada tahap ini sampai Midtrans menyelesaikan pembayaran.
     */
    @Transactional
    public TopUpOrderResponse buatOrderTopUp(String emailUserAsli, TopUpRequest request) {
        String email = emailUserAsli.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User tidak ditemukan"));

        String orderId = buatOrderIdUnik(user.getNomorRekening());
        long grossAmount = request.jumlah().longValueExact();

        MidtransClient.SnapOrder snapOrder = midtransClient.buatSnapTransaksi(
                orderId,
                grossAmount,
                user.getNama(),
                user.getEmail()
        );

        PembayaranTopUp order = new PembayaranTopUp();
        order.setUser(user);
        order.setOrderId(orderId);
        order.setJumlah(request.jumlah());
        order.setCatatan(request.catatan() != null && !request.catatan().isBlank()
                ? request.catatan().trim()
                : "Top Up via Midtrans");
        order.setSnapToken(snapOrder.snapToken());
        order.setRedirectUrl(snapOrder.redirectUrl());
        order.setStatus(StatusPembayaranTopUp.PENDING);

        PembayaranTopUp tersimpan = pembayaranRepository.save(order);
        return TopUpOrderResponse.dari(tersimpan);
    }

    /**
     * Mengambil daftar order Top Up milik user yang sedang login (termasuk yang masih PENDING).
     */
    @Transactional(readOnly = true)
    public HalamanResponse<TopUpOrderResponse> daftarOrder(String emailUserAsli, int page, int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Parameter page minimal 0 dan size harus antara 1 sampai 50");
        }

        String email = emailUserAsli.trim().toLowerCase(Locale.ROOT);
        Long userId = userRepository.findIdByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User tidak ditemukan"));

        Pageable pageable = PageRequest.of(page, size);
        Page<TopUpOrderResponse> halaman = pembayaranRepository
                .findByUserIdOrderByDibuatPadaDescIdDesc(userId, pageable)
                .map(TopUpOrderResponse::dari);

        return HalamanResponse.dari(halaman);
    }

    /**
     * Mengecek status order Top Up milik user. Jika masih PENDING, ikut melakukan sinkronisasi langsung
     * ke Midtrans Status API sebagai cadangan jika webhook sempat tertunda.
     */
    @Transactional
    public TopUpOrderResponse cekDanSinkronStatus(String emailUserAsli, String orderId) {
        String email = emailUserAsli.trim().toLowerCase(Locale.ROOT);
        Long userId = userRepository.findIdByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User tidak ditemukan"));

        PembayaranTopUp order = pembayaranRepository.findByOrderIdAndUserId(orderId.trim(), userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order top up tidak ditemukan"));

        if (order.getStatus() != StatusPembayaranTopUp.PENDING) {
            return TopUpOrderResponse.dari(order);
        }

        MidtransClient.MidtransStatus statusMidtrans = midtransClient.cekStatusTransaksi(order.getOrderId());
        if (statusMidtrans == null || statusMidtrans.transactionStatus() == null) {
            return TopUpOrderResponse.dari(order);
        }

        PembayaranTopUp orderTerkunci = pembayaranRepository.findByOrderIdForUpdate(order.getOrderId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order top up tidak ditemukan"));

        terapkanStatusMidtrans(
                orderTerkunci,
                statusMidtrans.transactionStatus(),
                statusMidtrans.fraudStatus(),
                statusMidtrans.paymentType(),
                statusMidtrans.grossAmount()
        );

        return TopUpOrderResponse.dari(orderTerkunci);
    }

    /**
     * Memproses webhook notifikasi dari server Midtrans (POST /api/webhooks/midtrans).
     * Langkah keamanan:
     * 1. Verifikasi SHA-512 signature_key (order_id + status_code + gross_amount + serverKey).
     * 2. Kunci baris order (FOR UPDATE) agar eksekusi bersifat idempoten terhadap webhook duplikat.
     * 3. Pastikan nominal gross_amount dari Midtrans cocok dengan nominal order di database.
     */
    @Transactional
    public void tanganiWebhook(MidtransWebhookPayload payload) {
        if (payload == null || payload.order_id() == null || payload.signature_key() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payload webhook Midtrans tidak lengkap");
        }
        if (serverKey == null || serverKey.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "MIDTRANS_SERVER_KEY belum dikonfigurasi");
        }

        String bahanSignature = payload.order_id()
                + nullToEmpty(payload.status_code())
                + nullToEmpty(payload.gross_amount())
                + serverKey;
        String signatureSeharusnya = sha512Hex(bahanSignature);

        if (!MessageDigest.isEqual(
                signatureSeharusnya.getBytes(StandardCharsets.UTF_8),
                payload.signature_key().trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Signature webhook Midtrans tidak valid");
        }

        PembayaranTopUp order = pembayaranRepository.findByOrderIdForUpdate(payload.order_id().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order top up tidak ditemukan"));

        terapkanStatusMidtrans(
                order,
                payload.transaction_status(),
                payload.fraud_status(),
                payload.payment_type(),
                payload.gross_amount()
        );
    }

    private void terapkanStatusMidtrans(
            PembayaranTopUp order,
            String transactionStatus,
            String fraudStatus,
            String paymentType,
            String grossAmountStr) {

        // Idempotency: abaikan jika order sudah pernah difinalisasi sebelumnya
        if (order.getStatus() != StatusPembayaranTopUp.PENDING) {
            return;
        }

        if (grossAmountStr != null && !grossAmountStr.isBlank()) {
            BigDecimal grossAmount;
            try {
                grossAmount = new BigDecimal(grossAmountStr.trim());
            } catch (NumberFormatException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Format gross_amount tidak valid");
            }
            if (grossAmount.compareTo(order.getJumlah()) != 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal pembayaran tidak sesuai dengan order");
            }
        }

        if (paymentType != null && !paymentType.isBlank()) {
            order.setMetodePembayaran(paymentType.trim());
        }

        String statusLower = transactionStatus != null ? transactionStatus.trim().toLowerCase(Locale.ROOT) : "";
        boolean suksesSettlement = "settlement".equals(statusLower)
                || ("capture".equals(statusLower)
                && (fraudStatus == null || "accept".equalsIgnoreCase(fraudStatus.trim())));

        if (suksesSettlement) {
            User penerima = userRepository.findByIdForUpdate(order.getUser().getId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Akun penerima tidak ditemukan"));

            penerima.setSaldo(penerima.getSaldo().add(order.getJumlah()));
            userRepository.save(penerima);

            order.setStatus(StatusPembayaranTopUp.BERHASIL);
            order.setDiperbaruiPada(LocalDateTime.now());
            pembayaranRepository.save(order);

            Transaksi ledger = new Transaksi();
            ledger.setJenis(JenisTransaksi.TOPUP);
            ledger.setPengirim(null);
            ledger.setPenerima(penerima);
            ledger.setJumlah(order.getJumlah());
            ledger.setCatatan(order.getCatatan());
            ledger.setStatus(StatusTransaksi.BERHASIL);
            ledger.setReferensiOrderId(order.getOrderId());
            transaksiRepository.save(ledger);
            return;
        }

        if ("deny".equals(statusLower) || "cancel".equals(statusLower)
                || "expire".equals(statusLower) || "failure".equals(statusLower)) {
            order.setStatus(StatusPembayaranTopUp.GAGAL);
            order.setDiperbaruiPada(LocalDateTime.now());
            pembayaranRepository.save(order);
            return;
        }

        // Untuk status "pending", cukup simpan metode pembayaran (jika sudah dipilih user di Snap)
        order.setDiperbaruiPada(LocalDateTime.now());
        pembayaranRepository.save(order);
    }

    private String buatOrderIdUnik(String nomorRekening) {
        int acak = 1000 + RANDOM.nextInt(9000);
        return "TOPUP-" + nomorRekening + "-" + System.currentTimeMillis() + "-" + acak;
    }

    private String sha512Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-512");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algoritma SHA-512 tidak tersedia", ex);
        }
    }

    private String nullToEmpty(String value) {
        return value != null ? value : "";
    }
}
