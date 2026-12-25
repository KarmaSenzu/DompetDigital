package com.udin.dompetdigital.data.remote

import com.udin.dompetdigital.BuildConfig
import com.udin.dompetdigital.data.local.TokenManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.math.BigDecimal

/**
 * Payload JSON event SSE "transaksi-masuk" dari GET /api/notifikasi/stream.
 */
data class NotifikasiSsePayload(
    val jenis: String? = null,
    val judul: String? = null,
    val pesan: String? = null,
    val transaksiId: Long? = null,
    val jumlah: BigDecimal? = null,
)

/**
 * Parser baris Server-Sent Events (W3C SSE) untuk membaca frame event/data dan mengabaikan comment keepalive.
 */
class SseFrameParser {
    private var eventName: String? = null
    private val dataBuffer = StringBuilder()

    data class SseFrame(
        val event: String,
        val data: String,
    )

    fun prosesBaris(baris: String): SseFrame? {
        if (baris.isEmpty()) {
            if (dataBuffer.isEmpty() && eventName == null) {
                return null
            }
            val hasil = SseFrame(
                event = eventName ?: "message",
                data = dataBuffer.toString().trimEnd('\n'),
            )
            reset()
            return hasil
        }

        if (baris.startsWith(":")) {
            return null
        }

        when {
            baris.startsWith("event:") -> {
                eventName = baris.removePrefix("event:").trim()
            }
            baris.startsWith("data:") -> {
                val nilai = baris.removePrefix("data:").let {
                    if (it.startsWith(" ")) it.substring(1) else it
                }
                if (dataBuffer.isNotEmpty()) {
                    dataBuffer.append('\n')
                }
                dataBuffer.append(nilai)
            }
        }
        return null
    }

    fun reset() {
        eventName = null
        dataBuffer.clear()
    }
}

/**
 * Client Server-Sent Events (SSE) real-time yang mendengarkan /api/notifikasi/stream di background
 * sehingga penerima langsung mendapat notifikasi dan pembaruan saldo tanpa menunggu pull-to-refresh.
 */
class RealtimeNotifikasiClient(
    private val tokenManager: TokenManager,
    private val httpClient: OkHttpClient = ApiClient.buatSseHttpClient(tokenManager),
    private val baseUrl: String = BuildConfig.BASE_URL,
) {
    private var jobStream: Job? = null
    @Volatile
    private var panggilanAktif: Call? = null

    /**
     * Memastikan koneksi SSE berjalan selama user masih login. Aman dipanggil berulang kali.
     */
    @Synchronized
    fun pastikanTerhubung(
        scope: CoroutineScope,
        onTransaksiMasuk: suspend (NotifikasiSsePayload?) -> Unit,
        onSesiHabis: suspend () -> Unit,
    ) {
        if (tokenManager.ambilToken().isNullOrBlank()) {
            hentikan()
            return
        }
        if (jobStream?.isActive == true) {
            return
        }

        jobStream = scope.launch(Dispatchers.IO) {
            var jedaReconnectMs = INITIAL_RETRY_DELAY_MS
            val streamUrl = "${baseUrl.trimEnd('/')}/api/notifikasi/stream"

            while (isActive && !tokenManager.ambilToken().isNullOrBlank()) {
                val request = Request.Builder()
                    .url(streamUrl)
                    .header("Accept", "text/event-stream")
                    .header("Cache-Control", "no-cache")
                    .build()

                val call = httpClient.newCall(request)
                panggilanAktif = call

                var perluReconnect = true
                try {
                    call.execute().use { response ->
                        if (response.code == 401) {
                            perluReconnect = false
                            onSesiHabis()
                            return@use
                        }
                        if (response.isSuccessful) {
                            jedaReconnectMs = INITIAL_RETRY_DELAY_MS
                            val source = response.body?.source()
                            if (source != null) {
                                val parser = SseFrameParser()
                                while (isActive) {
                                    val baris = source.readUtf8Line() ?: break
                                    val frame = parser.prosesBaris(baris) ?: continue
                                    if (frame.event == "transaksi-masuk") {
                                        val payload = try {
                                            ApiClient.gson.fromJson(frame.data, NotifikasiSsePayload::class.java)
                                        } catch (_: Exception) {
                                            null
                                        }
                                        onTransaksiMasuk(payload)
                                    }
                                }
                            }
                        }
                    }
                } catch (_: IOException) {
                    // Putus sementara (tunnel idle, perpindahan jaringan, atau dibatalkan saat logout)
                } finally {
                    panggilanAktif = null
                }

                if (!perluReconnect || !isActive || tokenManager.ambilToken().isNullOrBlank()) {
                    break
                }
                delay(jedaReconnectMs)
                jedaReconnectMs = (jedaReconnectMs * 2).coerceAtMost(MAX_RETRY_DELAY_MS)
            }
        }
    }

    @Synchronized
    fun hentikan() {
        panggilanAktif?.cancel()
        panggilanAktif = null
        jobStream?.cancel()
        jobStream = null
    }

    companion object {
        private const val INITIAL_RETRY_DELAY_MS = 2_000L
        private const val MAX_RETRY_DELAY_MS = 15_000L
    }
}
