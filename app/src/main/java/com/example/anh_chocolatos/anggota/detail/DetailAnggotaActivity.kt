package com.example.anh_chocolatos.anggota.detail

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.anh_chocolatos.R
import com.example.anh_chocolatos.databinding.ActivityDetailAnggotaBinding
import com.google.android.material.tabs.TabLayoutMediator
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.example.anh_chocolatos.anggota.qr.QrUtil
import com.example.anh_chocolatos.data.model.AnggotaModel
import com.example.anh_chocolatos.databinding.BottomSheetQrAnggotaBinding
import androidx.lifecycle.lifecycleScope
import com.example.anh_chocolatos.data.Format
import com.example.anh_chocolatos.data.api.ApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class DetailAnggotaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailAnggotaBinding

    companion object {
        // Kunci data yang dikirim dari Data Anggota lewat Intent
        const val EXTRA_NAMA = "extra_nama"
        const val EXTRA_NIK = "extra_nik"
        const val EXTRA_STATUS = "extra_status"
        const val EXTRA_ID = "extra_id"
        const val EXTRA_NO_ANGGOTA = "extra_no_anggota"
        const val EXTRA_TELEPON = "extra_telepon"
        const val EXTRA_ALAMAT = "extra_alamat"

        // Dipakai oleh fragment tab untuk mengambil id anggota yang sedang dibuka
        fun anggotaIdDari(activity: Activity): Long? =
            activity.intent.getLongExtra(EXTRA_ID, -1L).takeIf { it > 0 }

        // Intent ke Detail Anggota dari satu data anggota (dipakai Data Anggota & Scan QR)
        fun buatIntent(context: Context, anggota: AnggotaModel): Intent =
            Intent(context, DetailAnggotaActivity::class.java).apply {
                putExtra(EXTRA_ID, anggota.id)
                putExtra(EXTRA_NAMA, anggota.nama)
                putExtra(EXTRA_NIK, anggota.nik)
                putExtra(EXTRA_STATUS, anggota.status)
                putExtra(EXTRA_NO_ANGGOTA, anggota.noAnggota)
                putExtra(EXTRA_TELEPON, anggota.telepon)
                putExtra(EXTRA_ALAMAT, anggota.alamat)
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityDetailAnggotaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Toolbar + tombol back
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.btnKembali.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.btnQr.setOnClickListener { tampilkanQrAnggota() }

        // Data anggota yang diklik di Data Anggota
        val nama = intent.getStringExtra(EXTRA_NAMA) ?: "Budi Santoso"
        val nik = intent.getStringExtra(EXTRA_NIK) ?: "1406 0318 7905 0457"
        val status = intent.getStringExtra(EXTRA_STATUS) ?: "Aktif"
        tampilkanProfil(nama, nik, status)
        muatStatistik()

        // 1. Inisialisasi Adapter
        val tabsAdapter = DetailAnggotaTabsAdapter(this)

        // 2. Set adapter ke ViewPager2
        binding.viewPager.adapter = tabsAdapter

        // 3. Hubungkan TabLayout & ViewPager2 menggunakan Adapter
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            // Atur judul untuk setiap tab
            when (position) {
                0 -> tab.text = "Simpanan"
                1 -> tab.text = "Penjualan TBS"
                2 -> tab.text = "Pembelian"
            }
        }.attach()
    }

    // Isi kartu profil sesuai anggota yang dipilih
    private fun tampilkanProfil(nama: String, nik: String, status: String) {
        val nikAngka = nik.replace(" ", "")
        val empatAkhir = nikAngka.takeLast(4)

        binding.textNama.text = nama
        binding.textAvatar.text = nama.split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
        binding.textNoAnggota.text = intent.getStringExtra(EXTRA_NO_ANGGOTA) ?: "KUD-$empatAkhir"
        binding.textNik.text = "NIK ${nikAngka.take(4)} •••• •••• $empatAkhir"
        binding.textTelepon.text = intent.getStringExtra(EXTRA_TELEPON) ?: "-"
        binding.textAlamat.text = intent.getStringExtra(EXTRA_ALAMAT) ?: "-"

        // Warna badge status sama seperti di Data Anggota
        binding.textStatus.text = status
        when (status) {
            "Aktif" -> {
                binding.textStatus.setBackgroundResource(R.drawable.bg_chip_hijau)
                binding.textStatus.setTextColor(ContextCompat.getColor(this, R.color.sikuda_kas_masuk))
            }
            "Pasif" -> {
                binding.textStatus.setBackgroundResource(R.drawable.bg_ikon_oranye)
                binding.textStatus.setTextColor(ContextCompat.getColor(this, R.color.sikuda_accent))
            }
            else -> {
                binding.textStatus.setBackgroundResource(R.drawable.bg_badge_keluar)
                binding.textStatus.setTextColor(ContextCompat.getColor(this, R.color.sikuda_abu))
            }
        }
    }

    // Statistik kartu profil dari semua transaksi anggota -> GET /transaksi?anggota_id=eq.x
    private fun muatStatistik() {
        val anggotaId = anggotaIdDari(this) ?: return
        lifecycleScope.launch {
            try {
                val semua = ApiClient.transaksiService.getSemuaByAnggota("eq.$anggotaId")

                // Saldo simpanan = setoran - pengambilan
                val simpanan = semua.filter { it.jenis == "Simpanan" }
                val saldo = simpanan.filter { it.arah == "masuk" }.sumOf { it.nominal } -
                        simpanan.filter { it.arah == "keluar" }.sumOf { it.nominal }
                binding.textStatSimpanan.text = Format.rupiahSingkat(saldo)

                // TBS & dana diterima pada bulan penjualan terakhir (Figma: "TBS Sep")
                val penjualan = semua.filter { it.jenis == "Penjualan TBS" }
                val bulanTerakhir = penjualan.firstOrNull()?.tanggal?.take(7)   // yyyy-MM
                if (bulanTerakhir == null) {
                    binding.textStatTbs.text = "0 kg"
                    binding.textStatDana.text = "Rp0"
                } else {
                    val bulanIni = penjualan.filter { it.tanggal.startsWith(bulanTerakhir) }
                    binding.labelStatTbs.text = "TBS ${Format.bulanSingkat(bulanIni.first().tanggal)}"
                    binding.textStatTbs.text = "${Format.angka(bulanIni.sumOf { it.beratKg ?: 0.0 })} kg"
                    binding.textStatDana.text = Format.rupiahSingkat(bulanIni.sumOf { it.nominal })
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                binding.textStatSimpanan.text = "-"
                binding.textStatTbs.text = "-"
                binding.textStatDana.text = "-"
            }
        }
    }

    // Pertemuan 14: QR kartu anggota (ZXing) dalam BottomSheetDialog
    private fun tampilkanQrAnggota() {
        val noAnggota = binding.textNoAnggota.text.toString()
        val sheet = BottomSheetDialog(this)
        val sheetBinding = BottomSheetQrAnggotaBinding.inflate(layoutInflater)
        sheetBinding.textNamaQr.text = binding.textNama.text
        sheetBinding.textNoAnggotaQr.text = noAnggota
        sheetBinding.ivQrCode.setImageBitmap(QrUtil.createQR(noAnggota))
        sheetBinding.btnTutupQr.setOnClickListener { sheet.dismiss() }
        sheet.setContentView(sheetBinding.root)
        sheet.window?.findViewById<android.view.View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.setBackgroundResource(android.R.color.transparent)
        sheet.show()
    }
}
