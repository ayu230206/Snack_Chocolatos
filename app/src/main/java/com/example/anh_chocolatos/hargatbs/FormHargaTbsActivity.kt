package com.example.anh_chocolatos.hargatbs

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.util.Pair
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.anh_chocolatos.R
import com.example.anh_chocolatos.data.Format
import com.example.anh_chocolatos.data.api.ApiClient
import com.example.anh_chocolatos.data.model.HargaTbsModel
import com.example.anh_chocolatos.databinding.ActivityFormHargaTbsBinding
import com.google.android.material.datepicker.MaterialDatePicker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// Satu form untuk CREATE (POST) dan UPDATE (PATCH) harga TBS
class FormHargaTbsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFormHargaTbsBinding

    private var idHarga: Long? = null           // null = mode Tambah
    private var periodeMulai: LocalDate = LocalDate.now()
    private var periodeSelesai: LocalDate = LocalDate.now().plusDays(6)

    companion object {
        const val EXTRA_ID = "extra_id_harga"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityFormHargaTbsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        idHarga = intent.getLongExtra(EXTRA_ID, -1L).takeIf { it > 0 }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = if (idHarga == null) "Tambah Harga TBS" else "Ubah Harga TBS"
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back_dark)
        }

        tampilkanPeriode()
        binding.inputPeriode.setOnClickListener { bukaKalender() }
        binding.btnSimpan.text = if (idHarga == null) "Simpan Harga" else "Simpan Perubahan"
        binding.btnSimpan.setOnClickListener { simpan() }

        val id = idHarga
        if (id == null) usulkanPeriodeBerikutnya() else muatDataLama(id)
    }

    // Mode Tambah: periode otomatis lanjut dari periode terakhir (1 minggu)
    private fun usulkanPeriodeBerikutnya() {
        lifecycleScope.launch {
            try {
                val terakhir = ApiClient.hargaTbsService.getHargaTbs(limit = 1).firstOrNull() ?: return@launch
                periodeMulai = LocalDate.parse(terakhir.periodeSelesai).plusDays(1)
                periodeSelesai = periodeMulai.plusDays(6)
                tampilkanPeriode()
                binding.inputHarga.hint = "terakhir: ${Format.rupiah(terakhir.hargaPerKg)}"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // tetap pakai periode minggu ini
            }
        }
    }

    // Mode Ubah: GET /harga_tbs?id=eq.x lalu isi form
    private fun muatDataLama(id: Long) {
        lifecycleScope.launch {
            setLoading(true)
            try {
                val harga = ApiClient.hargaTbsService.getHargaById("eq.$id").firstOrNull()
                if (harga == null) {
                    Toast.makeText(this@FormHargaTbsActivity, "Data harga tidak ditemukan", Toast.LENGTH_SHORT).show()
                    finish()
                    return@launch
                }
                periodeMulai = LocalDate.parse(harga.periodeMulai)
                periodeSelesai = LocalDate.parse(harga.periodeSelesai)
                tampilkanPeriode()
                binding.chipGroupJenis.check(if (harga.jenis == "Swadaya") R.id.chipSwadaya else R.id.chipPlasma)
                binding.inputUmur.setText(harga.umurTanaman.toString())
                val hargaTeks = if (harga.hargaPerKg % 1.0 == 0.0) harga.hargaPerKg.toLong().toString() else harga.hargaPerKg.toString()
                binding.inputHarga.setText(hargaTeks)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(this@FormHargaTbsActivity, "Gagal memuat data, periksa koneksi internet", Toast.LENGTH_SHORT).show()
                finish()
            } finally {
                setLoading(false)
            }
        }
    }

    // ================= CREATE / UPDATE =================
    private fun simpan() {
        val jenis = if (binding.chipGroupJenis.checkedChipId == R.id.chipSwadaya) "Swadaya" else "Plasma"
        val umur = binding.inputUmur.text.toString().toIntOrNull()
        val harga = binding.inputHarga.text.toString().replace(",", ".").toDoubleOrNull()

        binding.layoutUmur.error = if (umur == null || umur !in 3..25) "Umur tanaman 3 – 25 tahun" else null
        binding.layoutHarga.error = if (harga == null || harga <= 0) "Harga per kg wajib diisi" else null
        binding.layoutPeriode.error = if (periodeSelesai.isBefore(periodeMulai)) "Periode tidak valid" else null
        if (umur == null || umur !in 3..25 || harga == null || harga <= 0 || periodeSelesai.isBefore(periodeMulai)) return

        val data = HargaTbsModel(
            periodeMulai = periodeMulai.toString(),
            periodeSelesai = periodeSelesai.toString(),
            jenis = jenis,
            umurTanaman = umur,
            hargaPerKg = harga
        )

        lifecycleScope.launch {
            setLoading(true)
            try {
                val id = idHarga
                if (id == null) {
                    ApiClient.hargaTbsService.tambahHarga(data)              // POST
                    Toast.makeText(this@FormHargaTbsActivity, "Harga TBS berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                } else {
                    ApiClient.hargaTbsService.ubahHarga("eq.$id", data)       // PATCH
                    Toast.makeText(this@FormHargaTbsActivity, "Harga TBS berhasil diubah", Toast.LENGTH_SHORT).show()
                }
                finish()   // kembali ke Riwayat Harga TBS -> onResume() memuat ulang
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                Toast.makeText(this@FormHargaTbsActivity, "Gagal menyimpan (kode ${e.code()})", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@FormHargaTbsActivity, "Gagal menyimpan, periksa koneksi internet", Toast.LENGTH_SHORT).show()
            } finally {
                setLoading(false)
            }
        }
    }

    // ================= PERIODE (Date Range Picker) =================
    private fun bukaKalender() {
        val picker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText("Periode Berlaku")
            .setSelection(Pair(keMillis(periodeMulai), keMillis(periodeSelesai)))
            .build()
        picker.addOnPositiveButtonClickListener { pilihan ->
            periodeMulai = keTanggal(pilihan.first)
            periodeSelesai = keTanggal(pilihan.second)
            tampilkanPeriode()
        }
        picker.show(supportFragmentManager, "PERIODE_HARGA")
    }

    private fun tampilkanPeriode() {
        binding.inputPeriode.setText(Format.periode(periodeMulai.toString(), periodeSelesai.toString()))
        binding.layoutPeriode.error = null
    }

    private fun keMillis(tanggal: LocalDate): Long = tanggal.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    private fun keTanggal(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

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
