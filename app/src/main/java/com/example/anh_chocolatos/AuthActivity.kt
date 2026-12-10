package com.example.anh_chocolatos

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.anh_chocolatos.data.PasswordUtil
import com.example.anh_chocolatos.data.api.ApiClient
import com.example.anh_chocolatos.data.model.UserModel
import com.example.anh_chocolatos.databinding.ActivityAuthBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // Header hijau sampai ke balik status bar seperti di Figma
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            binding.appBar.setPadding(0, systemBars.top, 0, 0)
            insets
        }

        // Toolbar + tombol back
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Login"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        // ===== Tombol Masuk =====
        binding.btnLogin.setOnClickListener {
            val username = binding.inputUsername.text.toString().trim()
            val password = binding.inputPassword.text.toString()  // tidak di-trim, sama seperti saat registrasi

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Nama pengguna dan kata sandi wajib diisi", Toast.LENGTH_SHORT).show()
            } else {
                loginKeSupabase(username, password)
            }
        }

        // ===== Tombol Register With Gmail (Soal 1) =====
        binding.btnRegisterGmail.setOnClickListener {
            startActivity(Intent(this, EmailActivity::class.java))
        }

        binding.textLupaSandi.setOnClickListener {
            Snackbar.make(binding.root, "Hubungi Admin SIKUDA untuk reset kata sandi", Snackbar.LENGTH_SHORT)
                .setAction("Tutup") { }
                .show()
        }

        binding.btnSidikJari.setOnClickListener {
            Snackbar.make(binding.root, "Login sidik jari belum tersedia", Snackbar.LENGTH_SHORT).show()
        }
    }
    // Cek akun ke tabel users → GET /users?username=eq.x&password=eq.<hash>
    private fun loginKeSupabase(username: String, password: String) {
        setLoading(true)
        lifecycleScope.launch {
            try {
                val hasil = ApiClient.userService.login(
                    username = "eq.$username",
                    password = "eq.${PasswordUtil.hash(password)}"
                )
                if (hasil.isNotEmpty()) {
                    loginBerhasil(hasil.first())
                } else {
                    tampilkanLoginGagal()
                }
            } catch (e: Exception) {
                Snackbar.make(binding.root, "Gagal terhubung ke server, periksa koneksi internet", Snackbar.LENGTH_LONG).show()
            }
            setLoading(false)
        }
    }

    // Login berhasil → simpan status login → Home
    private fun loginBerhasil(user: UserModel) {
        val waktuLogin = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date())
        val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)
        val editor = sharedPref.edit()
        editor.putBoolean("isLogin", true)
        editor.putLong("userId", user.id ?: 0L)
        editor.putString("username", user.username)
        editor.putString("nama", user.nama)
        editor.putString("email", user.email)
        editor.putString("lastLogin", waktuLogin)
        editor.apply()

        Toast.makeText(this, "Login berhasil, selamat datang ${user.nama}", Toast.LENGTH_SHORT).show()
        startActivity(Intent(this, BaseActivity::class.java))
        finishAffinity()
    }

    // Login gagal → MaterialAlertDialog
    private fun tampilkanLoginGagal() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Login Gagal")
            .setMessage("Username atau password salah, silahkan coba lagi")
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun setLoading(loading: Boolean) {
        binding.btnLogin.isEnabled = !loading
        binding.btnLogin.text = if (loading) "Memproses..." else "Masuk"
    }

    // Agar tombol back di Toolbar berfungsi
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}