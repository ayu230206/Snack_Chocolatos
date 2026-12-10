package com.example.anh_chocolatos.notifikasi

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.anh_chocolatos.R
import com.example.anh_chocolatos.data.api.ApiClient
import com.example.anh_chocolatos.data.model.NotifikasiModel
import com.example.anh_chocolatos.databinding.FragmentNotifikasiBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class NotifikasiFragment : Fragment() {

    // Binding untuk mengakses komponen di fragment_notifikasi.xml
    private var _binding: FragmentNotifikasiBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: NotifikasiAdapter

    // Kategori Chip yang dipilih: null = Semua, atau "Transaksi" / "Harga TBS" / "Anggota"
    private var kategoriAktif: String? = null
    private var muatJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotifikasiBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Inisialisasi Toolbar
        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            setDisplayShowTitleEnabled(false)
        }

        // RecyclerView + Adapter
        adapter = NotifikasiAdapter { notif -> bukaNotifikasi(notif) }
        binding.rvNotifikasi.adapter = adapter

        // ChipGroup filter -> GET /notifikasi?kategori=eq.<kategori>
        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            kategoriAktif = when (checkedIds.firstOrNull()) {
                R.id.chipTransaksi -> "Transaksi"
                R.id.chipHargaTbs -> "Harga TBS"
                R.id.chipAnggota -> "Anggota"
                else -> null
            }
            muatNotifikasi()
        }

        // "Tandai dibaca" -> PATCH /notifikasi?sudah_dibaca=eq.false
        binding.textTandaiDibaca.setOnClickListener { tandaiSemuaDibaca() }

        muatNotifikasi()
    }

    // ================= READ =================
    private fun muatNotifikasi() {
        muatJob?.cancel()
        muatJob = viewLifecycleOwner.lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            binding.textKosong.visibility = View.GONE
            try {
                val data = ApiClient.notifikasiService.getNotifikasi(kategori = kategoriAktif?.let { "eq.$it" })
                adapter.setData(data)
                binding.textKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Snackbar.make(binding.root, "Gagal memuat notifikasi", Snackbar.LENGTH_LONG)
                    .setAction("Coba lagi") { muatNotifikasi() }
                    .show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    // ================= UPDATE (PATCH) =================
    // Klik satu notifikasi -> tampilkan isinya, lalu tandai dibaca jika belum
    private fun bukaNotifikasi(notif: NotifikasiModel) {
        Snackbar.make(binding.root, "${notif.judul}: ${notif.pesan}", Snackbar.LENGTH_LONG).show()
        if (notif.sudahDibaca) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = ApiClient.notifikasiService.tandaiDibaca("eq.${notif.id}")
                if (response.isSuccessful) adapter.tandaiDibaca(notif.id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Toast.makeText(requireContext(), "Gagal menandai dibaca", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun tandaiSemuaDibaca() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = ApiClient.notifikasiService.tandaiSemuaDibaca()
                if (response.isSuccessful) {
                    Toast.makeText(requireContext(), "Semua notifikasi ditandai dibaca", Toast.LENGTH_SHORT).show()
                    muatNotifikasi()
                } else {
                    Toast.makeText(requireContext(), "Gagal (kode ${response.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Toast.makeText(requireContext(), "Gagal, periksa koneksi internet", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
