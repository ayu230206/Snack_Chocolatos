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
import com.example.anh_chocolatos.databinding.FragmentTabPenjualanBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// Tab Penjualan TBS: GET /transaksi?anggota_id=eq.x&jenis=eq.Penjualan TBS&order=tanggal.desc
class TabPenjualanFragment : Fragment() {

    private var _binding: FragmentTabPenjualanBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabPenjualanBinding.inflate(inflater, container, false)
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
                val data = ApiClient.transaksiService.getByAnggota("eq.$anggotaId", "eq.Penjualan TBS")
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

    // "30 Sep 2026" · "1.500 kg × Rp3.912" · "Rp5.868.435" (Figma 12)
    private fun keRiwayat(t: TransaksiModel): RiwayatModel {
        val berat = t.beratKg
        val harga = t.hargaPerKg
        val keterangan = if (berat != null && harga != null) "${Format.angka(berat)} kg × ${Format.rupiah(harga)}" else t.keterangan.orEmpty()
        return RiwayatModel(
            judul = Format.tanggal(t.tanggal),
            keterangan = keterangan,
            nominal = Format.rupiah(t.nominal),
            ikon = R.drawable.ic_daun,
            warnaLatar = R.color.sikuda_tint_oranye,
            warnaIkon = R.color.sikuda_accent,
            warnaNominal = R.color.sikuda_kas_masuk
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
