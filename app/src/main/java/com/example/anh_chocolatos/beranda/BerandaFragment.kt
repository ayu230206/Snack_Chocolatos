package com.example.anh_chocolatos.beranda

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.Fragment
import com.example.anh_chocolatos.R
import com.example.anh_chocolatos.databinding.FragmentBerandaBinding
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import android.content.Intent
import com.example.anh_chocolatos.anggota.DataAnggotaActivity
import com.example.anh_chocolatos.data.Format
import com.example.anh_chocolatos.data.api.ApiClient
import com.example.anh_chocolatos.hargatbs.HargaTbsActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.example.anh_chocolatos.data.model.TransaksiModel
import com.google.android.material.snackbar.Snackbar
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class BerandaFragment : Fragment() {

    private var _binding: FragmentBerandaBinding? = null
    private val binding get() = _binding!!

    lateinit var barChart: BarChart
    lateinit var barDataSet1: BarDataSet
    lateinit var barDataSet2: BarDataSet
    // 12 bulan lengkap (Januari - Desember)
    val months = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentBerandaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Toolbar di Fragment memakai (requireActivity() as AppCompatActivity)
        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            setDisplayShowTitleEnabled(false)
        }

        // Ambil nama lengkap akun (hasil login dari tabel users)
        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val nama = sharedPref.getString("nama", null) ?: sharedPref.getString("username", "Pengguna")
        binding.textNama.text = nama
        binding.textInisial.text = nama.orEmpty().split(" ").filter { it.isNotEmpty() }.take(2)
            .joinToString("") { it.first().uppercase() }
        binding.textSapaan.text = when (LocalTime.now().hour) {
            in 4..10 -> "Selamat pagi,"
            in 11..14 -> "Selamat siang,"
            in 15..17 -> "Selamat sore,"
            else -> "Selamat malam,"
        }

        // Tutorial: barChart = findViewById(R.id.idBarChart)
        barChart = binding.chartArusKas
        setupBarChart()
        binding.cardAnggotaAktif.setOnClickListener {
            startActivity(Intent(requireContext(), DataAnggotaActivity::class.java))
        }

        // Kartu Harga TBS -> Riwayat Harga TBS (CRUD harga_tbs)
        binding.cardHargaTbs.setOnClickListener {
            startActivity(Intent(requireContext(), HargaTbsActivity::class.java))
        }
    }

    // Dipanggil setiap Beranda tampil lagi (mis. setelah mengubah harga TBS)
    override fun onResume() {
        super.onResume()
        muatRingkasan()
        muatHargaTbs()
    }

    // ================= RINGKASAN KOPERASI DARI SUPABASE =================
    // Transaksi -> GET /transaksi?select=arah,nominal,tanggal,jenis,berat_kg
    // Anggota   -> GET /anggota
    private fun muatRingkasan() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val transaksi = ApiClient.transaksiService.getSemua(select = "arah,nominal,tanggal,jenis,berat_kg")
                val anggota = ApiClient.anggotaService.getAnggota()

                // Periode aktif = bulan transaksi terakhir (contoh data: September 2026)
                val bulanAktif = transaksi.maxOfOrNull { it.tanggal }?.take(7) ?: return@launch   // yyyy-MM
                val tanggalAktif = LocalDate.parse("$bulanAktif-01")
                val bulanIni = transaksi.filter { it.tanggal.startsWith(bulanAktif) }
                val namaBulan = tanggalAktif.format(DateTimeFormatter.ofPattern("MMM", Locale.forLanguageTag("id-ID")))

                fun total(list: List<TransaksiModel>, arah: String) = list.filter { it.arah == arah }.sumOf { it.nominal }

                // Kartu Saldo Kas Pusat
                binding.chipPeriode.text = tanggalAktif.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.forLanguageTag("id-ID")))
                binding.textSaldoKas.text = Format.rupiah(total(transaksi, "masuk") - total(transaksi, "keluar"))
                binding.textKasMasuk.text = Format.rupiahSingkat(total(bulanIni, "masuk"))
                binding.textKasKeluar.text = Format.rupiahSingkat(total(bulanIni, "keluar"))

                // Total Simpanan = setoran - pengambilan (semua anggota)
                val simpanan = transaksi.filter { it.jenis == "Simpanan" }
                binding.textTotalSimpanan.text = Format.rupiahSingkat(total(simpanan, "masuk") - total(simpanan, "keluar"))
                binding.textKetSimpanan.text = "+${Format.rupiahSingkat(total(simpanan.filter { it.tanggal.startsWith(bulanAktif) }, "masuk"))} bulan ini"

                // Penjualan TBS bulan aktif
                val penjualan = bulanIni.filter { it.jenis == "Penjualan TBS" }
                val beratKg = penjualan.sumOf { it.beratKg ?: 0.0 }
                binding.textPenjualanTbs.text = if (beratKg >= 1000) "${Format.angka(beratKg / 1000)} ton" else "${Format.angka(beratKg)} kg"
                binding.textKetPenjualan.text = "${Format.rupiahSingkat(penjualan.sumOf { it.nominal })} · $namaBulan"

                // Anggota Aktif
                binding.textAnggotaAktif.text = Format.angka(anggota.count { it.status == "Aktif" }.toDouble())
                binding.textKetAnggota.text = "dari ${Format.angka(anggota.size.toDouble())} anggota"

                // Grafik arus kas Jan–Des pada tahun periode aktif (dalam juta rupiah)
                val tahun = bulanAktif.take(4)
                val masuk = FloatArray(12)
                val keluar = FloatArray(12)
                transaksi.filter { it.tanggal.startsWith(tahun) }.forEach {
                    val indeksBulan = it.tanggal.substring(5, 7).toInt() - 1
                    val juta = (it.nominal / 1_000_000).toFloat()
                    if (it.arah == "masuk") masuk[indeksBulan] += juta else keluar[indeksBulan] += juta
                }
                tampilkanGrafik(masuk, keluar)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Snackbar.make(binding.root, "Gagal memuat ringkasan koperasi", Snackbar.LENGTH_LONG)
                    .setAction("Coba lagi") { muatRingkasan() }
                    .show()
            }
        }
    }

    // Harga TBS terbaru dari Supabase -> GET /harga_tbs?jenis=eq.Plasma&order=periode_mulai.desc&limit=2
    private fun muatHargaTbs() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val data = ApiClient.hargaTbsService.getHargaTbs(jenis = "eq.Plasma", limit = 2)
                val terbaru = data.getOrNull(0) ?: return@launch
                binding.textHargaTbs.text = "${Format.rupiah(terbaru.hargaPerKg)}/kg"

                val sebelumnya = data.getOrNull(1)
                val selisih = if (sebelumnya != null) terbaru.hargaPerKg - sebelumnya.hargaPerKg else null
                val warna = when {
                    selisih == null || selisih == 0.0 -> R.color.sikuda_abu
                    selisih > 0 -> R.color.sikuda_kas_masuk
                    else -> R.color.sikuda_kas_keluar
                }
                binding.textKetHarga.text = when {
                    selisih == null -> "Periode ${Format.periode(terbaru.periodeMulai, terbaru.periodeSelesai)}"
                    selisih > 0 -> "▲ ${Format.rupiah(selisih)} dari minggu lalu"
                    selisih < 0 -> "▼ ${Format.rupiah(-selisih)} dari minggu lalu"
                    else -> "Sama dengan minggu lalu"
                }
                binding.textKetHarga.setTextColor(ContextCompat.getColor(requireContext(), warna))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // gagal memuat: kartu tetap menampilkan nilai terakhir
            }
        }
    }

    private fun setupBarChart() {
        with(barChart) {
            description.isEnabled = false
            setDragEnabled(true)

            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(months)
                // setCenterAxisLabels(true) dihapus: membuat label kosong
                // bila dipakai bersama IndexAxisValueFormatter
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                isGranularityEnabled = true
                axisMinimum = -0.5f                   // tutorial: 0f
                axisMaximum = months.size - 0.5f      // tengah kelompok di 0, 1, 2, ...
                setLabelCount(months.size, false)     // tampilkan semua 12 bulan

                // TAMBAHAN (tampilan Figma)
                setDrawGridLines(false)
                setDrawAxisLine(false)
                textColor = ContextCompat.getColor(requireContext(), R.color.sikuda_abu)
                typeface = ResourcesCompat.getFont(requireContext(), R.font.poppins_regular)
            }

            // TAMBAHAN (tampilan Figma)
            legend.isEnabled = false                 // legenda sudah ada di header kartu
            axisRight.isEnabled = false
            axisLeft.axisMinimum = 0f
            axisLeft.setDrawLabels(false)
            axisLeft.setDrawAxisLine(false)
            axisLeft.gridColor = ContextCompat.getColor(requireContext(), R.color.sikuda_garis)

            setNoDataText("Belum ada data arus kas")
        }
    }

    // Data grafik dari Supabase (juta rupiah per bulan), indeks 0 = Januari.
    // Bulan tanpa transaksi tidak ditampilkan (batang & label bulannya dilewati).
    private fun tampilkanGrafik(masuk: FloatArray, keluar: FloatArray) {
        val bulanAdaData = (0 until 12).filter { masuk[it] > 0f || keluar[it] > 0f }
        if (bulanAdaData.isEmpty()) {
            barChart.clear()   // tampilkan teks "no data"
            return
        }
        val labelBulan = bulanAdaData.map { months[it] }

        // Tutorial: "C++" → "Masuk", warna purple_200 → sikuda_kas_masuk
        barDataSet1 = BarDataSet(bulanAdaData.mapIndexed { i, b -> BarEntry(i.toFloat(), masuk[b]) }, "Masuk").apply {
            color = ContextCompat.getColor(requireContext(), R.color.sikuda_kas_masuk)
            setDrawValues(false)
        }
        // Tutorial: "Java" → "Keluar", warna teal_200 → sikuda_kas_keluar
        barDataSet2 = BarDataSet(bulanAdaData.mapIndexed { i, b -> BarEntry(i.toFloat(), keluar[b]) }, "Keluar").apply {
            color = ContextCompat.getColor(requireContext(), R.color.sikuda_kas_keluar)
            setDrawValues(false)
        }

        val data = BarData(barDataSet1, barDataSet2).apply {
            barWidth = 0.15f
        }

        barChart.apply {
            // Sumbu X hanya sepanjang bulan yang ada datanya
            xAxis.valueFormatter = IndexAxisValueFormatter(labelBulan)
            xAxis.axisMinimum = -0.5f
            xAxis.axisMaximum = labelBulan.size - 0.5f
            xAxis.setLabelCount(labelBulan.size, false)

            this.data = data
            groupBars(-0.5f, 0.5f, 0.1f)   // tutorial: groupBars(0f, 0.5f, 0.1f)
            setVisibleXRangeMaximum(6f)    // maksimal 6 bulan terlihat, sisanya digeser
            moveViewToX(labelBulan.size.toFloat())   // mulai dari bulan-bulan terakhir
            animateY(800)
            invalidate()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}