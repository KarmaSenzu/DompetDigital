package com.udin.dompetdigital.user;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO untuk balasan API profil user (mirip API Resource di Laravel).
 * Fungsi: membungkus data User tanpa menyertakan password atau pinHash agar rahasia tidak bocor ke klien.
 * Dipakai oleh: UserController.profilSaya() -> dikirim sebagai JSON ke Postman/Android.
 */
public record UserResponse(
        Long id,
        String nama,
        String email,
        String nomorRekening,
        boolean sudahAturPin,
        BigDecimal saldo,
        LocalDateTime dibuatPada
) {
    /**
     * Mengonversi Entity User (dari database) menjadi UserResponse (aman dikirim ke luar).
     */
    public static UserResponse dari(User user) {
        return new UserResponse(
                user.getId(),
                user.getNama(),
                user.getEmail(),
                user.getNomorRekening(),
                user.sudahAturPin(),
                user.getSaldo(),
                user.getDibuatPada()
        );
    }
}
