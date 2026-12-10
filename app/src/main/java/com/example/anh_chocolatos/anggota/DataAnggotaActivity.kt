package com.example.anh_chocolatos.anggota

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.anh_chocolatos.R
import com.example.anh_chocolatos.anggota.detail.DetailAnggotaActivity
import com.example.anh_chocolatos.data.api.ApiClient
import com.example.anh_chocolatos.data.model.AnggotaModel
import com.example.anh_chocolatos.databinding.ActivityDataAnggotaBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class DataAnggotaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDataAnggotaBinding
    private lateinit var anggotaRVAdapter: AnggotaRVAdapter

    private var statusDipilih: String? = null   // null = Semua
    private var kataCari: String = ""
    private var muatJob: Job? = null
    private var cariJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityDataAnggotaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Toolbar + tombol back (materi P5)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Data Anggota"
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back_dark)
        }

        // RecyclerView + Adapter
        anggotaRVAdapter = AnggotaRVAdapter(
            onItemClick = { bukaDetail(it) },
            onUbah = { bukaForm(it) },
            onHapus = { konfirmasiHapus(it) }
        )
        binding.idRVAnggota.adapter = anggotaRVAdapter

        // Chip filter status -> GET /anggota?status=eq.<status>
        binding.chipGroupStatus.setOnCheckedStateChangeListener { _, checkedIds ->
            statusDipilih = when (checkedIds.firstOrNull()) {
                R.id.chipAktif -> "Aktif"
                R.id.chipPasif -> "Pasif"
                R.id.chipKeluar -> "Keluar"
                else -> null
            }
            muatAnggota()
        }

        // FAB -> form tambah anggota (CREATE)
        binding.fabTambahAnggota.setOnClickListener { bukaForm(null) }
    }

    // Dipanggil lagi setiap kembali dari Form (materi P13: fetch ulang di onResume)
    override fun onResume() {
        super.onResume()
        muatJumlahPerStatus()
        muatAnggota()
    }

    // ================= READ =================
    private fun muatAnggota() {
        muatJob?.cancel()
        muatJob = lifecycleScope.launch {
            setLoading(true)
            try {
                val cari = kataCari.filter { it.isLetterOrDigit() || it == ' ' || it == '-' }.trim()
                val data = ApiClient.anggotaService.getAnggota(
                    status = statusDipilih?.let { "eq.$it" },
                    cari = if (cari.isEmpty()) null else "(nama.ilike.*$cari*,nik.ilike.*$cari*,no_anggota.ilike.*$cari*)"
                )
                anggotaRVAdapter.setData(data)
                binding.textJumlah.text = "${data.size} anggota"
                binding.textJudulDaftar.text = if (statusDipilih == null) "Daftar Anggota" else "Daftar Anggota $statusDipilih"
                binding.textKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Snackbar.make(binding.root, "Gagal memuat data anggota", Snackbar.LENGTH_LONG)
                    .setAction("Coba lagi") { muatAnggota() }
                    .show()
            } finally {
                setLoading(false)
            }
        }
    }

    // Jumlah anggota per status untuk label Chip (Figma: "Aktif 1.084")
    private fun muatJumlahPerStatus() {
        lifecycleScope.launch {
            try {
                val semua = ApiClient.anggotaService.getAnggota()
                binding.chipSemua.text = "Semua ${semua.size}"
                binding.chipAktif.text = "Aktif ${semua.count { it.status == "Aktif" }}"
                binding.chipPasif.text = "Pasif ${semua.count { it.status == "Pasif" }}"
                binding.chipKeluar.text = "Keluar ${semua.count { it.status == "Keluar" }}"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // label chip tetap tanpa angka
            }
        }
    }

    // ================= DELETE =================
    private fun konfirmasiHapus(anggota: AnggotaModel) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus Anggota")
            .setMessage("Hapus ${anggota.nama} (${anggota.noAnggota}) dari data anggota?")
            .setPositiveButton("Hapus") { dialog, _ ->
                hapusAnggota(anggota)
                dialog.dismiss()
            }
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun hapusAnggota(anggota: AnggotaModel) {
        lifecycleScope.launch {
            try {
                val response = ApiClient.anggotaService.hapusAnggota("eq.${anggota.id}")
                if (response.isSuccessful) {
                    Snackbar.make(binding.root, "${anggota.nama} berhasil dihapus", Snackbar.LENGTH_SHORT).show()
                    muatJumlahPerStatus()
                    muatAnggota()
                } else {
                    Toast.makeText(this@DataAnggotaActivity, "Gagal menghapus (kode ${response.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(this@DataAnggotaActivity, "Gagal menghapus, periksa koneksi internet", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ================= NAVIGASI =================
    private fun bukaForm(anggota: AnggotaModel?) {
        val intent = Intent(this, FormAnggotaActivity::class.java)
        if (anggota != null) intent.putExtra(FormAnggotaActivity.EXTRA_ID, anggota.id)
        startActivity(intent)
    }

    private fun bukaDetail(anggota: AnggotaModel) {
        val intent = Intent(this, DetailAnggotaActivity::class.java)
        intent.putExtra(DetailAnggotaActivity.EXTRA_ID, anggota.id)
        intent.putExtra(DetailAnggotaActivity.EXTRA_NAMA, anggota.nama)
        intent.putExtra(DetailAnggotaActivity.EXTRA_NIK, anggota.nik)
        intent.putExtra(DetailAnggotaActivity.EXTRA_STATUS, anggota.status)
        intent.putExtra(DetailAnggotaActivity.EXTRA_NO_ANGGOTA, anggota.noAnggota)
        intent.putExtra(DetailAnggotaActivity.EXTRA_TELEPON, anggota.telepon)
        intent.putExtra(DetailAnggotaActivity.EXTRA_ALAMAT, anggota.alamat)
        startActivity(intent)
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        if (loading) binding.textKosong.visibility = View.GONE
    }

    // ================= SEARCH (Toolbar) =================
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.search_menu, menu)
        val searchView = menu.findItem(R.id.actionSearch).actionView as SearchView
        searchView.queryHint = "Cari nama, NIK, atau no. anggota"
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false

            override fun onQueryTextChange(msg: String): Boolean {
                // Tunggu 400 ms setelah berhenti mengetik, baru panggil API
                cariJob?.cancel()
                cariJob = lifecycleScope.launch {
                    delay(400)
                    kataCari = msg
                    muatAnggota()
                }
                return false
            }
        })
        return true
    }

    // Tombol back di Toolbar (materi P5)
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
