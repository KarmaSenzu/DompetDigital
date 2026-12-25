package com.udin.dompetdigital.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.udin.dompetdigital.MainActivity
import com.udin.dompetdigital.R
import com.udin.dompetdigital.data.remote.RiwayatTransaksiResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PopupNotifikasi(
    val id: Long,
    val judul: String,
    val pesan: String,
    val positif: Boolean = true,
)

/**
 * Pengelola notifikasi transaksi DompetKu:
 * 1. Mengirim notifikasi sistem Android (Heads-Up Notification) melalui NotificationChannel.
 * 2. Memancarkan StateFlow PopupNotifikasi agar banner popup mengambang tampil di dalam aplikasi.
 * 3. Melacak jumlah notifikasi transaksi yang belum dibaca untuk badge lonceng di Beranda.
 */
class NotifikasiManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private val _popupAktif = MutableStateFlow<PopupNotifikasi?>(null)
    val popupAktif: StateFlow<PopupNotifikasi?> = _popupAktif.asStateFlow()

    private val _terakhirDibacaId = MutableStateFlow(prefs.getLong(KEY_LAST_READ_ID, -1L))
    val terakhirDibacaId: StateFlow<Long> = _terakhirDibacaId.asStateFlow()

    init {
        buatChannelNotifikasi()
    }

    private fun buatChannelNotifikasi() {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Notifikasi Transaksi DompetKu",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Pemberitahuan dana masuk, top up berhasil, dan status transfer"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Memeriksa apakah ada transaksi baru (misalnya dana transfer masuk dari user lain)
     * sejak pengecekan terakhir, lalu menampilkan popup banner dan notifikasi sistem.
     * Parameter [dariRealtime] true menandakan panggilan dipicu langsung oleh push SSE server
     * sehingga transaksi pertama akun baru sekalipun tetap memicu popup instan.
     */
    @Synchronized
    fun periksaTransaksiBaru(
        daftar: List<RiwayatTransaksiResponse>,
        dariRealtime: Boolean = false,
    ) {
        if (daftar.isEmpty()) return
        val idTerbaru = daftar.maxOf { it.id }
        val idTerakhirDiumumkan = prefs.getLong(KEY_LAST_ANNOUNCED_ID, 0L)

        if (idTerakhirDiumumkan == 0L) {
            if (!dariRealtime) {
                // Inisialisasi awal agar riwayat lama tidak membanjiri popup saat pertama kali masuk
                prefs.edit().putLong(KEY_LAST_ANNOUNCED_ID, idTerbaru).apply()
                if (_terakhirDibacaId.value < 0L) {
                    prefs.edit().putLong(KEY_LAST_READ_ID, idTerbaru).apply()
                    _terakhirDibacaId.value = idTerbaru
                }
                return
            }
            if (_terakhirDibacaId.value < 0L) {
                prefs.edit().putLong(KEY_LAST_READ_ID, 0L).apply()
                _terakhirDibacaId.value = 0L
            }
        } else if (idTerbaru <= idTerakhirDiumumkan) {
            return
        }

        prefs.edit().putLong(KEY_LAST_ANNOUNCED_ID, idTerbaru).apply()
        val baruList = if (idTerakhirDiumumkan == 0L) {
            listOfNotNull(daftar.maxByOrNull { it.id })
        } else {
            daftar.filter { it.id > idTerakhirDiumumkan }.sortedBy { it.id }
        }
        val transaksiTerbaru = baruList.lastOrNull() ?: return

        val adalahTopUp = transaksiTerbaru.jenis.equals("TOPUP", ignoreCase = true)
        val adalahMasuk = adalahTopUp || transaksiTerbaru.arah.equals("MASUK", ignoreCase = true)

        if (adalahMasuk) {
            val judul = if (adalahTopUp) "Top Up Saldo Berhasil!" else "Dana Masuk!"
            val pengirim = if (adalahTopUp) {
                transaksiTerbaru.catatan ?: "iPaymu Payment"
            } else {
                "Dari ${transaksiTerbaru.namaPengirim ?: "Pengirim"}"
            }
            val pesan = "+ ${RupiahFormatter.format(transaksiTerbaru.jumlah)} • $pengirim"
            tampilkanNotifikasiLangsung(judul = judul, pesan = pesan, positif = true)
        }
    }

    /**
     * Menampilkan popup mengambang di dalam aplikasi sekaligus mengirim notifikasi heads-up Android OS.
     */
    fun tampilkanNotifikasiLangsung(
        judul: String,
        pesan: String,
        positif: Boolean = true,
    ) {
        val idUnik = System.currentTimeMillis()
        _popupAktif.value = PopupNotifikasi(
            id = idUnik,
            judul = judul,
            pesan = pesan,
            positif = positif,
        )
        kirimNotifikasiSistem(idUnik.toInt(), judul, pesan)
    }

    fun tutupPopup() {
        _popupAktif.value = null
    }

    fun hitungBelumDibaca(daftar: List<RiwayatTransaksiResponse>): Int {
        val batas = _terakhirDibacaId.value
        return if (batas < 0L) 0 else daftar.count { it.id > batas }
    }

    fun tandaiSemuaDibaca(daftar: List<RiwayatTransaksiResponse>) {
        if (daftar.isEmpty()) return
        val idTerbaru = daftar.maxOf { it.id }
        prefs.edit()
            .putLong(KEY_LAST_READ_ID, idTerbaru)
            .putLong(KEY_LAST_ANNOUNCED_ID, maxOf(idTerbaru, prefs.getLong(KEY_LAST_ANNOUNCED_ID, 0L)))
            .apply()
        _terakhirDibacaId.value = idTerbaru
    }

    fun resetSaatLogout() {
        prefs.edit().clear().apply()
        _terakhirDibacaId.value = -1L
        _popupAktif.value = null
    }

    private fun kirimNotifikasiSistem(notifId: Int, judul: String, pesan: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val izin = ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS)
            if (izin != PackageManager.PERMISSION_GRANTED) return
        }

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_dompetku_gold)
            .setContentTitle(judul)
            .setContentText(pesan)
            .setStyle(NotificationCompat.BigTextStyle().bigText(pesan))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        try {
            NotificationManagerCompat.from(appContext).notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // Abaikan bila pengguna belum memberi izin notifikasi di perangkat
        }
    }

    companion object {
        private const val PREF_NAME = "dompetku_notifikasi_prefs"
        private const val KEY_LAST_READ_ID = "last_read_tx_id"
        private const val KEY_LAST_ANNOUNCED_ID = "last_announced_tx_id"
        private const val CHANNEL_ID = "dompetku_transaksi"
    }
}
