package com.udin.dompetdigital.util

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Helper pemformatan angka uang Rupiah berbasis BigDecimal (bukan Double/Float agar tidak ada error presisi).
 * Dipakai oleh: HomeScreen (saldo kartu), HistoryScreen, TransferAmountScreen, dan TransferSuccessScreen.
 */
object RupiahFormatter {

    private val simbolIndonesia = DecimalFormatSymbols(Locale("id", "ID")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    /**
     * Mengubah BigDecimal menjadi teks Rupiah rapi, misalnya:
     * 100000.00 -> "Rp 100.000"
     * 25500.50  -> "Rp 25.500,50"
     */
    fun format(nominal: BigDecimal): String {
        val tanpaNolEkor = nominal.stripTrailingZeros()
        val punyaDesimal = tanpaNolEkor.scale() > 0
        val pola = if (punyaDesimal) "#,##0.00" else "#,##0"
        val formatter = DecimalFormat(pola, simbolIndonesia)
        return "Rp ${formatter.format(nominal)}"
    }

    /**
     * Memformat string digit angka mentah dari keypad transfer menjadi tampilan ribuan (misal "25000" -> "25.000").
     */
    fun formatInputKeypad(digitMentah: String): String {
        if (digitMentah.isBlank()) return "0"
        val angka = digitMentah.toBigDecimalOrNull() ?: return "0"
        val formatter = DecimalFormat("#,##0", simbolIndonesia)
        return formatter.format(angka)
    }
}
