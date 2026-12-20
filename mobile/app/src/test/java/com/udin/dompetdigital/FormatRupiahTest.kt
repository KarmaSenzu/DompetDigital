package com.udin.dompetdigital

import com.udin.dompetdigital.util.RupiahFormatter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class FormatRupiahTest {

    @Test
    fun formatBigDecimalTanpaDesimal_menampilkanRibuanTanpaKomaNol() {
        assertEquals("Rp 100.000", RupiahFormatter.format(BigDecimal("100000.00")))
        assertEquals("Rp 0", RupiahFormatter.format(BigDecimal.ZERO))
    }

    @Test
    fun formatBigDecimalDenganDesimal_menampilkanDuaAngkaDesimal() {
        assertEquals("Rp 25.500,50", RupiahFormatter.format(BigDecimal("25500.50")))
    }

    @Test
    fun formatInputKeypad_mengubahDigitMenjadiRibuan() {
        assertEquals("0", RupiahFormatter.formatInputKeypad(""))
        assertEquals("25.000", RupiahFormatter.formatInputKeypad("25000"))
    }
}
