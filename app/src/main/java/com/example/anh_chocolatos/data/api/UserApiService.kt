package com.example.anh_chocolatos.data.api

import com.example.anh_chocolatos.data.model.UserModel
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

interface UserApiService {

    // Register -> POST /users
    @Headers("Prefer: return=representation")
    @POST("users")
    suspend fun register(@Body user: UserModel): List<UserModel>

    // Login -> GET /users?username=eq.x&password=eq.y
    @GET("users")
    suspend fun login(
        @Query("username") username: String,   // isi: "eq.$username"
        @Query("password") password: String    // isi: "eq.$password"
    ): List<UserModel>

    // Cek username / email sudah dipakai -> GET /users?or=(username.eq.x,email.eq.y)
    @GET("users")
    suspend fun cekTerdaftar(@Query("or") filter: String): List<UserModel>
}
