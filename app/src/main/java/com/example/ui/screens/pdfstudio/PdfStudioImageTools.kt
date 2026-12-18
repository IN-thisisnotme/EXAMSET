package com.example.ui.screens.pdfstudio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.model.CanvasObjectAnnotation
import com.example.model.NormalizedPoint
import com.example.model.StudyDocumentGeometry
import com.example.util.AppPrivateDocumentStore
import java.io.File
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.roundToInt

/** The picked image waiting for the user to tap a page. */
internal object PdfImagePlacement {
    var pendingUri by mutableStateOf<Uri?>(null)
    var onPlace: (Uri, Int, NormalizedPoint) -> Unit = { _, _, _ -> }
}

/** Copies kept outside the annotation asset folder, which is swept of unused files. */
private fun savedImagesDir(context: Context, name: String) = File(context.filesDir, name).apply { mkdirs() }
private fun clipboardFiles(context: Context) = savedImagesDir(context, "image_clipboard").listFiles().orEmpty()
private fun stickerFiles(context: Context) = savedImagesDir(context, "image_stickers").listFiles().orEmpty()

@Composable
internal fun PdfImageSourceHost(
    visible: Boolean,
    onDismiss: () -> Unit,
    onGallery: () -> Unit,
    onPlace: (Uri, Int, NormalizedPoint) -> Unit
) {
    val context = LocalContext.current
    SideEffect { PdfImagePlacement.onPlace = onPlace }
    DisposableEffect(Unit) { onDispose { PdfImagePlacement.pendingUri = null } }

    var cameraPath by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    fun uriFor(file: File) = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) PdfImagePlacement.pendingUri = uri
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) PdfImagePlacement.pendingUri = Uri.fromFile(File(cameraPath))
    }

    if (!visible) return
    fun choose(action: () -> Unit) {
        onDismiss()
        runCatching(action).onFailure {
            android.widget.Toast.makeText(context, "No app available for this.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add image") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                @Composable
                fun entry(label: String, action: () -> Unit) {
                    Text(label, Modifier.fillMaxWidth().clickable { choose(action) }.padding(vertical = 14.dp))
                }
                entry("Gallery") { onGallery() }
                entry("Files") { files.launch(arrayOf("image/*")) }
                entry("Take a photo") {
                    val file = File(context.cacheDir, "photo_${UUID.randomUUID()}.jpg")
                    cameraPath = file.absolutePath
                    camera.launch(uriFor(file))
                }
                clipboardFiles(context).firstOrNull()?.let { copied ->
                    entry("Paste copied image") { PdfImagePlacement.pendingUri = Uri.fromFile(copied) }
                }
                PdfSelectionClip.copied?.let { items ->
                    entry("Paste copied selection") { PdfSelectionClip.pending = items }
                }
                PdfSelectionClip.stickers(context).forEachIndexed { index, items ->
                    entry("Selection sticker ${index + 1}") { PdfSelectionClip.pending = items }
                }
                val stickers = stickerFiles(context)
                if (stickers.isNotEmpty()) {
                    Text("My stickers", Modifier.padding(top = 8.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        stickers.forEach { file ->
                            val thumb = remember(file.path) {
                                BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = 4 })
                            }
                            if (thumb != null) {
                                Image(
                                    thumb.asImageBitmap(),
                                    contentDescription = "Sticker",
                                    modifier = Modifier.padding(4.dp).size(64.dp).clickable {
                                        choose { PdfImagePlacement.pendingUri = Uri.fromFile(file) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun BoxScope.PdfImagePlacementLayer(page: Int, toCanonical: (NormalizedPoint) -> NormalizedPoint) {
    val uri = PdfImagePlacement.pendingUri ?: return
    val currentToCanonical by rememberUpdatedState(toCanonical)
    Box(
        Modifier.matchParentSize().pointerInput(uri, page) {
            detectTapGestures { tap ->
                PdfImagePlacement.pendingUri = null
                PdfImagePlacement.onPlace(
                    uri, page,
                    currentToCanonical(NormalizedPoint(tap.x / size.width, tap.y / size.height))
                )
            }
        }
    )
    Surface(
        color = Color(0xCC555555),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.align(Alignment.Center).padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
            Text("Tap where you want to add the image", color = Color.White, modifier = Modifier.weight(1f, fill = false))
            TextButton(onClick = { PdfImagePlacement.pendingUri = null }) { Text("Cancel", color = Color.White) }
        }
    }
}

/** Action bar and rotate handle for the selected image. */
@Composable
internal fun PdfImageActionLayer(
    image: CanvasObjectAnnotation,
    objects: List<CanvasObjectAnnotation>,
    normRot: Int,
    stageSize: IntSize,
    onChange: (List<CanvasObjectAnnotation>, String?) -> Unit
) {
    val context = LocalContext.current
    val rect = StudyDocumentGeometry.rotateNormRect(image.rect, normRot)
    var cropping by remember(image.id) { mutableStateOf(false) }
    var barSize by remember { mutableStateOf(IntSize.Zero) }
    val others = objects.filterNot { it.id == image.id }

    fun toast(message: String) =
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()

    fun save(folder: String, replace: Boolean): Boolean = runCatching {
        val source = AppPrivateDocumentStore.resolvePrivateAssetFile(context, image.assetRef)
        val dir = savedImagesDir(context, folder)
        if (replace) dir.listFiles()?.forEach { it.delete() }
        source.copyTo(File(dir, image.assetRef), overwrite = true)
    }.isSuccess

    Surface(
        color = Color(0xF2262626),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .onSizeChanged { barSize = it }
            .offset {
                val top = rect.y * stageSize.height
                val y = if (top >= barSize.height + 8) top - barSize.height - 8
                else (rect.y + rect.height) * stageSize.height + 8
                val x = ((rect.x + rect.width / 2) * stageSize.width - barSize.width / 2)
                    .coerceIn(0f, (stageSize.width - barSize.width).coerceAtLeast(0).toFloat())
                IntOffset(x.roundToInt(), y.roundToInt())
            }
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            @Composable
            fun action(label: String, color: Color = Color.White, run: () -> Unit) {
                TextButton(onClick = run) { Text(label, color = color) }
            }
            action("Crop") { cropping = true }
            action("Copy") { toast(if (save("image_clipboard", true)) "Copied" else "Copy failed") }
            action("Cut") {
                if (save("image_clipboard", true)) onChange(others, null) else toast("Cut failed")
            }
            action("Sticker") { toast(if (save("image_stickers", false)) "Added to My stickers" else "Could not add") }
            action("Back") {
                val i = objects.indexOfFirst { it.id == image.id }
                if (i > 0) onChange(objects.toMutableList().apply { add(i - 1, removeAt(i)) }, image.id)
            }
            action("Front") {
                val i = objects.indexOfFirst { it.id == image.id }
                if (i in 0 until objects.lastIndex) {
                    onChange(objects.toMutableList().apply { add(i + 1, removeAt(i)) }, image.id)
                }
            }
            action("Delete", Color(0xFFF87171)) { onChange(others, null) }
        }
    }

    // Rotate handle: drag it around the image centre.
    val cx = (rect.x + rect.width / 2) * stageSize.width
    val cy = (rect.y + rect.height / 2) * stageSize.height
    var angle by remember(image.id, image.rotationDeg) { mutableStateOf(image.rotationDeg) }
    val latestImage by rememberUpdatedState(image)
    val latestObjects by rememberUpdatedState(objects)
    val latestChange by rememberUpdatedState(onChange)
    val radius = rect.width / 2 * stageSize.width + with(androidx.compose.ui.platform.LocalDensity.current) { 32.dp.toPx() }
    val half = with(androidx.compose.ui.platform.LocalDensity.current) { 20.dp.toPx() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset {
                val r = Math.toRadians(angle.toDouble())
                IntOffset(
                    (cx + radius * kotlin.math.cos(r).toFloat() - half).roundToInt(),
                    (cy + radius * kotlin.math.sin(r).toFloat() - half).roundToInt()
                )
            }
            .size(40.dp)
            .background(Color(0xFFFBBF24), CircleShape)
            .pointerInput(image.id, cx, cy, radius) {
                var x = 0f
                var y = 0f
                detectDragGestures(
                    onDragStart = {
                        val r = Math.toRadians(angle.toDouble())
                        x = radius * kotlin.math.cos(r).toFloat()
                        y = radius * kotlin.math.sin(r).toFloat()
                    },
                    onDrag = { change, drag ->
                        change.consume()
                        x += drag.x
                        y += drag.y
                        angle = Math.toDegrees(atan2(y, x).toDouble()).toFloat()
                    },
                    onDragEnd = {
                        latestChange(
                            latestObjects.map { if (it.id == latestImage.id) it.copy(rotationDeg = angle) else it },
                            latestImage.id
                        )
                    }
                )
            }
    ) { Text("\u21bb", color = Color.Black) }

    if (cropping) {
        PdfImageCropDialog(image, onDismiss = { cropping = false }) { cropped ->
            cropping = false
            onChange(objects.map { if (it.id == image.id) cropped else it }, image.id)
        }
    }
}

@Composable
private fun PdfImageCropDialog(
    image: CanvasObjectAnnotation,
    onDismiss: () -> Unit,
    onCropped: (CanvasObjectAnnotation) -> Unit
) {
    val context = LocalContext.current
    val source = remember(image.assetRef) {
        runCatching {
            BitmapFactory.decodeFile(
                AppPrivateDocumentStore.resolvePrivateAssetFile(context, image.assetRef).path
            )
        }.getOrNull()
    } ?: return
    var horizontal by remember { mutableStateOf(0f..1f) }
    var vertical by remember { mutableStateOf(0f..1f) }
    val x = (horizontal.start * source.width).toInt().coerceIn(0, source.width - 1)
    val y = (vertical.start * source.height).toInt().coerceIn(0, source.height - 1)
    val w = ((horizontal.endInclusive - horizontal.start) * source.width).toInt().coerceIn(1, source.width - x)
    val h = ((vertical.endInclusive - vertical.start) * source.height).toInt().coerceIn(1, source.height - y)
    val preview = remember(x, y, w, h) { Bitmap.createBitmap(source, x, y, w, h) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crop image") },
        text = {
            Column {
                Image(preview.asImageBitmap(), "Crop preview", Modifier.fillMaxWidth().height(240.dp))
                Text("Left and right")
                RangeSlider(value = horizontal, onValueChange = { if (it.endInclusive - it.start >= 0.05f) horizontal = it })
                Text("Top and bottom")
                RangeSlider(value = vertical, onValueChange = { if (it.endInclusive - it.start >= 0.05f) vertical = it })
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            TextButton(onClick = {
                runCatching {
                    val png = image.assetRef.endsWith(".png", ignoreCase = true)
                    val name = "img_${UUID.randomUUID()}.${if (png) "png" else "jpg"}"
                    AppPrivateDocumentStore.resolvePrivateAssetFile(context, name).outputStream().use {
                        preview.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 92, it)
                    }
                    onCropped(
                        image.copy(
                            assetRef = name,
                            rect = image.rect.copy(
                                x = image.rect.x + image.rect.width * horizontal.start,
                                y = image.rect.y + image.rect.height * vertical.start,
                                width = image.rect.width * (horizontal.endInclusive - horizontal.start),
                                height = image.rect.height * (vertical.endInclusive - vertical.start)
                            )
                        )
                    )
                }.onFailure { onDismiss() }
            }) { Text("Crop") }
        }
    )
}
