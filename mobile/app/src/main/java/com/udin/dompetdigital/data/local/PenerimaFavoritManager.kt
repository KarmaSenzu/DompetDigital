package com.udin.dompetdigital.data.local

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class PenerimaFavorit(
    val nomorRekening: String,
    val nama: String,
    val disimpanPada: Long = System.currentTimeMillis(),
)

/**
 * Penyimpan daftar rekening penerima favorit di SharedPreferences lokal perangkat.
 * Memungkinkan user menyimpan hasil "Cek Rekening" maupun "Penerima Terbaru" agar
 * tidak perlu mengetik ulang nomor rekening saat ingin transfer kembali.
 */
class PenerimaFavoritManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val listType = object : TypeToken<List<PenerimaFavorit>>() {}.type

    fun ambilSemua(): List<PenerimaFavorit> {
        val json = prefs.getString(KEY_FAVORIT, null) ?: return emptyList()
        return try {
            gson.fromJson<List<PenerimaFavorit>>(json, listType)
                ?.sortedByDescending { it.disimpanPada }
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun adalahFavorit(nomorRekening: String): Boolean {
        val target = nomorRekening.trim()
        return ambilSemua().any { it.nomorRekening == target }
    }

    fun simpan(nomorRekening: String, nama: String): List<PenerimaFavorit> {
        val bersih = nomorRekening.trim()
        if (bersih.isBlank() || nama.isBlank()) return ambilSemua()

        val daftarBaru = ambilSemua()
            .filterNot { it.nomorRekening == bersih }
            .toMutableList()
        daftarBaru.add(0, PenerimaFavorit(bersih, nama.trim()))
        val dibatasi = daftarBaru.take(MAX_FAVORIT)
        prefs.edit().putString(KEY_FAVORIT, gson.toJson(dibatasi)).apply()
        return dibatasi
    }

    fun hapus(nomorRekening: String): List<PenerimaFavorit> {
        val bersih = nomorRekening.trim()
        val daftarBaru = ambilSemua().filterNot { it.nomorRekening == bersih }
        prefs.edit().putString(KEY_FAVORIT, gson.toJson(daftarBaru)).apply()
        return daftarBaru
    }

    companion object {
        private const val PREF_NAME = "dompet_digital_favorit_prefs"
        private const val KEY_FAVORIT = "daftar_penerima_favorit"
        private const val MAX_FAVORIT = 30
    }
}
