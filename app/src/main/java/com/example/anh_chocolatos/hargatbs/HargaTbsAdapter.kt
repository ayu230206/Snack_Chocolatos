package com.example.anh_chocolatos.hargatbs

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.anh_chocolatos.R
import com.example.anh_chocolatos.data.Format
import com.example.anh_chocolatos.data.model.HargaTbsModel
import com.example.anh_chocolatos.databinding.ItemHargaTbsBinding
import kotlin.math.abs

// Adapter RecyclerView riwayat harga TBS + aksi Ubah / Hapus
class HargaTbsAdapter(
    private val onUbah: (HargaTbsModel) -> Unit,
    private val onHapus: (HargaTbsModel) -> Unit
) : RecyclerView.Adapter<HargaTbsAdapter.HargaViewHolder>() {

    private val hargaList = ArrayList<HargaTbsModel>()   // urut dari periode terbaru

    inner class HargaViewHolder(val binding: ItemHargaTbsBinding) : RecyclerView.ViewHolder(binding.root)

    fun setData(data: List<HargaTbsModel>) {
        hargaList.clear()
        hargaList.addAll(data)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HargaViewHolder {
        val binding = ItemHargaTbsBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return HargaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HargaViewHolder, position: Int) {
        val item = hargaList[position]
        val context = holder.itemView.context

        with(holder.binding) {
            tvPeriode.text = Format.periode(item.periodeMulai, item.periodeSelesai)
            tvKeterangan.text = "${item.jenis} · umur ${item.umurTanaman} th"
            tvHarga.text = Format.rupiah(item.hargaPerKg)

            // Selisih dengan periode sebelumnya (jenis yang sama): ▲ naik / ▼ turun
            val selisih = selisihDenganSebelumnya(position)
            when {
                selisih == null -> {
                    tvPerubahan.text = "Data awal"
                    tvPerubahan.setTextColor(ContextCompat.getColor(context, R.color.sikuda_abu))
                }
                selisih > 0 -> {
                    tvPerubahan.text = "▲ ${Format.rupiah(selisih)}"
                    tvPerubahan.setTextColor(ContextCompat.getColor(context, R.color.sikuda_kas_masuk))
                }
                selisih < 0 -> {
                    tvPerubahan.text = "▼ ${Format.rupiah(abs(selisih))}"
                    tvPerubahan.setTextColor(ContextCompat.getColor(context, R.color.sikuda_kas_keluar))
                }
                else -> {
                    tvPerubahan.text = "Tetap"
                    tvPerubahan.setTextColor(ContextCompat.getColor(context, R.color.sikuda_abu))
                }
            }

            root.setOnClickListener { onUbah(item) }
            btnMenu.setOnClickListener { view ->
                PopupMenu(context, view).apply {
                    menu.add(0, 1, 0, "Ubah")
                    menu.add(0, 2, 1, "Hapus")
                    setOnMenuItemClickListener {
                        if (it.itemId == 1) onUbah(item) else onHapus(item)
                        true
                    }
                }.show()
            }
        }
    }

    override fun getItemCount(): Int = hargaList.size

    // Cari periode sebelumnya (posisi di bawahnya) dengan jenis yang sama
    fun selisihDenganSebelumnya(position: Int): Double? {
        val item = hargaList[position]
        val sebelumnya = hargaList.drop(position + 1).firstOrNull { it.jenis == item.jenis } ?: return null
        return item.hargaPerKg - sebelumnya.hargaPerKg
    }
}
