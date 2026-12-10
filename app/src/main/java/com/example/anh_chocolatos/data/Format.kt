package com.example.anh_chocolatos.data

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Helper format tampilan (Rupiah & tanggal Indonesia)
object Format {
    private val localeId: Locale = Locale.forLanguageTag("id-ID")
    private val simbol = DecimalFormatSymbols(localeId)
    private val fmtTanggal = DateTimeFormatter.ofPattern("d MMM yyyy", localeId)
    private val fmtTanggalPendek = DateTimeFormatter.ofPattern("d MMM", localeId)

    // 3912.0 -> "Rp3.912", 3912.29 -> "Rp3.912,29"
    fun rupiah(nilai: Double): String = "Rp" + DecimalFormat("#,##0.##", simbol).format(nilai)

    // 1850000.0 -> "Rp1,85 jt", 950000.0 -> "Rp950 rb", 1520000000.0 -> "Rp1,52 M"
    fun rupiahSingkat(nilai: Double): String = when {
        nilai >= 1_000_000_000 -> "Rp" + DecimalFormat("#,##0.##", simbol).format(nilai / 1_000_000_000) + " M"
        nilai >= 1_000_000 -> "Rp" + DecimalFormat("#,##0.##", simbol).format(nilai / 1_000_000) + " jt"
        nilai >= 1_000 -> "Rp" + DecimalFormat("#,##0", simbol).format(nilai / 1_000) + " rb"
        else -> rupiah(nilai)
    }

    // 1500.0 -> "1.500"
    fun angka(nilai: Double): String = DecimalFormat("#,##0.##", simbol).format(nilai)

    // "2026-09-30" -> "Sep" (nama bulan singkat)
    fun bulanSingkat(iso: String): String = LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("MMM", localeId))

    // "2026-09-30" -> "30 Sep 2026"
    fun tanggal(iso: String): String = LocalDate.parse(iso).format(fmtTanggal)

    // ("2026-09-30","2026-10-06") -> "30 Sep – 6 Okt 2026", ("2026-09-23","2026-09-29") -> "23 – 29 Sep 2026"
    fun periode(mulaiIso: String, selesaiIso: String): String {
        val mulai = LocalDate.parse(mulaiIso)
        val selesai = LocalDate.parse(selesaiIso)
        val awal = when {
            mulai.year != selesai.year -> mulai.format(fmtTanggal)
            mulai.month != selesai.month -> mulai.format(fmtTanggalPendek)
            else -> mulai.dayOfMonth.toString()
        }
        return "$awal – ${selesai.format(fmtTanggal)}"
    }
}
