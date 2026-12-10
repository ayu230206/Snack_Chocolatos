package com.example.anh_chocolatos.data.api

import com.example.anh_chocolatos.data.model.HargaTbsModel
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface HargaTbsApiService {
    // READ -> GET /harga_tbs?order=periode_mulai.desc[&jenis=eq.Plasma][&limit=1]
    @GET("harga_tbs")
    suspend fun getHargaTbs(
        @Query("order") order: String = "periode_mulai.desc",
        @Query("jenis") jenis: String? = null,
        @Query("limit") limit: Int? = null
    ): List<HargaTbsModel>
    // READ satu data -> GET /harga_tbs?id=eq.x
    @GET("harga_tbs")
    suspend fun getHargaById(@Query("id") id: String): List<HargaTbsModel>
    // CREATE -> POST /harga_tbs
    @Headers("Prefer: return=representation")
    @POST("harga_tbs")
    suspend fun tambahHarga(@Body harga: HargaTbsModel): List<HargaTbsModel>
    // UPDATE -> PATCH /harga_tbs?id=eq.x
    @Headers("Prefer: return=representation")
    @PATCH("harga_tbs")
    suspend fun ubahHarga(
        @Query("id") id: String,
        @Body harga: HargaTbsModel
    ): List<HargaTbsModel>
    // DELETE -> DELETE /harga_tbs?id=eq.x
    @DELETE("harga_tbs")
    suspend fun hapusHarga(@Query("id") id: String): Response<Unit>
}
