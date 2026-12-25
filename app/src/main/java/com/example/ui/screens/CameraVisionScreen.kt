package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaScreenTopBar
import com.example.ui.components.NeonButton
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@Composable
fun CameraVisionScreen(
    title: String = "Camera Vision",
    visionResponse: String,
    isAnalyzing: Boolean,
    onBack: () -> Unit,
    onAnalyzeBitmap: (Bitmap, String) -> Unit,
    onAnalyzeDocument: (Uri, String, String) -> Unit,
    onSpeakResponse: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showLiveCamera by remember { mutableStateOf(false) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedDocUri by remember { mutableStateOf<Uri?>(null) }
    var selectedDocName by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }

    val imageCapture = remember { ImageCapture.Builder().build() }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) showLiveCamera = true
    }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedDocUri = null
            selectedDocName = ""
            showLiveCamera = false
            selectedBitmap = decodeBitmapFromUri(context, uri)
        }
    }

    // Zero-permission Storage Access Framework Document/PDF Picker
    val documentPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            showLiveCamera = false
            selectedBitmap = null
            selectedDocUri = uri
            selectedDocName = queryDisplayName(context, uri)
        }
    }

    val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_vision_banner) else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = title,
            subtitle = "Multimodal Gemini Vision & PDF Reader",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live CameraX Preview OR Selected Image OR Vision Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 11f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(GlassSurface)
                    .border(1.2.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    showLiveCamera && hasCameraPermission -> {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    runCatching {
                                        cameraProvider.unbindAll()
                                        cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            imageCapture
                                        )
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    selectedBitmap != null -> {
                        Image(
                            bitmap = selectedBitmap!!.asImageBitmap(),
                            contentDescription = "Selected image for vision analysis",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    selectedDocUri != null -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(selectedDocName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text("Ready for Gemini summary & Q&A", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    else -> {
                        AsyncImage(
                            model = R.drawable.img_vision_banner,
                            contentDescription = "Maya Camera Vision scanner banner",
                            placeholder = previewBanner,
                            error = previewBanner,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // Capture / Pick / Document row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeonButton(
                    text = if (showLiveCamera) "Capture" else "Camera",
                    icon = Icons.Rounded.CameraAlt,
                    isSecondary = !showLiveCamera,
                    onClick = {
                        if (!hasCameraPermission) {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        } else if (!showLiveCamera) {
                            showLiveCamera = true
                        } else {
                            val tmp = File(context.cacheDir, "camera/vision_${System.currentTimeMillis()}.jpg")
                            tmp.parentFile?.mkdirs()
                            val output = ImageCapture.OutputFileOptions.Builder(tmp).build()
                            imageCapture.takePicture(
                                output,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        selectedDocUri = null
                                        selectedBitmap = BitmapFactory.decodeFile(tmp.absolutePath)
                                        showLiveCamera = false
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        showLiveCamera = false
                                    }
                                }
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("vision_camera_button")
                )

                NeonButton(
                    text = "Photo",
                    icon = Icons.Rounded.PhotoLibrary,
                    isSecondary = true,
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("vision_photo_button")
                )

                NeonButton(
                    text = "PDF/Doc",
                    icon = Icons.Rounded.Description,
                    isSecondary = true,
                    onClick = {
                        documentPickerLauncher.launch(arrayOf("application/pdf", "text/*"))
                    },
                    modifier = Modifier.weight(1f).testTag("vision_doc_button")
                )
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Ask Maya about this image or document") },
                placeholder = { Text("e.g., What is this? Summarize the key points in বাংলা", color = TextMuted) },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth().testTag("vision_prompt_input")
            )

            NeonButton(
                text = if (isAnalyzing) "Analyzing..." else "Analyze with Gemini Vision",
                icon = Icons.Rounded.AutoAwesome,
                enabled = !isAnalyzing && (selectedBitmap != null || selectedDocUri != null),
                onClick = {
                    val bmp = selectedBitmap
                    val doc = selectedDocUri
                    if (bmp != null) {
                        onAnalyzeBitmap(bmp, prompt)
                    } else if (doc != null) {
                        onAnalyzeDocument(doc, selectedDocName, prompt)
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("vision_analyze_button")
            )

            if (isAnalyzing) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(color = NeonCyan, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Maya is examining...", style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                }
            }

            if (visionResponse.isNotBlank()) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = ElectricBlue
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Maya's Analysis", style = MaterialTheme.typography.titleMedium, color = NeonCyan, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onSpeakResponse(visionResponse) }) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak analysis", tint = NeonCyan)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(visionResponse, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
            }

            if (selectedBitmap != null || selectedDocUri != null) {
                NeonButton(
                    text = "Reset Selection",
                    icon = Icons.Rounded.Refresh,
                    isSecondary = true,
                    onClick = {
                        selectedBitmap = null
                        selectedDocUri = null
                        selectedDocName = ""
                        showLiveCamera = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
        }
    }
}

private fun decodeBitmapFromUri(context: android.content.Context, uri: Uri): Bitmap? {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    }.getOrNull()
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
        }
    }.getOrNull() ?: uri.lastPathSegment ?: "document"
}
