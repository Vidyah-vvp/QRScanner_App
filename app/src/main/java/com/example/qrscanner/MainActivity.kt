package com.example.qrscanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.qrscanner.databinding.ActivityMainBinding
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var cameraExecutor: ExecutorService
    private var lastScannedValue: String? = null

    companion object {
        private const val CAMERA_PERMISSION_CODE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cameraExecutor = Executors.newSingleThreadExecutor()

        // Check permission and start camera
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_CODE
            )
        }

        // Handle the action button click
        binding.btnAction.setOnClickListener {
            lastScannedValue?.let { value ->
                handleAction(value)
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_CODE &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            binding.tvResult.text = "Camera permission is required to scan QR codes."
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(
                        cameraExecutor,
                        QRCodeAnalyzer(
                            scanRect    = binding.scanOverlay.scanRect,   // pass the overlay rect
                            previewWidth  = binding.previewView.width,
                            previewHeight = binding.previewView.height,
                            onQRCodeDetected = { result ->
                                runOnUiThread { onQRCodeDetected(result) }
                            }
                        )
                    )
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalyzer
                )
            } catch (e: Exception) {
                Log.e("QRScanner", "Camera binding failed: ${e.message}")
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private fun onQRCodeDetected(value: String) {
        if (value == lastScannedValue) return // avoid repeating same result

        lastScannedValue = value
        binding.tvResult.text = value

        // Show action button based on content
        when {
            value.startsWith("http://") || value.startsWith("https://") -> {
                binding.btnAction.visibility = View.VISIBLE
                binding.btnAction.text = "Open Link"
            }
            value.contains("@") -> {
                binding.btnAction.visibility = View.VISIBLE
                binding.btnAction.text = "Send Email"
            }
            value.startsWith("tel:") -> {
                binding.btnAction.visibility = View.VISIBLE
                binding.btnAction.text = "Call Number"
            }
            else -> {
                binding.btnAction.visibility = View.GONE
            }
        }
    }

    private fun handleAction(value: String) {
        val intent = when {
            value.startsWith("http://") || value.startsWith("https://") ->
                Intent(Intent.ACTION_VIEW, Uri.parse(value))
            value.contains("@") ->
                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$value"))
            value.startsWith("tel:") ->
                Intent(Intent.ACTION_DIAL, Uri.parse(value))
            else -> null
        }
        intent?.let {
            try {
                startActivity(it)
            } catch (e: Exception) {
                Log.e("MainActivity", "Could not start activity", e)
            }
        }
    }
}
