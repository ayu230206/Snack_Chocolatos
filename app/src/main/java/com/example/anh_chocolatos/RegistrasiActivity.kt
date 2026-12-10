package com.example.anh_chocolatos

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.anh_chocolatos.data.PasswordUtil
import com.example.anh_chocolatos.data.api.ApiClient
import com.example.anh_chocolatos.data.model.UserModel
import com.example.anh_chocolatos.databinding.ActivityRegistrasiBinding
import kotlinx.coroutines.launch

class RegistrasiActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrasiBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegistrasiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Email dari EmailActivity, otomatis terisi dan tidak bisa diubah
        val emailDariGmail = intent.getStringExtra("email") ?: ""
        binding.inputEmail.setText(emailDariGmail)
        binding.inputEmail.isEnabled = false

        binding.btnRegistrasi.setOnClickListener {
            val nama = binding.inputNama.text.toString().trim()
            val email = binding.inputEmail.text.toString().trim().lowercase()
            val username = binding.inputUsername.text.toString().trim()
            val password = binding.inputPassword.text.toString()

            if (nama.isEmpty() || email.isEmpty() || username.isEmpty() || password.isEmpty()) {
                // Semua field wajib diisi
                Toast.makeText(this, "Semua field wajib diisi", Toast.LENGTH_SHORT).show()
            } else if (password.length < 6) {
                // Password minimal 6 karakter
                Toast.makeText(this, "Password minimal 6 karakter", Toast.LENGTH_SHORT).show()
            } else if (username.contains(" ")) {
                // Username tidak boleh mengandung spasi
                Toast.makeText(this, "Username tidak boleh mengandung spasi", Toast.LENGTH_SHORT).show()
            } else {
                // Lolos validasi → INSERT ke tabel users di Supabase
                registerKeSupabase(nama, email, username, password)
            }
        }
    }

    private fun registerKeSupabase(nama: String, email: String, username: String, password: String) {
        setLoading(true)
        lifecycleScope.launch {
            try {
                // 1. Cek username / email sudah dipakai → GET /users?or=(username.eq."x",email.eq."y")
                val sudahAda = ApiClient.userService.cekTerdaftar("(username.eq.\"$username\",email.eq.\"$email\")")
                if (sudahAda.isNotEmpty()) {
                    val pesan = if (sudahAda.any { it.username == username }) "Username sudah dipakai" else "Email sudah terdaftar"
                    Toast.makeText(this@RegistrasiActivity, pesan, Toast.LENGTH_SHORT).show()
                    setLoading(false)
                    return@launch
                }

                // 2. Simpan akun baru → POST /users
                val userBaru = UserModel(
                    nama = nama,
                    email = email,
                    username = username,
                    password = PasswordUtil.hash(password)
                )
                ApiClient.userService.register(userBaru)

                // 3. Tampilkan halaman informasi "Registrasi Berhasil"
                startActivity(Intent(this@RegistrasiActivity, RegistrasiBerhasilActivity::class.java))
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@RegistrasiActivity, "Registrasi gagal: periksa koneksi internet", Toast.LENGTH_SHORT).show()
                setLoading(false)
            }
        }
    }

    // Tombol dinonaktifkan selama proses agar tidak terkirim dua kali
    private fun setLoading(loading: Boolean) {
        binding.btnRegistrasi.isEnabled = !loading
        binding.btnRegistrasi.text = if (loading) "Memproses..." else "Registrasi"
    }
}
