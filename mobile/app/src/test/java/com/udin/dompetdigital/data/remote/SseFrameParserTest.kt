package com.udin.dompetdigital.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit test untuk SseFrameParser agar framing event Server-Sent Events (termasuk keepalive)
 * diproses akurat tanpa memerlukan koneksi jaringan sungguhan.
 */
class SseFrameParserTest {

    @Test
    fun prosesBaris_mengabaikanKeepaliveDanMengembalikanEventTransaksiMasuk() {
        val parser = SseFrameParser()

        // Keepalive comment dari server tidak boleh memicu frame event
        assertNull(parser.prosesBaris(": keepalive"))
        assertNull(parser.prosesBaris(""))

        // Frame event "transaksi-masuk" dengan JSON payload
        assertNull(parser.prosesBaris("id: 42"))
        assertNull(parser.prosesBaris("event: transaksi-masuk"))
        assertNull(parser.prosesBaris("data: {\"jenis\":\"TRANSFER_MASUK\",\"transaksiId\":42}"))

        val frame = parser.prosesBaris("")
        assertNotNull(frame)
        assertEquals("transaksi-masuk", frame!!.event)
        assertEquals("{\"jenis\":\"TRANSFER_MASUK\",\"transaksiId\":42}", frame.data)
    }
}
