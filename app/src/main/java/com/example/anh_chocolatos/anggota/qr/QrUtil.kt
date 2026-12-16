package com.example.anh_chocolatos.anggota.qr

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

// Pertemuan 14: Generate QR Code dengan ZXing
object QrUtil {

    // Warna modul QR = hijau tua SIKUDA (#134A30), latar putih
    private val WARNA_QR = Color.parseColor("#134A30")

    fun createQR(text: String, size: Int = 500): Bitmap {
        val writer = QRCodeWriter()
        val matrix = writer.encode(
            text,
            BarcodeFormat.QR_CODE,
            size,
            size,
            mapOf(EncodeHintType.CHARACTER_SET to "UTF-8", EncodeHintType.MARGIN to 1)
        )
        // Isi piksel sekaligus (lebih cepat daripada setPixel satu per satu)
        val pixels = IntArray(size * size) { i ->
            if (matrix.get(i % size, i / size)) WARNA_QR else Color.WHITE
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.RGB_565)
    }

    // Ambil no. anggota dari hasil scan, contoh "KUD-0457" (huruf besar/kecil sama saja)
    fun ambilNoAnggota(hasilScan: String): String? =
        Regex("KUD-\\d{4}").find(hasilScan.trim().uppercase())?.value
}
