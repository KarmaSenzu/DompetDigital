package com.udin.dompetdigital.transaksi;

import com.udin.dompetdigital.common.ApiException;
import com.udin.dompetdigital.common.HalamanResponse;
import com.udin.dompetdigital.user.User;
import com.udin.dompetdigital.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Layer logika bisnis untuk fitur transfer antar rekening, top up simulasi, dan riwayat transaksi
 * (di Laravel mirip Action/Service Class + DB::transaction).
 * Dipanggil oleh: TransaksiController -> berkomunikasi dengan UserRepository, TransaksiRepository, &amp; PasswordEncoder.
 */
@Service
public class TransaksiService {

    private final UserRepository userRepository;
    private final TransaksiRepository transaksiRepository;
    private final PasswordEncoder passwordEncoder;

    public TransaksiService(UserRepository userRepository,
                            TransaksiRepository transaksiRepository,
                            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.transaksiRepository = transaksiRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Memproses transfer saldo antar nomor rekening secara atomik di dalam satu transaksi database (@Transactional).
     * Wajib memverifikasi PIN transaksi 6-digit (BCrypt) milik pengirim.
     *
     * Perlindungan concurrency: mengunci baris pengirim &amp; penerima di PostgreSQL (SELECT ... FOR UPDATE)
     * dengan urutan ID terkecil ke terbesar untuk mencegah race condition sekaligus menghindari deadlock.
     */
    @Transactional
    public TransaksiResponse transfer(String emailPengirimAsli, TransferRequest request) {
        String emailPengirim = emailPengirimAsli.trim().toLowerCase(Locale.ROOT);
        String nomorRekeningPenerima = request.nomorRekeningPenerima().trim();
        BigDecimal jumlah = request.jumlah();

        if (jumlah.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Jumlah transfer harus lebih dari 0");
        }

        Long pengirimId = userRepository.findIdByEmail(emailPengirim)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Akun pengirim tidak ditemukan"));

        Long penerimaId = userRepository.findIdByNomorRekening(nomorRekeningPenerima)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Nomor rekening penerima tidak ditemukan"));

        if (pengirimId.equals(penerimaId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Tidak bisa transfer ke rekening sendiri");
        }

        // Kunci kedua baris User berurutan dari ID terkecil agar tidak terjadi deadlock antar request paralel
        Long idPertama = Math.min(pengirimId, penerimaId);
        Long idKedua = Math.max(pengirimId, penerimaId);

        User userPertama = userRepository.findByIdForUpdate(idPertama)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Akun tidak ditemukan"));
        User userKedua = userRepository.findByIdForUpdate(idKedua)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Akun tidak ditemukan"));

        User pengirim = pengirimId.equals(idPertama) ? userPertama : userKedua;
        User penerima = penerimaId.equals(idPertama) ? userPertama : userKedua;

        if (!pengirim.sudahAturPin()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Silakan atur PIN transaksi terlebih dahulu");
        }

        if (!passwordEncoder.matches(request.pin(), pengirim.getPinHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "PIN transaksi salah");
        }

        if (pengirim.getSaldo().compareTo(jumlah) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Saldo tidak mencukupi");
        }

        pengirim.setSaldo(pengirim.getSaldo().subtract(jumlah));
        penerima.setSaldo(penerima.getSaldo().add(jumlah));

        userRepository.save(pengirim);
        userRepository.save(penerima);

        Transaksi transaksi = new Transaksi();
        transaksi.setJenis(JenisTransaksi.TRANSFER);
        transaksi.setPengirim(pengirim);
        transaksi.setPenerima(penerima);
        transaksi.setJumlah(jumlah);
        transaksi.setCatatan(request.catatan() != null && !request.catatan().isBlank()
                ? request.catatan().trim()
                : null);
        transaksi.setStatus(StatusTransaksi.BERHASIL);

        Transaksi tersimpan = transaksiRepository.save(transaksi);
        return TransaksiResponse.dari(tersimpan);
    }

    /**
     * Simulasi Top Up saldo ke rekening user yang sedang login (pengirim = null, jenis = TOPUP).
     * Di lingkungan produksi nyata, penambahan saldo dipicu webhook payment gateway terverifikasi.
     */
    @Transactional
    public TransaksiResponse topUp(String emailUserAsli, TopUpRequest request) {
        String email = emailUserAsli.trim().toLowerCase(Locale.ROOT);
        Long userId = userRepository.findIdByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User tidak ditemukan"));

        User penerima = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User tidak ditemukan"));

        penerima.setSaldo(penerima.getSaldo().add(request.jumlah()));
        userRepository.save(penerima);

        Transaksi transaksi = new Transaksi();
        transaksi.setJenis(JenisTransaksi.TOPUP);
        transaksi.setPengirim(null);
        transaksi.setPenerima(penerima);
        transaksi.setJumlah(request.jumlah());
        transaksi.setCatatan(request.catatan() != null && !request.catatan().isBlank()
                ? request.catatan().trim()
                : "Top Up Saldo Simulasi");
        transaksi.setStatus(StatusTransaksi.BERHASIL);

        Transaksi tersimpan = transaksiRepository.save(transaksi);
        return TransaksiResponse.dari(tersimpan);
    }

    /**
     * Mengambil riwayat transaksi (uang masuk, keluar, dan top up) milik user yang sedang login dengan pagination.
     * Memakai @Transactional(readOnly = true) agar Hibernate tidak melacak perubahan entity (lebih hemat memori &amp; cepat).
     */
    @Transactional(readOnly = true)
    public HalamanResponse<RiwayatTransaksiResponse> riwayat(String emailUserAsli, int page, int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Parameter page minimal 0 dan size harus antara 1 sampai 50");
        }

        String email = emailUserAsli.trim().toLowerCase(Locale.ROOT);
        Long userId = userRepository.findIdByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User tidak ditemukan"));

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "dibuatPada", "id")
        );

        Page<RiwayatTransaksiResponse> hasil = transaksiRepository
                .findRiwayatByUserId(userId, pageable)
                .map(transaksi -> RiwayatTransaksiResponse.dari(transaksi, userId));

        return HalamanResponse.dari(hasil);
    }
}
