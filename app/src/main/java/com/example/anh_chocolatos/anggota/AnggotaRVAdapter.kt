package com.example.anh_chocolatos.anggota

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.anh_chocolatos.R
import com.example.anh_chocolatos.data.model.AnggotaModel

// Pertemuan 12–13: data anggota dari Supabase (AnggotaModel) + aksi Ubah / Hapus
class AnggotaRVAdapter(
    private val onItemClick: (AnggotaModel) -> Unit,
    private val onUbah: (AnggotaModel) -> Unit,
    private val onHapus: (AnggotaModel) -> Unit
) : RecyclerView.Adapter<AnggotaRVAdapter.AnggotaViewHolder>() {

    private val anggotaList = ArrayList<AnggotaModel>()

    // Ganti isi daftar dengan data terbaru dari API
    fun setData(data: List<AnggotaModel>) {
        anggotaList.clear()
        anggotaList.addAll(data)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AnggotaViewHolder {
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.anggota_rv_item, parent, false)
        return AnggotaViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: AnggotaViewHolder, position: Int) {
        val anggota = anggotaList[position]
        val context = holder.itemView.context

        holder.namaTV.text = anggota.nama
        holder.nikTV.text = samarkanNik(anggota.nik)
        holder.inisialTV.text = inisial(anggota.nama)

        // Badge status sesuai Style Guide Figma
        holder.statusTV.text = anggota.status
        when (anggota.status) {
            "Aktif" -> {
                holder.statusTV.setBackgroundResource(R.drawable.bg_chip_hijau)
                holder.statusTV.setTextColor(ContextCompat.getColor(context, R.color.sikuda_kas_masuk))
            }
            "Pasif" -> {
                holder.statusTV.setBackgroundResource(R.drawable.bg_ikon_oranye)
                holder.statusTV.setTextColor(ContextCompat.getColor(context, R.color.sikuda_accent))
            }
            else -> {
                holder.statusTV.setBackgroundResource(R.drawable.bg_badge_keluar)
                holder.statusTV.setTextColor(ContextCompat.getColor(context, R.color.sikuda_abu))
            }
        }

        // Klik item -> Detail Anggota
        holder.itemView.setOnClickListener { onItemClick(anggota) }

        // Titik tiga -> PopupMenu Ubah / Hapus
        holder.menuBtn.setOnClickListener { view ->
            PopupMenu(context, view).apply {
                menu.add(0, MENU_UBAH, 0, "Ubah")
                menu.add(0, MENU_HAPUS, 1, "Hapus")
                setOnMenuItemClickListener { item ->
                    when (item.itemId) {
                        MENU_UBAH -> onUbah(anggota)
                        MENU_HAPUS -> onHapus(anggota)
                    }
                    true
                }
            }.show()
        }
    }

    override fun getItemCount(): Int = anggotaList.size

    class AnggotaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val inisialTV: TextView = itemView.findViewById(R.id.idTVInisial)
        val namaTV: TextView = itemView.findViewById(R.id.idTVNama)
        val nikTV: TextView = itemView.findViewById(R.id.idTVNik)
        val statusTV: TextView = itemView.findViewById(R.id.idTVStatus)
        val menuBtn: ImageView = itemView.findViewById(R.id.idBtnMenu)
    }

    companion object {
        private const val MENU_UBAH = 1
        private const val MENU_HAPUS = 2

        // "Budi Santoso" -> "BS"
        fun inisial(nama: String): String =
            nama.split(" ").filter { it.isNotEmpty() }.take(2).joinToString("") { it.first().uppercase() }

        // "1406031879050457" -> "NIK 1406 •••• •••• 0457" (Caption di Style Guide)
        fun samarkanNik(nik: String): String =
            if (nik.length >= 8) "NIK ${nik.take(4)} •••• •••• ${nik.takeLast(4)}" else "NIK $nik"
    }
}
