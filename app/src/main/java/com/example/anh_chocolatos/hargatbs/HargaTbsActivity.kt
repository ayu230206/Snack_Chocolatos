package com.example.anh_chocolatos.hargatbs

import android.content.Intent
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
import com.example.anh_chocolatos.data.Format
import com.example.anh_chocolatos.data.api.ApiClient
import com.example.anh_chocolatos.data.model.HargaTbsModel
import com.example.anh_chocolatos.databinding.ActivityHargaTbsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

// Riwayat Harga TBS (Figma 10) — READ, CREATE (FAB), UPDATE & DELETE (menu item)
class HargaTbsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHargaTbsBinding
    private lateinit var adapter: HargaTbsAdapter

    private var jenisDipilih: String? = null   // null = Semua
    private var muatJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityHargaTbsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Riwayat Harga TBS"
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back_dark)
        }

        adapter = HargaTbsAdapter(
            onUbah = { bukaForm(it) },
            onHapus = { konfirmasiHapus(it) }
        )
        binding.rvHargaTbs.adapter = adapter

        // Chip jenis -> GET /harga_tbs?jenis=eq.Plasma
        binding.chipGroupJenis.setOnCheckedStateChangeListener { _, checkedIds ->
            jenisDipilih = when (checkedIds.firstOrNull()) {
                R.id.chipPlasma -> "Plasma"
                R.id.chipSwadaya -> "Swadaya"
                else -> null
            }
            muatHarga()
        }

        // FAB -> form tambah harga (CREATE)
        binding.fabTambahHarga.setOnClickListener { bukaForm(null) }
    }

    override fun onResume() {
        super.onResume()
        muatHarga()
    }

    // ================= READ =================
    private fun muatHarga() {
        muatJob?.cancel()
        muatJob = lifecycleScope.launch {
            setLoading(true)
            try {
                val data = ApiClient.hargaTbsService.getHargaTbs(jenis = jenisDipilih?.let { "eq.$it" })
                adapter.setData(data)
                binding.textJumlah.text = "${data.size} periode"
                binding.textKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
                tampilkanHargaBerlaku(data)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Snackbar.make(binding.root, "Gagal memuat harga TBS", Snackbar.LENGTH_LONG)
                    .setAction("Coba lagi") { muatHarga() }
                    .show()
            } finally {
                setLoading(false)
            }
        }
    }

    // Kartu oranye: data paling atas = periode terbaru
    private fun tampilkanHargaBerlaku(data: List<HargaTbsModel>) {
        val terbaru = data.firstOrNull()
        if (terbaru == null) {
            binding.textHargaBerlaku.text = "Rp0/kg"
            binding.textPerubahanBerlaku.text = "–"
            binding.textPeriodeBerlaku.text = "Belum ada penetapan harga"
            return
        }
        binding.textHargaBerlaku.text = "${Format.rupiah(terbaru.hargaPerKg)}/kg"
        binding.textPeriodeBerlaku.text = "Disbun Riau · ${terbaru.jenis} · ${Format.periode(terbaru.periodeMulai, terbaru.periodeSelesai)}"
        val selisih = adapter.selisihDenganSebelumnya(0)
        binding.textPerubahanBerlaku.text = when {
            selisih == null -> "Baru"
            selisih > 0 -> "▲ ${Format.rupiah(selisih)}"
            selisih < 0 -> "▼ ${Format.rupiah(abs(selisih))}"
            else -> "Tetap"
        }
    }

    // ================= DELETE =================
    private fun konfirmasiHapus(harga: HargaTbsModel) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus Harga TBS")
            .setMessage("Hapus harga ${Format.rupiah(harga.hargaPerKg)}/kg periode ${Format.periode(harga.periodeMulai, harga.periodeSelesai)}?")
            .setPositiveButton("Hapus") { dialog, _ ->
                hapusHarga(harga)
                dialog.dismiss()
            }
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun hapusHarga(harga: HargaTbsModel) {
        lifecycleScope.launch {
            try {
                val response = ApiClient.hargaTbsService.hapusHarga("eq.${harga.id}")
                if (response.isSuccessful) {
                    Snackbar.make(binding.root, "Harga TBS berhasil dihapus", Snackbar.LENGTH_SHORT).show()
                    muatHarga()
                } else {
                    Toast.makeText(this@HargaTbsActivity, "Gagal menghapus (kode ${response.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(this@HargaTbsActivity, "Gagal menghapus, periksa koneksi internet", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun bukaForm(harga: HargaTbsModel?) {
        val intent = Intent(this, FormHargaTbsActivity::class.java)
        if (harga != null) intent.putExtra(FormHargaTbsActivity.EXTRA_ID, harga.id)
        startActivity(intent)
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        if (loading) binding.textKosong.visibility = View.GONE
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
