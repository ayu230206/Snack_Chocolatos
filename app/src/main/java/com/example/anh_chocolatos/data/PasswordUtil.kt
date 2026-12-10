package com.example.anh_chocolatos.data

import java.security.MessageDigest

// Password tidak disimpan apa adanya di tabel users, tapi di-hash SHA-256 dulu
object PasswordUtil {
    fun hash(password: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(password.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
