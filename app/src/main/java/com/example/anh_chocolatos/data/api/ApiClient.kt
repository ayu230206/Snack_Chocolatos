package com.example.anh_chocolatos.data.api

import com.example.anh_chocolatos.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
object ApiClient {
    private const val SCHEMA = "mobile"
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request()
            val profileHeader = if (request.method() == "GET") "Accept-Profile" else "Content-Profile"
            val newRequest = request.newBuilder()
                .header("apikey", BuildConfig.SUPABASE_KEY)
                .header(profileHeader, SCHEMA)
                .build()
            chain.proceed(newRequest)
        }
        .build()
    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.SUPABASE_URL)   // https://<project>.supabase.co/rest/v1/
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    val userService: UserApiService by lazy { retrofit.create(UserApiService::class.java) }
    val anggotaService: AnggotaApiService by lazy { retrofit.create(AnggotaApiService::class.java) }
    val hargaTbsService: HargaTbsApiService by lazy { retrofit.create(HargaTbsApiService::class.java) }
    val transaksiService: TransaksiApiService by lazy { retrofit.create(TransaksiApiService::class.java) }
    val notifikasiService: NotifikasiApiService by lazy { retrofit.create(NotifikasiApiService::class.java) }
}
