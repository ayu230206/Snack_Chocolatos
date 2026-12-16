package com.example.anh_chocolatos.data.api

import com.example.anh_chocolatos.data.model.AnggotaModel
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface AnggotaApiService {
    // READ -> GET /anggota?order=nama.asc[&status=eq.Aktif][&or=(nama.ilike.*x*,nik.ilike.*x*)]
    @GET("anggota")
    suspend fun getAnggota(
        @Query("order") order: String = "nama.asc",
        @Query("status") status: String? = null,
        @Query("or") cari: String? = null
    ): List<AnggotaModel>
    // READ satu anggota -> GET /anggota?id=eq.x
    @GET("anggota")
    suspend fun getAnggotaById(@Query("id") id: String): List<AnggotaModel>
    // Pertemuan 14: cari anggota dari hasil scan QR -> GET /anggota?no_anggota=eq.KUD-0457
    @GET("anggota")
    suspend fun getAnggotaByNo(@Query("no_anggota") noAnggota: String): List<AnggotaModel>

    // CREATE -> POST /anggota
    @Headers("Prefer: return=representation")
    @POST("anggota")
    suspend fun tambahAnggota(@Body anggota: AnggotaModel): List<AnggotaModel>
    // UPDATE -> PATCH /anggota?id=eq.x
    @Headers("Prefer: return=representation")
    @PATCH("anggota")
    suspend fun ubahAnggota(
        @Query("id") id: String,
        @Body anggota: AnggotaModel
    ): List<AnggotaModel>
    // DELETE -> DELETE /anggota?id=eq.x
    @DELETE("anggota")
    suspend fun hapusAnggota(@Query("id") id: String): Response<Unit>
}
