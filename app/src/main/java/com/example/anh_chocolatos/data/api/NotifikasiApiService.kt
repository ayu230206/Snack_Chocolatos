package com.example.anh_chocolatos.data.api

import com.example.anh_chocolatos.data.model.NotifikasiModel
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Query

interface NotifikasiApiService {

    // READ -> GET /notifikasi?order=created_at.desc[&kategori=eq.Transaksi]
    @GET("notifikasi")
    suspend fun getNotifikasi(
        @Query("order") order: String = "created_at.desc",
        @Query("kategori") kategori: String? = null
    ): List<NotifikasiModel>

    // Tandai satu dibaca -> PATCH /notifikasi?id=eq.x  body {"sudah_dibaca": true}
    @PATCH("notifikasi")
    suspend fun tandaiDibaca(
        @Query("id") id: String,
        @Body body: Map<String, Boolean> = mapOf("sudah_dibaca" to true)
    ): Response<Unit>

    // Tandai semua dibaca -> PATCH /notifikasi?sudah_dibaca=eq.false
    @PATCH("notifikasi")
    suspend fun tandaiSemuaDibaca(
        @Query("sudah_dibaca") filter: String = "eq.false",
        @Body body: Map<String, Boolean> = mapOf("sudah_dibaca" to true)
    ): Response<Unit>
}
