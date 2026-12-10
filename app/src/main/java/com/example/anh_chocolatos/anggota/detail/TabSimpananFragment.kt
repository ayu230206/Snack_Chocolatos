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
import com.example.anh_chocolatos.databinding.FragmentTabSimpananBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// Tab Simpanan: GET /transaksi?anggota_id=eq.x&jenis=eq.Simpanan&order=tanggal.desc
class TabSimpananFragment : Fragment() {

    private var _binding: FragmentTabSimpananBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabSimpananBinding.inflate(inflater, container, false)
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
                val data = ApiClient.transaksiService.getByAnggota("eq.$anggotaId", "eq.Simpanan")

                // Ringkasan: Pokok / Wajib / Diambil
                binding.textPokok.text = Format.rupiah(data.filter { it.judul == "Simpanan Pokok" }.sumOf { it.nominal })
                binding.textWajib.text = Format.rupiah(data.filter { it.judul == "Simpanan Wajib" }.sumOf { it.nominal })
                binding.textDiambil.text = Format.rupiah(data.filter { it.arah == "keluar" }.sumOf { it.nominal })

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

    // Transaksi -> tampilan baris (ikon & warna sesuai Figma 35)
    private fun keRiwayat(t: TransaksiModel): RiwayatModel {
        val keluar = t.arah == "keluar"
        val pokok = t.judul == "Simpanan Pokok"
        return RiwayatModel(
            judul = t.judul,
            keterangan = Format.tanggal(t.tanggal),
            nominal = (if (keluar) "−" else "+") + Format.rupiah(t.nominal),
            ikon = if (keluar) R.drawable.ic_panah_keluar else R.drawable.ic_koin,
            warnaLatar = when { keluar -> R.color.sikuda_tint_merah; pokok -> R.color.sikuda_tint_biru; else -> R.color.sikuda_hijau_soft },
            warnaIkon = when { keluar -> R.color.sikuda_kas_keluar; pokok -> R.color.sikuda_info; else -> R.color.sikuda_primary },
            warnaNominal = when { keluar -> R.color.sikuda_kas_keluar; pokok -> R.color.sikuda_info; else -> R.color.sikuda_kas_masuk }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
