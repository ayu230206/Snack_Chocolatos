package com.example.anh_chocolatos.data.model

import com.google.gson.annotations.SerializedName

// Tabel mobile.notifikasi
data class NotifikasiModel(
    val id: Long? = null,
    val judul: String,
    val pesan: String,
    val kategori: String,        // Transaksi / Harga TBS / Anggota
    val ikon: String = "info",   // peringatan, masuk, keluar, tag, anggota, anggota_terima, anggota_keluar, dokumen, koin, tren_turun, jam
    @SerializedName("sudah_dibaca") val sudahDibaca: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null
)
