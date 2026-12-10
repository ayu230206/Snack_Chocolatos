package com.example.anh_chocolatos.data.model

import com.google.gson.annotations.SerializedName

// Tabel mobile.anggota (CRUD Anggota)
data class AnggotaModel(
    val id: Long? = null,
    @SerializedName("no_anggota") val noAnggota: String,
    val nama: String,
    val nik: String,
    val telepon: String? = null,
    val alamat: String? = null,
    val status: String = "Aktif",               // Aktif / Pasif / Keluar
    @SerializedName("tanggal_masuk") val tanggalMasuk: String? = null,  // yyyy-MM-dd
    @SerializedName("created_at") val createdAt: String? = null
)
