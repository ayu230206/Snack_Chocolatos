package com.example.anh_chocolatos.data.model

import com.google.gson.annotations.SerializedName

// Tabel mobile.harga_tbs (CRUD Harga TBS)
data class HargaTbsModel(
    val id: Long? = null,
    @SerializedName("periode_mulai") val periodeMulai: String,      // yyyy-MM-dd
    @SerializedName("periode_selesai") val periodeSelesai: String,  // yyyy-MM-dd
    val jenis: String = "Plasma",                                   // Plasma / Swadaya
    @SerializedName("umur_tanaman") val umurTanaman: Int = 9,
    @SerializedName("harga_per_kg") val hargaPerKg: Double,
    @SerializedName("created_at") val createdAt: String? = null
)
