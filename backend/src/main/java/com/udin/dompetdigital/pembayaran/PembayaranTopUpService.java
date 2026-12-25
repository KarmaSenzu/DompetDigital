package com.udin.dompetdigital.pembayaran;

import com.udin.dompetdigital.common.ApiException;
import com.udin.dompetdigital.common.HalamanResponse;
import com.udin.dompetdigital.notifikasi.NotifikasiEvent;
import com.udin.dompetdigital.notifikasi.NotifikasiTransaksiEvent;
import com.udin.dompetdigital.transaksi.JenisTransaksi;
import com.udin.dompetdigital.transaksi.StatusTransaksi;
import com.udin.dompetdigital.transaksi.Transaksi;
import com.udin.dompetdigital.transaksi.TransaksiRepository;
import com.udin.dompetdigital.user.User;
import com.udin.dompetdigital.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Layer logika bisnis untuk Top Up Saldo eksklusif melalui Payment Gateway iPaymu Sandbox Direct Payment.
 * Mendukung Virtual Account Bank (BNI, Mandiri, CIMB Niaga, BAG) dan QRIS langsung di dalam aplikasi,
 * serta menjamin saldo HANYA bertambah setelah verifikasi webhook HMAC-SHA256 atau status API iPaymu.
 */
@Service
public class PembayaranTopUpService {

    private record ChannelTerpilih(String method, String channel, String label) {}

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();
    private static final Set<String> CHANNEL_VA_TERDUKUNG = Set.of("bni", "mandiri", "cimb", "bag");
    private static final Set<String> FIELD_INTEGER_CALLBACK = Set.of(
            "trx_id", "status_code", "transaction_status_code", "paid_off"
    );
    private static final Set<String> STATUS_SUKSES = Set.of(
            "berhasil", "settled", "settlement", "paid", "sukses", "success", "lunas"
    );
    private static final Set<String> STATUS_GAGAL = Set.of(
            "expired", "kadaluarsa", "gagal", "failed", "batal", "cancel", "canceled", "cancelled", "refund", "refunded"
    );

    private final PembayaranTopUpRepository pembayaranRepository;
    private final UserRepository userRepository;
    private final TransaksiRepository transaksiRepository;
    private final IpaymuClient ipaymuClient;
    private final ApplicationEventPublisher eventPublisher;
    private final String ipaymuVa;

    public PembayaranTopUpService(
            PembayaranTopUpRepository pembayaranRepository,
            UserRepository userRepository,
            TransaksiRepository transaksiRepository,
            IpaymuClient ipaymuClient,
            ApplicationEventPublisher eventPublisher,
            @Value("${ipaymu.va:}") String ipaymuVa) {
        this.pembayaranRepository = pembayaranRepository;
        this.userRepository = userRepository;
        this.transaksiRepository = transaksiRepository;
        this.ipaymuClient = ipaymuClient;
        this.eventPublisher = eventPublisher;
        this.ipaymuVa = ipaymuVa != null ? ipaymuVa.trim() : "";
    }

    /**
     * Membuat transaksi Direct Payment di iPaymu (/payment/direct) sesuai channel yang dipilih user
     * (QRIS atau Virtual Account Bank) dan menyimpannya dengan status PENDING.
     */
    @Transactional
    public TopUpOrderResponse buatOrderTopUp(String emailUserAsli, TopUpRequest request) {
        String email = emailUserAsli.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User tidak ditemukan"));

        ChannelTerpilih channel = tentukanChannel(request.metodePembayaran(), request.channelPembayaran());
        String orderId = buatOrderIdUnik(user.getNomorRekening());
        long grossAmount = request.jumlah().longValueExact();

        IpaymuClient.DirectPaymentOrder direct = ipaymuClient.buatDirectPayment(
                orderId,
                grossAmount,
                user.getNama(),
                user.getEmail(),
                channel.method(),
                channel.channel()
        );

        String kodePembayaran = "qris".equals(channel.method())
                ? (direct.qrString() != null && !direct.qrString().isBlank() ? direct.qrString() : direct.paymentNo())
                : direct.paymentNo();

        String labelMetode = formatMetodePembayaran(direct.via(), direct.channel());
        if (labelMetode == null) {
            labelMetode = channel.label();
        }

        PembayaranTopUp order = new PembayaranTopUp();
        order.setUser(user);
        order.setOrderId(orderId);
        order.setGatewayTransactionId(direct.transactionId());
        order.setJumlah(request.jumlah());
        order.setCatatan(request.catatan() != null && !request.catatan().isBlank()
                ? request.catatan().trim()
                : "Top Up " + channel.label());
        order.setMetodePembayaran(labelMetode);
        order.setChannelPembayaran(channel.channel().toUpperCase(Locale.ROOT));
        order.setKodePembayaran(kodePembayaran);
        order.setQrImageUrl(direct.qrImage());
        order.setKadaluarsaPada(direct.expired());
        order.setSnapToken(direct.sessionId());
        order.setRedirectUrl(direct.redirectUrl());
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
     * ke server iPaymu (/transaction by TransactionId atau /history by ReferenceId).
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

        IpaymuClient.IpaymuTransactionStatus statusIpaymu =
                ipaymuClient.cekStatusTransaksi(order.getOrderId(), order.getGatewayTransactionId());
        if (statusIpaymu == null || (statusIpaymu.statusCode() == null && statusIpaymu.statusDesc() == null)) {
            return TopUpOrderResponse.dari(order);
        }

        PembayaranTopUp orderTerkunci = pembayaranRepository.findByOrderIdForUpdate(order.getOrderId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order top up tidak ditemukan"));

        terapkanStatusIpaymu(
                orderTerkunci,
                statusIpaymu.statusCode(),
                statusIpaymu.statusDesc(),
                statusIpaymu.via(),
                statusIpaymu.channel(),
                statusIpaymu.amount()
        );

        return TopUpOrderResponse.dari(orderTerkunci);
    }

    /**
     * Memproses webhook callback notifyUrl / Tes Notify dari server iPaymu (POST /api/webhooks/ipaymu).
     * Langkah keamanan:
     * 1. Verifikasi header X-Signature (HMAC-SHA256 payload terurut A-Z dengan key = IPAYMU_VA).
     * 2. Kunci baris order (FOR UPDATE) lewat reference_id atau trx_id agar idempoten terhadap callback duplikat.
     * 3. Cocokkan nominal order bila parameter amount/sub_total dikirim oleh iPaymu.
     */
    @Transactional
    public void tanganiWebhook(
            Map<String, Object> payload,
            String rawJson,
            String signatureHeader,
            boolean formUrlEncoded) {

        if (ipaymuVa.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "IPAYMU_VA belum dikonfigurasi");
        }
        if (payload == null || payload.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payload webhook iPaymu kosong");
        }
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Header X-Signature webhook iPaymu tidak ada");
        }

        if (!apakahSignatureCallbackValid(payload, rawJson, signatureHeader, formUrlEncoded)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Signature webhook iPaymu tidak valid");
        }

        String referenceId = ambilString(payload, "reference_id", "referenceId");
        String trxId = ambilString(payload, "trx_id", "transactionId");

        PembayaranTopUp order = null;
        if (referenceId != null && !referenceId.isBlank()) {
            order = pembayaranRepository.findByOrderIdForUpdate(referenceId.trim()).orElse(null);
        }
        if (order == null && trxId != null && !trxId.isBlank()) {
            order = pembayaranRepository.findByGatewayTransactionIdForUpdate(trxId.trim()).orElse(null);
        }
        if (order == null) {
            if ((referenceId == null || referenceId.isBlank()) && (trxId == null || trxId.isBlank())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Parameter reference_id atau trx_id wajib ada");
            }
            throw new ApiException(HttpStatus.NOT_FOUND, "Order top up tidak ditemukan");
        }

        Integer statusCode = asInteger(payload.get("status_code") != null ? payload.get("status_code") : payload.get("statusCode"));
        String statusText = ambilString(payload, "status", "status_desc");
        String via = ambilString(payload, "via");
        String channel = ambilString(payload, "channel");
        String amountStr = ambilString(payload, "sub_total", "amount");

        terapkanStatusIpaymu(order, statusCode, statusText, via, channel, amountStr);
    }

    private ChannelTerpilih tentukanChannel(String metodeReq, String channelReq) {
        String metode = metodeReq != null && !metodeReq.isBlank()
                ? metodeReq.trim().toLowerCase(Locale.ROOT)
                : "qris";
        String channel = channelReq != null && !channelReq.isBlank()
                ? channelReq.trim().toLowerCase(Locale.ROOT)
                : ("va".equals(metode) ? "bni" : "qris");

        if ("qris".equals(metode) || "qris".equals(channel)) {
            return new ChannelTerpilih("qris", "qris", "QRIS");
        }
        if ("va".equals(metode) && CHANNEL_VA_TERDUKUNG.contains(channel)) {
            return new ChannelTerpilih("va", channel, "VA - " + channel.toUpperCase(Locale.ROOT));
        }

        throw new ApiException(HttpStatus.BAD_REQUEST,
                "Channel pembayaran tidak didukung. Pilih QRIS atau Virtual Account: BNI, MANDIRI, CIMB, BAG");
    }

    private boolean apakahSignatureCallbackValid(
            Map<String, Object> payload,
            String rawJson,
            String signatureHeader,
            boolean formUrlEncoded) {

        String diterima = signatureHeader.trim().toLowerCase(Locale.ROOT);
        Set<String> kandidatJson = new LinkedHashSet<>();

        TreeMap<String, Object> terurutNormal = normalisasiMapCallback(payload);
        kandidatJson.add(tulisJson(terurutNormal));

        if (formUrlEncoded && !terurutNormal.containsKey("additional_info")) {
            TreeMap<String, Object> denganAdditionalInfo = new TreeMap<>(terurutNormal);
            denganAdditionalInfo.put("additional_info", List.of());
            kandidatJson.add(tulisJson(denganAdditionalInfo));
        }
        if (rawJson != null && !rawJson.isBlank()) {
            kandidatJson.add(rawJson);
        }

        for (String kandidat : kandidatJson) {
            String seharusnya = IpaymuClient.hmacSha256Hex(kandidat, ipaymuVa).toLowerCase(Locale.ROOT);
            if (MessageDigest.isEqual(
                    seharusnya.getBytes(StandardCharsets.UTF_8),
                    diterima.getBytes(StandardCharsets.UTF_8))) {
                return true;
            }
        }
        return false;
    }

    private TreeMap<String, Object> normalisasiMapCallback(Map<String, Object> source) {
        TreeMap<String, Object> hasil = new TreeMap<>();
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            String key = entry.getKey();
            Object val = entry.getValue();
            if (val instanceof String str) {
                if (FIELD_INTEGER_CALLBACK.contains(key) && str.matches("-?\\d+")) {
                    hasil.put(key, Long.parseLong(str));
                    continue;
                }
                if ("is_escrow".equals(key) && ("true".equalsIgnoreCase(str) || "false".equalsIgnoreCase(str))) {
                    hasil.put(key, Boolean.parseBoolean(str));
                    continue;
                }
            }
            hasil.put(key, val);
        }
        return hasil;
    }

    private String tulisJson(Map<String, Object> map) {
        try {
            return JSON_MAPPER.writeValueAsString(map);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Gagal serialisasi payload callback iPaymu", ex);
        }
    }

    private void terapkanStatusIpaymu(
            PembayaranTopUp order,
            Integer statusCode,
            String statusText,
            String via,
            String channel,
            String amountStr) {

        if (order.getStatus() != StatusPembayaranTopUp.PENDING) {
            return;
        }

        if (amountStr != null && !amountStr.isBlank()) {
            BigDecimal nominalIpaymu;
            try {
                nominalIpaymu = new BigDecimal(amountStr.trim());
            } catch (NumberFormatException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Format nominal iPaymu tidak valid");
            }
            if (nominalIpaymu.compareTo(order.getJumlah()) != 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal pembayaran tidak sesuai dengan order");
            }
        }

        String metode = formatMetodePembayaran(via, channel);
        if (metode != null) {
            order.setMetodePembayaran(metode);
        }

        String statusLower = statusText != null ? statusText.trim().toLowerCase(Locale.ROOT) : "";
        boolean sukses = Integer.valueOf(1).equals(statusCode) || STATUS_SUKSES.contains(statusLower);

        if (sukses) {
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
            Transaksi ledgerTersimpan = transaksiRepository.save(ledger);
            Long transaksiId = ledgerTersimpan != null ? ledgerTersimpan.getId() : ledger.getId();
            eventPublisher.publishEvent(new NotifikasiTransaksiEvent(
                    penerima.getId(),
                    new NotifikasiEvent(
                            "TOPUP_BERHASIL",
                            "Top Up Berhasil!",
                            "Top up saldo berhasil masuk",
                            transaksiId,
                            order.getJumlah()
                    )
            ));
            return;
        }

        boolean gagal = (statusCode != null && (statusCode < 0 || statusCode == 2 || statusCode == 3 || statusCode == 5 || statusCode == 6))
                || STATUS_GAGAL.contains(statusLower);
        if (gagal) {
            order.setStatus(StatusPembayaranTopUp.GAGAL);
            order.setDiperbaruiPada(LocalDateTime.now());
            pembayaranRepository.save(order);
            return;
        }

        order.setDiperbaruiPada(LocalDateTime.now());
        pembayaranRepository.save(order);
    }

    private String formatMetodePembayaran(String via, String channel) {
        String v = via != null && !via.isBlank() ? via.trim().toUpperCase(Locale.ROOT) : null;
        String c = channel != null && !channel.isBlank() ? channel.trim().toUpperCase(Locale.ROOT) : null;
        String gabungan;
        if (v != null && c != null && !v.equals(c)) {
            gabungan = v + " - " + c;
        } else {
            gabungan = v != null ? v : c;
        }
        if (gabungan == null) {
            return null;
        }
        return gabungan.length() > 50 ? gabungan.substring(0, 50) : gabungan;
    }

    private String buatOrderIdUnik(String nomorRekening) {
        int acak = 1000 + RANDOM.nextInt(9000);
        return "TOPUP-" + nomorRekening + "-" + System.currentTimeMillis() + "-" + acak;
    }

    private String ambilString(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            Object val = map.get(key);
            if (val != null) {
                return String.valueOf(val);
            }
        }
        return null;
    }

    private Integer asInteger(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number num) {
            return num.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
