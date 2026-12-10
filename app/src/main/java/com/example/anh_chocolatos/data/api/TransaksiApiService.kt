package com.example.anh_chocolatos.data.api

import com.example.anh_chocolatos.data.model.TransaksiModel
import retrofit2.http.GET
import retrofit2.http.Query

interface TransaksiApiService {

    // Riwayat per anggota -> GET /transaksi?anggota_id=eq.x&jenis=eq.Simpanan&order=tanggal.desc
    @GET("transaksi")
    suspend fun getByAnggota(
        @Query("anggota_id") anggotaId: String,
        @Query("jenis") jenis: String,
        @Query("order") order: String = "tanggal.desc"
    ): List<TransaksiModel>

    // Semua transaksi satu anggota (statistik Detail Anggota) -> GET /transaksi?anggota_id=eq.x&order=tanggal.desc
    @GET("transaksi")
    suspend fun getSemuaByAnggota(
        @Query("anggota_id") anggotaId: String,
        @Query("order") order: String = "tanggal.desc"
    ): List<TransaksiModel>

    // Transaksi dalam rentang tanggal (Beranda: kas per bulan & grafik)
    // -> GET /transaksi?and=(tanggal.gte.2026-04-01,tanggal.lte.2026-09-30)&select=arah,nominal,tanggal
    @GET("transaksi")
    suspend fun getByRentang(
        @Query("and") rentang: String,
        @Query("select") select: String = "arah,nominal,tanggal"
    ): List<TransaksiModel>

    // Semua transaksi (untuk menghitung Saldo Kas) -> GET /transaksi?select=arah,nominal
    @GET("transaksi")
    suspend fun getSemua(
        @Query("select") select: String = "arah,nominal,tanggal",
        @Query("jenis") jenis: String? = null
    ): List<TransaksiModel>
}
