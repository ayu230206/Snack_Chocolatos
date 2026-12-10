package com.example.anh_chocolatos.notifikasi

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.anh_chocolatos.data.model.NotifikasiModel
import com.example.anh_chocolatos.databinding.ItemNotifikasiBinding
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// Pertemuan 12: RecyclerView.Adapter (pengganti ArrayAdapter/ListView)
class NotifikasiAdapter(
    private val onKlik: (NotifikasiModel) -> Unit
) : RecyclerView.Adapter<NotifikasiAdapter.NotifViewHolder>() {

    private val notifikasiList = ArrayList<NotifikasiModel>()

    inner class NotifViewHolder(val binding: ItemNotifikasiBinding) : RecyclerView.ViewHolder(binding.root)

    fun setData(data: List<NotifikasiModel>) {
        notifikasiList.clear()
        notifikasiList.addAll(data)
        notifyDataSetChanged()
    }

    // Ubah status satu item jadi sudah dibaca tanpa memuat ulang semua data
    fun tandaiDibaca(id: Long?) {
        val index = notifikasiList.indexOfFirst { it.id == id }
        if (index >= 0) {
            notifikasiList[index] = notifikasiList[index].copy(sudahDibaca = true)
            notifyItemChanged(index)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotifViewHolder {
        val binding = ItemNotifikasiBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NotifViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotifViewHolder, position: Int) {
        val data = notifikasiList[position]
        val context = holder.itemView.context

        with(holder.binding) {
            // Judul grup hanya di item pertama tiap grup (Hari ini, Kemarin, ...)
            val grup = grupDari(data.createdAt)
            val grupSebelumnya = if (position > 0) grupDari(notifikasiList[position - 1].createdAt) else null
            textGrup.text = grup
            textGrup.visibility = if (grup != grupSebelumnya) View.VISIBLE else View.GONE

            // Ikon (Glide) + warna sesuai kolom "ikon"
            val ikon = NotifikasiIkon.dari(data.ikon)
            Glide.with(context).load(ikon.gambar).into(imgIkon)
            imgIkon.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, ikon.warnaLatar))
            ImageViewCompat.setImageTintList(imgIkon, ColorStateList.valueOf(ContextCompat.getColor(context, ikon.warnaIkon)))

            textJudul.text = data.judul
            textPesan.text = data.pesan
            textWaktu.text = waktuDari(data.createdAt)

            // Belum dibaca -> garis hijau + titik merah
            val tebalGaris = (1 * context.resources.displayMetrics.density).toInt()
            cardNotifikasi.strokeWidth = if (data.sudahDibaca) 0 else tebalGaris
            viewBelumDibaca.visibility = if (data.sudahDibaca) View.GONE else View.VISIBLE

            cardNotifikasi.setOnClickListener { onKlik(data) }
        }
    }

    override fun getItemCount(): Int = notifikasiList.size

    companion object {
        private val zona: ZoneId = ZoneId.of("Asia/Jakarta")
        private val localeId: Locale = Locale.forLanguageTag("id-ID")
        private val fmtJam = DateTimeFormatter.ofPattern("HH:mm")
        private val fmtTanggalPanjang = DateTimeFormatter.ofPattern("d MMMM yyyy", localeId)

        private fun waktuLokal(createdAt: String?) =
            createdAt?.let { runCatching { OffsetDateTime.parse(it).atZoneSameInstant(zona) }.getOrNull() }

        // "Hari ini" / "Kemarin" / "Minggu ini" / "30 September 2026"
        fun grupDari(createdAt: String?): String {
            val waktu = waktuLokal(createdAt) ?: return "Lainnya"
            val selisihHari = ChronoUnit.DAYS.between(waktu.toLocalDate(), LocalDate.now(zona))
            return when {
                selisihHari == 0L -> "Hari ini"
                selisihHari == 1L -> "Kemarin"
                selisihHari in 2..6 -> "Minggu ini"
                else -> waktu.format(fmtTanggalPanjang)
            }
        }

        // Jam di kanan atas kartu, contoh "10:24"
        fun waktuDari(createdAt: String?): String = waktuLokal(createdAt)?.format(fmtJam) ?: ""
    }
}
