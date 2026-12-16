package com.example.anh_chocolatos.anggota.qr

import android.Manifest
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.anh_chocolatos.anggota.detail.DetailAnggotaActivity
import com.example.anh_chocolatos.data.api.ApiClient
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.example.anh_chocolatos.databinding.ActivityScanQrBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

// Pertemuan 14: Scan QR kartu anggota (CameraX + ML Kit) -> buka Detail Anggota dari Supabase
class ScanQrActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanQrBinding
    private lateinit var cameraExecutor: ExecutorService

    // Khusus format QR Code
    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
    )

    // Agar satu QR hanya diproses sekali (kamera mengirim banyak frame per detik)
    @Volatile private var sedangDiproses = false

    // Launcher izin kamera
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            // Tanpa izin kamera, scan masih bisa lewat galeri
            Toast.makeText(this, "Izin kamera ditolak, gunakan Pilih dari Galeri", Toast.LENGTH_SHORT).show()
        }
    }

    // Launcher pilih foto QR dari galeri (Photo Picker, tanpa izin storage)
    private val galeriLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scanDariGaleri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityScanQrBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        binding.btnKembali.setOnClickListener { finish() }
        binding.btnGaleri.setOnClickListener {
            galeriLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        cameraExecutor = Executors.newSingleThreadExecutor()

        if (hasCameraPermission()) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    @OptIn(ExperimentalGetImage::class)
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().apply {
                setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .apply {
                    setAnalyzer(cameraExecutor) { imageProxy ->
                        val mediaImage = imageProxy.image ?: return@setAnalyzer imageProxy.close()
                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

                        scanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                val rawValue = barcodes.firstOrNull()?.rawValue
                                if (rawValue != null && !sedangDiproses) {
                                    sedangDiproses = true
                                    runOnUiThread { prosesHasilScan(rawValue) }
                                }
                            }
                            .addOnCompleteListener { imageProxy.close() }
                    }
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer)
            } catch (e: Exception) {
                Log.e("ScanQr", "Gagal memulai kamera", e)
                Toast.makeText(this, "Kamera tidak dapat dibuka", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    // Scan QR dari foto galeri: InputImage.fromFilePath -> ML Kit -> proses yang sama dengan kamera
    private fun scanDariGaleri(uri: Uri) {
        if (sedangDiproses) return
        val image = try {
            InputImage.fromFilePath(this, uri)
        } catch (e: Exception) {
            Log.e("ScanQr", "Gagal membaca gambar", e)
            Toast.makeText(this, "Gambar tidak dapat dibaca", Toast.LENGTH_SHORT).show()
            return
        }
        sedangDiproses = true
        binding.tvScanResult.text = "Membaca QR dari gambar..."
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                val rawValue = barcodes.firstOrNull()?.rawValue
                if (rawValue != null) prosesHasilScan(rawValue)
                else tampilkanPesan("Tidak ada QR Code di gambar ini")
            }
            .addOnFailureListener { tampilkanPesan("Gagal membaca QR dari gambar") }
    }

    // Hasil scan -> cari anggota di Supabase: GET /anggota?no_anggota=eq.KUD-xxxx
    private fun prosesHasilScan(hasil: String) {
        val noAnggota = QrUtil.ambilNoAnggota(hasil)
        if (noAnggota == null) {
            tampilkanPesan("QR bukan kartu anggota SIKUDA:\n$hasil")
            return
        }

        binding.tvScanResult.text = "Mencari anggota $noAnggota..."
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val anggota = ApiClient.anggotaService.getAnggotaByNo("eq.$noAnggota").firstOrNull()
                if (anggota == null) {
                    tampilkanPesan("Anggota $noAnggota tidak ditemukan")
                } else {
                    binding.tvScanResult.text = "Ditemukan: ${anggota.nama} ($noAnggota)"
                    startActivity(DetailAnggotaActivity.buatIntent(this@ScanQrActivity, anggota))
                    finish()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tampilkanPesan("Gagal terhubung ke server, coba lagi")
            }
        }
    }

    // Tampilkan pesan, lalu siap scan lagi setelah 2 detik
    private fun tampilkanPesan(pesan: String) {
        binding.progressBar.visibility = View.GONE
        binding.tvScanResult.text = pesan
        lifecycleScope.launch {
            delay(2000)
            binding.tvScanResult.text = "Menunggu QR Code..."
            sedangDiproses = false
        }
    }

    // Matikan scanner & executor saat activity ditutup (mencegah memory leak)
    override fun onDestroy() {
        super.onDestroy()
        scanner.close()
        cameraExecutor.shutdown()
    }
}
