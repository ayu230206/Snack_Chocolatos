package com.example.anh_chocolatos.notifikasi

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import com.example.anh_chocolatos.R

// Kolom "ikon" di tabel notifikasi -> gambar & warna (sesuai Figma 16, 39–41)
data class NotifikasiIkon(
    @DrawableRes val gambar: Int,
    @ColorRes val warnaLatar: Int,
    @ColorRes val warnaIkon: Int
) {
    companion object {
        fun dari(ikon: String): NotifikasiIkon = when (ikon) {
            "peringatan" -> NotifikasiIkon(R.drawable.ic_peringatan, R.color.sikuda_tint_merah, R.color.sikuda_kas_keluar)
            "masuk" -> NotifikasiIkon(R.drawable.ic_panah_masuk, R.color.sikuda_hijau_soft, R.color.sikuda_kas_masuk)
            "keluar" -> NotifikasiIkon(R.drawable.ic_panah_keluar, R.color.sikuda_tint_merah, R.color.sikuda_kas_keluar)
            "tag" -> NotifikasiIkon(R.drawable.ic_tag, R.color.sikuda_tint_oranye, R.color.sikuda_accent)
            "tren_turun" -> NotifikasiIkon(R.drawable.ic_tren_turun, R.color.sikuda_tint_oranye, R.color.sikuda_accent)
            "tren_naik" -> NotifikasiIkon(R.drawable.ic_tren_naik, R.color.sikuda_hijau_soft, R.color.sikuda_kas_masuk)
            "jam" -> NotifikasiIkon(R.drawable.ic_jam, R.color.sikuda_tint_oranye, R.color.sikuda_accent)
            "anggota" -> NotifikasiIkon(R.drawable.ic_anggota, R.color.sikuda_tint_biru, R.color.sikuda_info)
            "anggota_terima" -> NotifikasiIkon(R.drawable.ic_anggota_terima, R.color.sikuda_hijau_soft, R.color.sikuda_primary)
            "anggota_keluar" -> NotifikasiIkon(R.drawable.ic_anggota_keluar, R.color.sikuda_tint_abu, R.color.sikuda_teks_2)
            "dokumen" -> NotifikasiIkon(R.drawable.ic_dokumen, R.color.sikuda_hijau_soft, R.color.sikuda_primary)
            "koin" -> NotifikasiIkon(R.drawable.ic_koin, R.color.sikuda_hijau_soft, R.color.sikuda_primary)
            else -> NotifikasiIkon(R.drawable.ic_info, R.color.sikuda_hijau_soft, R.color.sikuda_primary)
        }
    }
}
