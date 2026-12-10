package com.example.anh_chocolatos.anggota.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.anh_chocolatos.R
import com.example.anh_chocolatos.data.Format
import com.example.anh_chocolatos.data.api.ApiClient
import com.example.anh_chocolatos.data.model.TransaksiModel
import com.example.anh_chocolatos.databinding.FragmentTabPembelianBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// Tab Pembelian: GET /transaksi?anggota_id=eq.x&jenis=eq.Pembelian&order=tanggal.desc
class TabPembelianFragment : Fragment() {

    private var _binding: FragmentTabPembelianBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabPembelianBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvRiwayat.layoutManager = LinearLayoutManager(requireContext())
        muatRiwayat()
    }

    private fun muatRiwayat() {
        val anggotaId = DetailAnggotaActivity.anggotaIdDari(requireActivity()) ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            try {
                val data = ApiClient.transaksiService.getByAnggota("eq.$anggotaId", "eq.Pembelian")

                // Ringkasan: total belanja & jumlah transaksi pada tahun pembelian terakhir
                val tahun = data.firstOrNull()?.tanggal?.take(4)
                val tahunIni = data.filter { it.tanggal.startsWith(tahun ?: "-") }
                binding.textTotalBelanja.text = Format.rupiah(tahunIni.sumOf { it.nominal })
                binding.textJumlahTransaksi.text = "${tahunIni.size} kali"

                binding.rvRiwayat.adapter = RiwayatAdapter(data.map { keRiwayat(it) }) { item ->
                    Toast.makeText(requireContext(), "${item.judul} · ${item.keterangan} (${item.nominal})", Toast.LENGTH_SHORT).show()
                }
                binding.textKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                binding.textKosong.text = "Gagal memuat riwayat"
                binding.textKosong.visibility = View.VISIBLE
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    // "Pupuk NPK 50 kg" · "2 sak · 18 Sep 2026" · "Rp1.450.000" (Figma 36)
    private fun keRiwayat(t: TransaksiModel): RiwayatModel {
        val keterangan = listOfNotNull(t.keterangan?.takeIf { it.isNotBlank() }, Format.tanggal(t.tanggal)).joinToString(" · ")
        return RiwayatModel(
            judul = t.judul,
            keterangan = keterangan,
            nominal = Format.rupiah(t.nominal),
            ikon = R.drawable.ic_keranjang,
            warnaLatar = R.color.sikuda_tint_oranye,
            warnaIkon = R.color.sikuda_accent,
            warnaNominal = R.color.sikuda_teks
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
