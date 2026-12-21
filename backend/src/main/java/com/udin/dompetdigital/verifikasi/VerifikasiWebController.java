package com.udin.dompetdigital.verifikasi;

import com.udin.dompetdigital.common.ApiException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

/**
 * Controller halaman web HTML ringan (/verifikasi/**) yang dibuka saat user mengklik link dari Gmail.
 * Dibebaskan di SecurityConfig agar bisa langsung dibuka di browser laptop/HP, lalu form-nya memanggil
 * VerifikasiService untuk memvalidasi token dan menyimpan password/PIN baru.
 */
@RestController
@RequestMapping("/verifikasi")
public class VerifikasiWebController {

    private final VerifikasiService verifikasiService;

    public VerifikasiWebController(VerifikasiService verifikasiService) {
        this.verifikasiService = verifikasiService;
    }

    @GetMapping(value = "/reset-password", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> halamanResetPassword(@RequestParam(required = false) String token) {
        try {
            verifikasiService.validasiTokenAktif(token, JenisTokenVerifikasi.RESET_PASSWORD);
            return ResponseEntity.ok(renderFormResetPassword(token, null));
        } catch (ApiException ex) {
            return ResponseEntity.status(ex.getStatus())
                    .body(renderStatusPage("Link Tidak Valid", ex.getMessage(), false));
        }
    }

    @PostMapping(value = "/reset-password", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE, produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> prosesResetPassword(
            @RequestParam String token,
            @RequestParam String passwordBaru,
            @RequestParam String konfirmasiPassword) {

        if (passwordBaru == null || passwordBaru.length() < 8 || passwordBaru.length() > 72) {
            return ResponseEntity.badRequest()
                    .body(renderFormResetPassword(token, "Password baru minimal 8 karakter dan maksimal 72 karakter."));
        }
        if (!passwordBaru.equals(konfirmasiPassword)) {
            return ResponseEntity.badRequest()
                    .body(renderFormResetPassword(token, "Konfirmasi password tidak cocok."));
        }

        try {
            verifikasiService.resetPassword(token, passwordBaru);
            return ResponseEntity.ok(renderStatusPage(
                    "Password Berhasil Diubah",
                    "Password akun Dompet Digital Anda telah diperbarui. Silakan kembali ke aplikasi dan masuk dengan password baru.",
                    true
            ));
        } catch (ApiException ex) {
            return ResponseEntity.status(ex.getStatus())
                    .body(renderStatusPage("Gagal Reset Password", ex.getMessage(), false));
        }
    }

    @GetMapping(value = "/ganti-pin", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> halamanGantiPin(@RequestParam(required = false) String token) {
        try {
            verifikasiService.validasiTokenAktif(token, JenisTokenVerifikasi.GANTI_PIN);
            return ResponseEntity.ok(renderFormGantiPin(token, null));
        } catch (ApiException ex) {
            return ResponseEntity.status(ex.getStatus())
                    .body(renderStatusPage("Link Tidak Valid", ex.getMessage(), false));
        }
    }

    @PostMapping(value = "/ganti-pin", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE, produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> prosesGantiPin(
            @RequestParam String token,
            @RequestParam String pinBaru,
            @RequestParam String konfirmasiPin) {

        if (pinBaru == null || !pinBaru.matches("\\d{6}")) {
            return ResponseEntity.badRequest()
                    .body(renderFormGantiPin(token, "PIN baru harus terdiri dari tepat 6 digit angka."));
        }
        if (!pinBaru.equals(konfirmasiPin)) {
            return ResponseEntity.badRequest()
                    .body(renderFormGantiPin(token, "Konfirmasi PIN tidak cocok."));
        }

        try {
            verifikasiService.gantiPin(token, pinBaru);
            return ResponseEntity.ok(renderStatusPage(
                    "PIN Berhasil Diubah",
                    "PIN transaksi 6-digit Anda telah diperbarui. Silakan kembali ke aplikasi Dompet Digital.",
                    true
            ));
        } catch (ApiException ex) {
            return ResponseEntity.status(ex.getStatus())
                    .body(renderStatusPage("Gagal Mengganti PIN", ex.getMessage(), false));
        }
    }

    /**
     * Halaman landing setelah user menyelesaikan atau menutup checkout Midtrans Snap di browser.
     */
    @GetMapping(value = "/topup-selesai", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> halamanTopUpSelesai() {
        return ResponseEntity.ok(renderStatusPage(
                "Pembayaran Diproses",
                "Proses pembayaran di Midtrans telah selesai. Silakan kembali ke aplikasi Dompet Digital dan tekan tombol Cek Status Pembayaran untuk memperbarui saldo Anda.",
                true
        ));
    }

    private String renderFormResetPassword(String token, String pesanError) {
        String safeToken = HtmlUtils.htmlEscape(token == null ? "" : token);
        String blokError = pesanError == null ? ""
                : "<div class=\"err\">" + HtmlUtils.htmlEscape(pesanError) + "</div>";

        return bungkusHtml("Reset Password", """
                <h1>Buat Password Baru</h1>
                <p>Masukkan password baru minimal 8 karakter untuk akun Dompet Digital Anda.</p>
                %s
                <form method="post" action="/verifikasi/reset-password">
                  <input type="hidden" name="token" value="%s" />
                  <label>Password Baru</label>
                  <input type="password" name="passwordBaru" minlength="8" maxlength="72" required />
                  <label>Konfirmasi Password Baru</label>
                  <input type="password" name="konfirmasiPassword" minlength="8" maxlength="72" required />
                  <button type="submit">Simpan Password Baru</button>
                </form>
                """.formatted(blokError, safeToken));
    }

    private String renderFormGantiPin(String token, String pesanError) {
        String safeToken = HtmlUtils.htmlEscape(token == null ? "" : token);
        String blokError = pesanError == null ? ""
                : "<div class=\"err\">" + HtmlUtils.htmlEscape(pesanError) + "</div>";

        return bungkusHtml("Ganti PIN Transaksi", """
                <h1>Buat PIN Baru (6 Digit)</h1>
                <p>Masukkan 6 digit angka untuk PIN transaksi akun Dompet Digital Anda.</p>
                %s
                <form method="post" action="/verifikasi/ganti-pin">
                  <input type="hidden" name="token" value="%s" />
                  <label>PIN Baru (6 angka)</label>
                  <input type="password" name="pinBaru" inputmode="numeric" pattern="\\d{6}" maxlength="6" required />
                  <label>Konfirmasi PIN Baru</label>
                  <input type="password" name="konfirmasiPin" inputmode="numeric" pattern="\\d{6}" maxlength="6" required />
                  <button type="submit">Simpan PIN Baru</button>
                </form>
                """.formatted(blokError, safeToken));
    }

    private String renderStatusPage(String judul, String pesan, boolean sukses) {
        String badgeClass = sukses ? "ok" : "err";
        return bungkusHtml(judul, """
                <h1>%s</h1>
                <div class="%s">%s</div>
                """.formatted(
                HtmlUtils.htmlEscape(judul),
                badgeClass,
                HtmlUtils.htmlEscape(pesan)
        ));
    }

    private String bungkusHtml(String title, String body) {
        return """
                <!DOCTYPE html>
                <html lang="id">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>%s - Dompet Digital</title>
                  <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif; background: #F6F8FB; color: #14193F; margin: 0; padding: 24px; display: flex; justify-content: center; align-items: center; min-height: 90vh; }
                    .card { background: #FFFFFF; border-radius: 20px; padding: 28px; width: 100%%; max-width: 400px; box-shadow: 0 10px 30px rgba(20, 25, 63, 0.08); }
                    .brand { color: #5142E6; font-weight: 700; font-size: 14px; margin-bottom: 10px; letter-spacing: 0.5px; }
                    h1 { font-size: 21px; margin: 0 0 8px; }
                    p { color: #6F7487; font-size: 14px; line-height: 1.5; margin: 0 0 20px; }
                    label { display: block; font-size: 13px; font-weight: 600; margin: 12px 0 6px; }
                    input { width: 100%%; box-sizing: border-box; padding: 12px 14px; border: 1px solid #E3E5EB; border-radius: 12px; font-size: 15px; outline: none; }
                    input:focus { border-color: #3783FB; }
                    button { width: 100%%; margin-top: 20px; padding: 13px; border: none; border-radius: 50px; background: #5142E6; color: #FFFFFF; font-size: 15px; font-weight: 600; cursor: pointer; }
                    .err { background: rgba(255, 37, 102, 0.1); color: #FF2566; padding: 12px 14px; border-radius: 12px; font-size: 13px; margin-bottom: 12px; }
                    .ok { background: rgba(34, 176, 125, 0.12); color: #22B07D; padding: 12px 14px; border-radius: 12px; font-size: 14px; line-height: 1.5; }
                  </style>
                </head>
                <body>
                  <div class="card">
                    <div class="brand">DOMPET DIGITAL</div>
                    %s
                  </div>
                </body>
                </html>
                """.formatted(HtmlUtils.htmlEscape(title), body);
    }
}
