package com.example.qrscanner

import android.graphics.Rect
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

class QRCodeAnalyzer(
    private val scanRect: android.graphics.RectF?,   // screen scan box coords
    private val previewWidth: Int,                    // PreviewView width in px
    private val previewHeight: Int,                   // PreviewView height in px
    private val onQRCodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()

    private val scanner = BarcodeScanning.getClient(options)

    @androidx.camera.core.ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image ?: run {
            imageProxy.close()
            return
        }

        var image = InputImage.fromMediaImage(
            mediaImage,
            imageProxy.imageInfo.rotationDegrees
        )

        // If a scan rect is provided, calculate the equivalent crop
        // region inside the camera image coordinate space
        val cropRect = scanRect?.let {
            val scaleX = imageProxy.width.toFloat() / previewHeight  // note: image is rotated
            val scaleY = imageProxy.height.toFloat() / previewWidth

            Rect(
                (it.left   * scaleX).toInt().coerceAtLeast(0),
                (it.top    * scaleY).toInt().coerceAtLeast(0),
                (it.right  * scaleX).toInt().coerceAtMost(imageProxy.width),
                (it.bottom * scaleY).toInt().coerceAtMost(imageProxy.height)
            )
        }

        // Apply the crop rect to tell ML Kit to only scan inside it
        if (cropRect != null && !cropRect.isEmpty) {
            image = InputImage.fromMediaImage(
                mediaImage,
                imageProxy.imageInfo.rotationDegrees,
            )
            // Pass crop hint to ML Kit via the image's crop rect
            mediaImage.cropRect = cropRect
        }

        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                for (barcode in barcodes) {
                    barcode.rawValue?.let { onQRCodeDetected(it) }
                }
            }
            .addOnFailureListener { /* skip frame */ }
            .addOnCompleteListener { imageProxy.close() }
    }
}
