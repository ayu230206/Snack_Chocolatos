package com.example.anh_chocolatos.anggota

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.anh_chocolatos.R
import com.example.anh_chocolatos.data.api.ApiClient
import com.example.anh_chocolatos.data.model.AnggotaModel
import com.example.anh_chocolatos.databinding.ActivityFormAnggotaBinding
import com.google.android.material.datepicker.MaterialDatePicker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

// Satu form untuk CREATE (POST) dan UPDATE (PATCH) anggota
class FormAnggotaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFormAnggotaBinding

    private var idAnggota: Long? = null          // null = mode Tambah
    private var tanggalMasuk: LocalDate = LocalDate.now()

    private val formatTampil = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

    companion object {
        const val EXTRA_ID = "extra_id_anggota"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityFormAnggotaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        idAnggota = intent.getLongExtra(EXTRA_ID, -1L).takeIf { it > 0 }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = if (idAnggota == null) "Tambah Anggota" else "Ubah Anggota"
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back_dark)
        }

        tampilkanTanggal()
        binding.inputTanggal.setOnClickListener { bukaKalender() }

        // Anggota baru otomatis berstatus Aktif -> pilihan status hanya muncul saat Ubah
        val modeUbah = idAnggota != null
        binding.labelStatus.visibility = if (modeUbah) View.VISIBLE else View.GONE
        binding.chipGroupStatus.visibility = if (modeUbah) View.VISIBLE else View.GONE
        binding.btnSimpan.text = if (idAnggota == null) "Simpan Anggota" else "Simpan Perubahan"
        binding.btnSimpan.setOnClickListener { simpan() }

        // Mode Ubah: ambil data lama -> GET /anggota?id=eq.x
        idAnggota?.let { muatDataLama(it) }
    }

    private fun muatDataLama(id: Long) {
        lifecycleScope.launch {
            setLoading(true)
            try {
                val anggota = ApiClient.anggotaService.getAnggotaById("eq.$id").firstOrNull()
                if (anggota == null) {
                    Toast.makeText(this@FormAnggotaActivity, "Data anggota tidak ditemukan", Toast.LENGTH_SHORT).show()
                    finish()
                    return@launch
                }
                binding.inputNoAnggota.setText(anggota.noAnggota)
                binding.inputNama.setText(anggota.nama)
                binding.inputNik.setText(anggota.nik)
                binding.inputTelepon.setText(anggota.telepon.orEmpty())
                binding.inputAlamat.setText(anggota.alamat.orEmpty())
                binding.chipGroupStatus.check(
                    when (anggota.status) {
                        "Pasif" -> R.id.chipPasif
                        "Keluar" -> R.id.chipKeluar
                        else -> R.id.chipAktif
                    }
                )
                anggota.tanggalMasuk?.let { tanggalMasuk = LocalDate.parse(it) }
                tampilkanTanggal()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(this@FormAnggotaActivity, "Gagal memuat data, periksa koneksi internet", Toast.LENGTH_SHORT).show()
                finish()
            } finally {
                setLoading(false)
            }
        }
    }

    // ================= CREATE / UPDATE =================
    private fun simpan() {
        val noAnggota = binding.inputNoAnggota.text.toString().trim().uppercase()
        val nama = binding.inputNama.text.toString().trim()
        val nik = binding.inputNik.text.toString().trim()
        val telepon = binding.inputTelepon.text.toString().trim()
        val alamat = binding.inputAlamat.text.toString().trim()
        val status = if (idAnggota == null) "Aktif" else when (binding.chipGroupStatus.checkedChipId) {
            R.id.chipPasif -> "Pasif"
            R.id.chipKeluar -> "Keluar"
            else -> "Aktif"
        }

        // Validasi
        binding.layoutNoAnggota.error = if (noAnggota.isEmpty()) "No. anggota wajib diisi" else null
        binding.layoutNama.error = if (nama.isEmpty()) "Nama wajib diisi" else null
        binding.layoutNik.error = if (nik.length != 16) "NIK harus 16 digit" else null
        if (noAnggota.isEmpty() || nama.isEmpty() || nik.length != 16) return

        val anggota = AnggotaModel(
            noAnggota = noAnggota,
            nama = nama,
            nik = nik,
            telepon = telepon.ifEmpty { null },
            alamat = alamat.ifEmpty { null },
            status = status,
            tanggalMasuk = tanggalMasuk.toString()   // yyyy-MM-dd
        )

        lifecycleScope.launch {
            setLoading(true)
            try {
                val id = idAnggota
                if (id == null) {
                    ApiClient.anggotaService.tambahAnggota(anggota)               // POST
                    Toast.makeText(this@FormAnggotaActivity, "$nama berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                } else {
                    ApiClient.anggotaService.ubahAnggota("eq.$id", anggota)        // PATCH
                    Toast.makeText(this@FormAnggotaActivity, "Data $nama berhasil diubah", Toast.LENGTH_SHORT).show()
                }
                finish()   // kembali ke Data Anggota -> onResume() memuat ulang data
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                if (e.code() == 409) {
                    binding.layoutNoAnggota.error = "No. anggota $noAnggota sudah dipakai"
                } else {
                    Toast.makeText(this@FormAnggotaActivity, "Gagal menyimpan (kode ${e.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@FormAnggotaActivity, "Gagal menyimpan, periksa koneksi internet", Toast.LENGTH_SHORT).show()
            } finally {
                setLoading(false)
            }
        }
    }

    // ================= TANGGAL MASUK =================
    private fun bukaKalender() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Tanggal Masuk")
            .setSelection(tanggalMasuk.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            .build()
        picker.addOnPositiveButtonClickListener { millis ->
            tanggalMasuk = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
            tampilkanTanggal()
        }
        picker.show(supportFragmentManager, "TANGGAL_MASUK")
    }

    private fun tampilkanTanggal() {
        binding.inputTanggal.setText(tanggalMasuk.format(formatTampil))
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSimpan.isEnabled = !loading
    }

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
