package com.udin.dompetdigital.verifikasi;

import com.udin.dompetdigital.common.ApiException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

/**
 * Service pengirim email HTML menggunakan JavaMailSender (Gmail SMTP).
 * Menampilkan nama pengirim profesional ("Dompet Digital") dan tombol aksi yang rapi di kotak masuk user.
 * Dipanggil oleh: VerifikasiService.
 * Catatan keamanan: jangan pernah mencetak link atau token verifikasi ke log aplikasi.
 */
@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String pengirim;
    private final String namaPengirim;

    public EmailService(JavaMailSender mailSender,
                        @Value("${spring.mail.username:}") String pengirim,
                        @Value("${app.mail-sender-name:Dompet Digital}") String namaPengirim) {
        this.mailSender = mailSender;
        this.pengirim = pengirim;
        this.namaPengirim = namaPengirim;
    }

    /**
     * Mengirim email verifikasi HTML berisi tombol &amp; link akses satu kali pakai (berlaku 15 menit).
     * Menolak dengan 503 Service Unavailable jika MAIL_USERNAME belum diisi di .env.
     */
    public void kirimLinkVerifikasi(String emailTujuan, String namaUser, JenisTokenVerifikasi jenis, String link) {
        if (pengirim == null || pengirim.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Layanan email belum dikonfigurasi. Isi MAIL_USERNAME dan MAIL_PASSWORD di .env");
        }

        String aksi = jenis == JenisTokenVerifikasi.RESET_PASSWORD
                ? "Reset Password"
                : "Ganti PIN Transaksi";

        String html = buatTemplateHtml(namaUser, aksi, link);

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, StandardCharsets.UTF_8.name());
            helper.setFrom(pengirim, namaPengirim);
            helper.setTo(emailTujuan);
            helper.setSubject("[Dompet Digital] Link Verifikasi " + aksi);
            helper.setText(html, true);

            mailSender.send(mimeMessage);
        } catch (MessagingException | UnsupportedEncodingException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyiapkan format email verifikasi");
        } catch (MailException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Gagal mengirim email verifikasi. Periksa koneksi atau konfigurasi SMTP Gmail di .env");
        }
    }

    private String buatTemplateHtml(String namaUser, String aksi, String link) {
        String safeNama = HtmlUtils.htmlEscape(namaUser);
        String safeAksi = HtmlUtils.htmlEscape(aksi);
        String safeLink = HtmlUtils.htmlEscape(link);

        return """
                <!DOCTYPE html>
                <html lang="id">
                <body style="margin:0;padding:24px;background:#F6F8FB;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;color:#14193F;">
                  <div style="max-width:480px;margin:0 auto;background:#FFFFFF;border-radius:18px;padding:28px;border:1px solid #EFEEF1;">
                    <div style="color:#5142E6;font-weight:700;font-size:14px;letter-spacing:0.6px;margin-bottom:10px;">
                      DOMPET DIGITAL
                    </div>
                    <h2 style="margin:0 0 12px;font-size:20px;color:#14193F;">Verifikasi %s</h2>
                    <p style="margin:0 0 14px;font-size:14px;line-height:1.6;color:#4B5066;">
                      Halo <strong>%s</strong>,
                    </p>
                    <p style="margin:0 0 22px;font-size:14px;line-height:1.6;color:#4B5066;">
                      Kami menerima permintaan untuk <strong>%s</strong> akun Dompet Digital Anda.
                      Klik tombol di bawah ini untuk melanjutkan (berlaku <strong>15 menit</strong> dan hanya dapat dipakai <strong>1 kali</strong>):
                    </p>
                    <div style="text-align:center;margin:26px 0;">
                      <a href="%s" style="display:inline-block;background:#5142E6;color:#FFFFFF;text-decoration:none;font-weight:600;font-size:15px;padding:13px 28px;border-radius:50px;">
                        Lanjutkan %s
                      </a>
                    </div>
                    <p style="margin:0 0 8px;font-size:12px;color:#7A8094;">
                      Jika tombol tidak berfungsi, salin dan buka tautan berikut di browser:
                    </p>
                    <p style="margin:0 0 20px;font-size:12px;word-break:break-all;color:#3783FB;">
                      %s
                    </p>
                    <hr style="border:none;border-top:1px solid #EFEEF1;margin:20px 0;" />
                    <p style="margin:0;font-size:12px;line-height:1.5;color:#A4A8AE;">
                      Jika Anda tidak merasa melakukan permintaan ini, abaikan email ini. Jangan bagikan tautan verifikasi ini kepada siapa pun.
                    </p>
                  </div>
                </body>
                </html>
                """.formatted(safeAksi, safeNama, safeAksi, safeLink, safeAksi, safeLink);
    }
}
