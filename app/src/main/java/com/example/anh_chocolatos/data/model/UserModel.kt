package com.example.anh_chocolatos.data.model

import com.google.gson.annotations.SerializedName

// Tabel mobile.users (Register & Login)
data class UserModel(
    val id: Long? = null,                       // null saat insert, diisi otomatis oleh Supabase
    val nama: String,
    val email: String,
    val username: String,
    val password: String,
    @SerializedName("created_at") val createdAt: String? = null
)
