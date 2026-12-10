package com.example.anh_chocolatos.data.model

import com.google.gson.annotations.SerializedName

// Tabel mobile.transaksi (riwayat anggota & kas di Beranda)
data class TransaksiModel(
    val id: Long? = null,
    @SerializedName("anggota_id") val anggotaId: Long? = null,
    val jenis: String,           // Simpanan / Penjualan TBS / Pembelian / Penyaluran Dana / Operasional / Rekap
    val judul: String,
    val keterangan: String? = null,
    val arah: String,            // masuk / keluar
    val nominal: Double,
    val tanggal: String,         // yyyy-MM-dd
    @SerializedName("berat_kg") val beratKg: Double? = null,          // khusus Penjualan TBS
    @SerializedName("harga_per_kg") val hargaPerKg: Double? = null,   // khusus Penjualan TBS
    @SerializedName("created_at") val createdAt: String? = null
)
