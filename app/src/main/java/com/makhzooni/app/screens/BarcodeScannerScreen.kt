package com.makhzooni.app.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun BarcodeScannerScreen(
    onBarcodeDetected: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var barcode by remember {
        mutableStateOf("")
    }

    var errorMessage by remember {
        mutableStateOf("")
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var previewView by remember {
        mutableStateOf<PreviewView?>(null)
    }

    var cameraError by remember {
        mutableStateOf("")
    }

    val callback by rememberUpdatedState(onBarcodeDetected)

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            hasPermission = granted

            if (!granted) {
                cameraError = "يجب السماح باستخدام الكاميرا لقراءة الباركود"
            } else {
                cameraError = ""
            }
        }

    val scannerOptions = remember {
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_ALL_FORMATS
            )
            .build()
    }

    val scanner = remember {
        BarcodeScanning.getClient(scannerOptions)
    }

    val cameraExecutor = remember {
        Executors.newSingleThreadExecutor()
    }

    val barcodeDetected = remember {
        AtomicBoolean(false)
    }

    DisposableEffect(Unit) {
        onDispose {
            scanner.close()
            cameraExecutor.shutdown()
        }
    }

    LaunchedEffect(previewView, hasPermission) {

        val view = previewView

        if (view == null || !hasPermission) {
            return@LaunchedEffect
        }

        try {

            val cameraProviderFuture =
                ProcessCameraProvider.getInstance(context)

            cameraProviderFuture.addListener({

                try {

                    val cameraProvider =
                        cameraProviderFuture.get()

                    val preview = Preview.Builder()
                        .build()
                        .also {
                            it.surfaceProvider =
                                view.surfaceProvider
                        }

                    val imageAnalysis =
                        ImageAnalysis.Builder()
                            .setBackpressureStrategy(
                                ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                            )
                            .build()

                    imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->

                        val mediaImage =
                            imageProxy.image

                        if (
                            mediaImage == null ||
                            barcodeDetected.get()
                        ) {
                            imageProxy.close()
                        } else {

                            val inputImage =
                                InputImage.fromMediaImage(
                                    mediaImage,
                                    imageProxy.imageInfo.rotationDegrees
                                )

                            scanner.process(inputImage)
                                .addOnSuccessListener { barcodes ->

                                    val value = barcodes
                                        .firstOrNull {
                                            !it.rawValue.isNullOrBlank()
                                        }
                                        ?.rawValue
                                        ?.trim()

                                    if (
                                        !value.isNullOrEmpty() &&
                                        barcodeDetected.compareAndSet(
                                            false,
                                            true
                                        )
                                    ) {
                                        callback(value)
                                    }
                                }
                                .addOnFailureListener {
                                    // تجاهل الإطار غير المقروء
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        }
                    }

                    cameraProvider.unbindAll()

                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )

                    cameraError = ""

                } catch (e: Exception) {

                    cameraError =
                        e.message ?: "تعذر تشغيل الكاميرا"
                }

            }, ContextCompat.getMainExecutor(context))

        } catch (e: Exception) {

            cameraError =
                e.message ?: "حدث خطأ في الكاميرا"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Text(
            text = "قراءة الباركود",
            fontSize = 26.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "وجّه كاميرا الهاتف نحو الباركود"
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (hasPermission) {

            AndroidView(
                factory = { ctx ->

                    PreviewView(ctx).also {
                        it.scaleType =
                            PreviewView.ScaleType.FILL_CENTER

                        previewView = it
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            )

        } else {

            Button(
                onClick = {
                    permissionLauncher.launch(
                        Manifest.permission.CAMERA
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("السماح باستخدام الكاميرا")
            }
        }

        if (cameraError.isNotEmpty()) {

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = cameraError,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        HorizontalDivider()

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "أو أدخل الباركود يدوياً",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = barcode,
            onValueChange = {
                barcode = it
                errorMessage = ""
            },
            label = {
                Text("رقم الباركود")
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {

                val normalized = barcode.trim()

                if (normalized.isEmpty()) {

                    errorMessage =
                        "أدخل رقم الباركود أولاً"

                } else {

                    callback(normalized)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("تأكيد الباركود")
        }

        if (errorMessage.isNotEmpty()) {

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("العودة")
        }
    }
}
