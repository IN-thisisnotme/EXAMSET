package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import android.content.Intent
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.AttemptEntity
import com.example.data.PaperEntity
import com.example.data.toQuestionPaper
import com.example.util.AnswerKeyMatcher
import com.example.util.CameraCaptureHelper
import com.example.util.ExamJsonHelper
import com.example.util.ExamNumberGenerator
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.QuestionPaper
import com.example.ui.theme.ExamTheme
import com.example.util.OmrVisionProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * High-accuracy OMR scanner dialog that accepts photo capture or gallery images of NEET OMR sheets.
 * Runs optical drop-out ink attenuation, projective homography unwarping, bubble sampling,
 * and automatic grading against official answer keys.
 */
@Composable
fun OmrScannerDialog(
    paper: QuestionPaper,
    allPapers: List<PaperEntity> = emptyList(),
    allAttempts: List<AttemptEntity> = emptyList(),
    onSwitchPaper: ((PaperEntity) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSubmitResult: (OmrVisionProcessor.OmrScanOutput) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var activePaper by remember(paper) { mutableStateOf(paper) }
    var cachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var processingStage by remember { mutableStateOf("") }
    var scanResult by remember { mutableStateOf<OmrVisionProcessor.OmrScanOutput?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    fun processBitmap(bitmap: Bitmap, targetPaper: QuestionPaper = activePaper) {
        cachedBitmap = bitmap
        isProcessing = true
        errorMessage = null
        processingStage = "Analyzing image and optical registration anchors..."

        coroutineScope.launch(Dispatchers.Default) {
            try {
                val argbBitmap = if (bitmap.config != Bitmap.Config.ARGB_8888) {
                    bitmap.copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    bitmap
                }

                withContext(Dispatchers.Main) {
                    processingStage = "Projecting homography unwarping & drop-out filter..."
                }

                val initialResult = OmrVisionProcessor.processOmr(
                    bitmap = argbBitmap,
                    paper = targetPaper
                )

                var finalPaper = targetPaper
                var finalResult = initialResult
                val header = initialResult.headerResult
                if (header != null && allPapers.isNotEmpty()) {
                    val candidateBooklet = header.bookletNumber.trim()
                    val candidateSet = header.bookletCode.trim()
                    val candidateRoll = header.rollNumber.trim()
                    val matchedEntity = allPapers.firstOrNull { entity ->
                        (candidateBooklet.isNotBlank() && candidateBooklet != "0000000" && entity.bookletNumber.trim() == candidateBooklet) ||
                        (candidateSet.isNotBlank() && (entity.setNumber.contains(candidateSet, ignoreCase = true) || ExamNumberGenerator.extractBookletCode(entity.setNumber) == candidateSet)) ||
                        (candidateRoll.isNotBlank() && candidateRoll != "0000000000" && entity.rollNumber.trim() == candidateRoll)
                    }
                    if (matchedEntity != null && matchedEntity.id != targetPaper.id) {
                        val matchedPaper = matchedEntity.toQuestionPaper()
                        finalPaper = matchedPaper
                        finalResult = OmrVisionProcessor.processOmr(bitmap = argbBitmap, paper = matchedPaper)
                        withContext(Dispatchers.Main) {
                            activePaper = matchedPaper
                            onSwitchPaper?.invoke(matchedEntity)
                        }
                    }
                }

                withContext(Dispatchers.Main) {
                    isProcessing = false
                    scanResult = finalResult
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    errorMessage = "Scan evaluation failed: ${e.localizedMessage ?: "Unknown optical error"}. Please ensure all four corner black anchors are visible with adequate lighting."
                }
            }
        }
    }

    fun loadBitmapFromUri(uri: Uri) {
        selectedImageUri = uri
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                withContext(Dispatchers.Main) {
                    processBitmap(bitmap)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    errorMessage = "Could not load image: ${e.localizedMessage}"
                }
            }
        }
    }

    var highResCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    // Full-resolution camera launcher (writes full A4 camera photo to temporary FileProvider URI)
    val fullCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val uri = highResCameraUri
        highResCameraUri = null
        if (success && uri != null) {
            loadBitmapFromUri(uri)
        }
    }

    // Modern Zero-Permission Photo Picker launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            loadBitmapFromUri(uri)
        }
    }

    // Photo picker fallback launcher (Standard Gallery Intent)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            loadBitmapFromUri(uri)
        }
    }

    // Fallback thumbnail camera capture launcher (if FileProvider URI creation is unavailable)
    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { previewBitmap: Bitmap? ->
        if (previewBitmap != null) {
            processBitmap(previewBitmap)
        }
    }

    Dialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isProcessing,
            dismissOnClickOutside = !isProcessing
        )
    ) {
        val adaptive = ExamTheme.adaptive
        val outerPad = if (adaptive.isMiniWindow) 8.dp else 16.dp
        val scannerMaxW = if (adaptive.windowWidthDp >= 680f) 760.dp else adaptive.dialogMaxWidthDp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(outerPad),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = modifier
                    .widthIn(max = scannerMaxW)
                    .fillMaxSize(),
                shape = RoundedCornerShape(tokens.dialogRadius),
                color = colors.surface,
                border = BorderStroke(1.2.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(tokens.spacingMd)
                ) {
                // Header with Title and Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = Color(0xFFBE185D).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFFBE185D).copy(alpha = 0.3f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.DocumentScanner,
                                contentDescription = null,
                                tint = Color(0xFFBE185D),
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Optical OMR Sheet Scanner",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Auto-evaluates NEET 200 MCQ magenta answer sheets",
                                fontSize = 11.5.sp,
                                color = colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = onDismiss,
                        enabled = !isProcessing,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("omr_scanner_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Scanner",
                            tint = colors.inkBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = colors.border, thickness = 0.8.dp)
                Spacer(modifier = Modifier.height(16.dp))

                // Body content based on state
                val currentResult = scanResult
                when {
                    isProcessing -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(54.dp),
                                    color = Color(0xFFBE185D),
                                    strokeWidth = 4.dp
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    text = processingStage,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.inkBold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Filtering out magenta drop-out ink & detecting pencil/pen marks...",
                                    fontSize = 12.sp,
                                    color = colors.muted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    currentResult != null -> {
                        ScannedResultReviewView(
                            result = currentResult,
                            paper = activePaper,
                            allPapers = allPapers,
                            allAttempts = allAttempts,
                            onSwitchToPaper = { targetEntity ->
                                val newPaper = targetEntity.toQuestionPaper()
                                activePaper = newPaper
                                onSwitchPaper?.invoke(targetEntity)
                                cachedBitmap?.let { bmp ->
                                    processBitmap(bmp, newPaper)
                                }
                            },
                            onRescan = {
                                scanResult = null
                                errorMessage = null
                            },
                            onSubmit = { verifiedOutput ->
                                onSubmitResult(verifiedOutput)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    else -> {
                        // Image capture / upload picker options
                        ScannerUploadPromptsView(
                            paper = activePaper,
                            errorMessage = errorMessage,
                            onPickCamera = {
                                val tempUri = CameraCaptureHelper.createTempPictureUri(context)
                                if (tempUri != null) {
                                    highResCameraUri = tempUri
                                    runCatching { fullCameraLauncher.launch(tempUri) }
                                        .onFailure {
                                            highResCameraUri = null
                                            errorMessage = "No camera app is available on this device."
                                        }
                                } else {
                                    runCatching { cameraPreviewLauncher.launch(null) }
                                        .onFailure {
                                            errorMessage = "No camera app is available on this device."
                                        }
                                }
                            },
                            onPickGallery = {
                                runCatching {
                                    if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } else {
                                        galleryLauncher.launch("image/*")
                                    }
                                }.onFailure {
                                    errorMessage = "No gallery or photo picker app is available on this device."
                                }
                            },
                            onDismiss = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                }
            }
        }
    }
}

/**
 * Upload prompt section with camera and gallery selection cards and optical guidance tips.
 */
@Composable
private fun ScannerUploadPromptsView(
    paper: QuestionPaper,
    errorMessage: String?,
    onPickCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)
    ) {
        if (errorMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = colors.amberLight,
                    border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(tokens.spacingMd),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = colors.amber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(tokens.spacingSm))
                        Text(
                            text = errorMessage,
                            fontSize = 12.5.sp,
                            color = colors.inkBold,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                border = tokens.cardBorderStroke(colors)
            ) {
                Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
                    Text(
                        text = "Step 1: Capture or Upload Filled OMR Sheet",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Paper: ${paper.metadata.title.ifBlank { "NEET Mock Practice Set" }} (${paper.questions.size} Questions)",
                        fontSize = 12.sp,
                        color = colors.muted
                    )

                    val msqCount = remember(paper.questions) {
                        paper.questions.count { com.example.util.AnswerKeyMatcher.isMultiSelect(it) }
                    }
                    if (msqCount > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.amberLight,
                            border = BorderStroke(0.8.dp, colors.amber.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Note: Paper contains $msqCount MSQ item(s). Optical OMR scanning captures one bubble per row (single-choice); take the in-app CBT or interactive HTML test for multi-selection grading.",
                                fontSize = 11.5.sp,
                                color = colors.amber,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stackButtons = maxWidth < 360.dp || LocalDensity.current.fontScale >= 1.35f
                        if (stackButtons) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onPickCamera,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("omr_scan_camera_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFBE185D),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Take Photo",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = onPickGallery,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("omr_scan_gallery_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.2.dp, colors.border),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = colors.inkBold
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = colors.teal
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "From Gallery",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Camera capture button
                                Button(
                                    onClick = onPickCamera,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("omr_scan_camera_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFBE185D),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Take Photo",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Gallery / File upload button
                                OutlinedButton(
                                    onClick = onPickGallery,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("omr_scan_gallery_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.2.dp, colors.border),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = colors.inkBold
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = colors.teal
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "From Gallery",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                border = tokens.cardBorderStroke(colors)
            ) {
                Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFBE185D),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Best Practices for 100% Accuracy",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OmrTipItem(
                        number = "1",
                        title = "Four Corner Anchors",
                        detail = "Ensure all 4 solid black corner marker squares (top-left, top-right, bottom-left, bottom-right) are clearly in frame. They allow perspective correction."
                    )
                    OmrTipItem(
                        number = "2",
                        title = "Adequate Lighting & Flat Surface",
                        detail = "Place the sheet on a flat table without folds. Avoid harsh direct shadows or extreme glare on the response bubble columns."
                    )
                    OmrTipItem(
                        number = "3",
                        title = "Drop-Out Ink Advantage",
                        detail = "The magenta/pink template markings naturally drop out under our optical filter, leaving only your dark ballpoint or 2B pencil marks for grading."
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("omr_scanner_bottom_close_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.2.dp, colors.border),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colors.inkBold
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.muted
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Close Scanner",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun OmrTipItem(
    number: String,
    title: String,
    detail: String
) {
    val colors = ExamTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFFBE185D).copy(alpha = 0.12f),
            modifier = Modifier.size(20.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = number,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFBE185D)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkBold
            )
            Text(
                text = detail,
                fontSize = 11.sp,
                color = colors.muted,
                lineHeight = 15.sp
            )
        }
    }
}

/**
 * Result display screen after OMR evaluation showing score, accuracy, questions table, and save action.
 */
@Composable
private fun ScannedResultReviewView(
    result: OmrVisionProcessor.OmrScanOutput,
    paper: QuestionPaper,
    allPapers: List<PaperEntity> = emptyList(),
    allAttempts: List<AttemptEntity> = emptyList(),
    onSwitchToPaper: (PaperEntity) -> Unit = {},
    onRescan: () -> Unit,
    onSubmit: (OmrVisionProcessor.OmrScanOutput) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val totalQuestions = result.totalQuestions
    val score = result.exactScore
    val maxScore = result.maxExactScore
    val correct = result.correctCount
    val incorrect = result.incorrectCount
    val unanswered = result.unattemptedCount
    val posMarks = if (paper.metadata.positiveMarks > 0.0) paper.metadata.positiveMarks else 4.0
    val negMarks = if (paper.metadata.negativeMarks >= 0.0) paper.metadata.negativeMarks else 1.0
    val unkMarks = if (paper.metadata.unattendedMarks >= 0.0) paper.metadata.unattendedMarks else 0.0

    var editableRollNumber by remember { mutableStateOf(result.headerResult?.rollNumber ?: "") }
    var editableBookletNumber by remember { mutableStateOf(result.headerResult?.bookletNumber ?: "") }
    var editableBookletCode by remember { mutableStateOf(result.headerResult?.bookletCode ?: "A") }
    var isEditingHeader by remember { mutableStateOf(false) }

    // Question audit filter: "ALL", "CORRECT", "INCORRECT", "UNANSWERED"
    var auditFilter by remember { mutableStateOf("ALL") }

    val accuracyPercent = if (result.attemptedCount > 0) {
        ((correct.toFloat() / result.attemptedCount) * 100).toInt().coerceIn(0, 100)
    } else 0

    // Check if booklet code matches active paper
    val activePaperSet = paper.metadata.setNumber.trim()
    val isSetMatching = activePaperSet.contains(editableBookletCode, ignoreCase = true)

    // Profound Paper Matching: Search database for paper matching detected booklet number or set code
    val cleanBooklet = editableBookletNumber.filter { it.isDigit() }
    val cleanCode = editableBookletCode.trim().uppercase()
    val matchedPaperEntity = remember(editableBookletNumber, editableBookletCode, allPapers) {
        allPapers.firstOrNull { p ->
            (cleanBooklet.isNotBlank() && p.bookletNumber.trim() == cleanBooklet) ||
            (cleanCode.isNotBlank() && (p.setNumber.contains(cleanCode, ignoreCase = true) ||
                ExamNumberGenerator.extractBookletCode(p.setNumber).equals(cleanCode, ignoreCase = true)) &&
                (paper.metadata.folderId == null || p.folderId == paper.metadata.folderId))
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Summary & Candidate Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardRadius),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
            border = tokens.cardBorderStroke(colors)
        ) {
            Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Scanned OMR Evaluation",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.muted
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = formatOmrMarks(score),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Black,
                                color = when {
                                    score > 0.0 -> colors.teal
                                    score < 0.0 -> colors.red
                                    else -> colors.inkBold
                                },
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "/ ${formatOmrMarks(maxScore)} marks",
                                fontSize = 14.sp,
                                color = colors.muted,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.tealLight,
                        border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$accuracyPercent%",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.teal
                            )
                            Text(
                                text = "Accuracy",
                                fontSize = 10.sp,
                                color = colors.muted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Corner Fiducial Alignment Badge
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (result.cornersLocked) Color(0xFFECFDF5) else Color(0xFFFFFBEB),
                    border = BorderStroke(0.8.dp, if (result.cornersLocked) Color(0xFF10B981) else Color(0xFFF59E0B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (result.cornersLocked) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (result.cornersLocked) Color(0xFF059669) else Color(0xFFD97706),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (result.cornersLocked)
                                "4 Corner Registration Anchors Locked (Perspective Corrected)"
                            else
                                "Perspective Approximation (Ensure all 4 corner black anchors are visible)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (result.cornersLocked) Color(0xFF065F46) else Color(0xFF92400E)
                        )
                    }
                }

                // Profound Matching Alert Card (if sheet belongs to another saved set)
                if (matchedPaperEntity != null && matchedPaperEntity.id != paper.id) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(1.2.dp, Color(0xFF3B82F6)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PROFOUND MATCH DETECTED IN DATABASE", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                                }
                                Text("${matchedPaperEntity.title} (Set ${matchedPaperEntity.setNumber})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                                Text("Booklet #${matchedPaperEntity.bookletNumber} • ${matchedPaperEntity.questionCount} Questions", fontSize = 10.5.sp, color = colors.muted)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onSwitchToPaper(matchedPaperEntity) },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                            ) {
                                Text("Score for Set ${matchedPaperEntity.setNumber}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Candidate Header Identification Card with in-place review & editing
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFF0284C7).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "STUDENT CANDIDATE IDENTIFICATION",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0284C7),
                                    letterSpacing = 0.5.sp
                                )
                                if (isSetMatching) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(3.dp),
                                        color = Color(0xFFECFDF5)
                                    ) {
                                        Text(
                                            text = "MATCHES $activePaperSet",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF059669),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { isEditingHeader = !isEditingHeader },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isEditingHeader) Icons.Default.Check else Icons.Default.Edit,
                                    contentDescription = "Edit Candidate Data",
                                    tint = Color(0xFF0284C7),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        if (isEditingHeader) {
                            // Editable fields: stack vertically on narrow width or large font scale
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val stackCandidateFields = maxWidth < 460.dp || LocalDensity.current.fontScale >= 1.3f
                                if (stackCandidateFields) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = editableRollNumber,
                                            onValueChange = { if (it.length <= 10 && it.all { c -> c.isDigit() }) editableRollNumber = it },
                                            label = { Text("Roll No. (10 digits)", fontSize = 11.sp) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = editableBookletNumber,
                                                onValueChange = { if (it.length <= 7 && it.all { c -> c.isDigit() }) editableBookletNumber = it },
                                                label = { Text("Booklet No. (7)", fontSize = 11.sp) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = Color.White,
                                                    unfocusedContainerColor = Color.White
                                                ),
                                                modifier = Modifier.weight(1.4f)
                                            )
                                            OutlinedTextField(
                                                value = editableBookletCode,
                                                onValueChange = { if (it.length <= 2) editableBookletCode = it.uppercase() },
                                                label = { Text("Set", fontSize = 11.sp) },
                                                singleLine = true,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = Color.White,
                                                    unfocusedContainerColor = Color.White
                                                ),
                                                modifier = Modifier.weight(0.8f)
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = editableRollNumber,
                                            onValueChange = { if (it.length <= 10 && it.all { c -> c.isDigit() }) editableRollNumber = it },
                                            label = { Text("Roll No. (10 digits)", fontSize = 10.sp) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White
                                            ),
                                            modifier = Modifier.weight(1.3f)
                                        )

                                        OutlinedTextField(
                                            value = editableBookletNumber,
                                            onValueChange = { if (it.length <= 7 && it.all { c -> c.isDigit() }) editableBookletNumber = it },
                                            label = { Text("Booklet No. (7 digits)", fontSize = 10.sp) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White
                                            ),
                                            modifier = Modifier.weight(1.1f)
                                        )

                                        OutlinedTextField(
                                            value = editableBookletCode,
                                            onValueChange = { if (it.length <= 2) editableBookletCode = it.uppercase() },
                                            label = { Text("Set", fontSize = 10.sp) },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White
                                            ),
                                            modifier = Modifier.weight(0.6f)
                                        )
                                    }
                                }
                            }
                        } else {
                            // Read-only presentation with confidence & candidate profile
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("CANDIDATE ROLL NO.", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colors.muted)
                                    Text(
                                        text = editableRollNumber.ifBlank { "Not Detected" },
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFF0284C7)
                                    )
                                    val rollConf = result.headerResult?.rollNumberConfidence ?: 1.0f
                                    Text(
                                        text = "Conf: ${(rollConf * 100).toInt()}%",
                                        fontSize = 9.sp,
                                        color = if (rollConf >= 0.75f) Color(0xFF16A34A) else Color(0xFFD97706),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Column {
                                    Text("BOOKLET NO.", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colors.muted)
                                    Text(
                                        text = editableBookletNumber.ifBlank { "Not Detected" },
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFFBE185D)
                                    )
                                    val bookletConf = result.headerResult?.bookletNumberConfidence ?: 1.0f
                                    Text(
                                        text = "Conf: ${(bookletConf * 100).toInt()}%",
                                        fontSize = 9.sp,
                                        color = if (bookletConf >= 0.75f) Color(0xFF16A34A) else Color(0xFFD97706),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("SET CODE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colors.muted)
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color(0xFFFDF2F8),
                                        border = BorderStroke(0.6.dp, Color(0xFFBE185D))
                                    ) {
                                        Text(
                                            text = "Set $editableBookletCode",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFBE185D),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    val codeConf = result.headerResult?.bookletCodeConfidence ?: 1.0f
                                    Text(
                                        text = "Conf: ${(codeConf * 100).toInt()}%",
                                        fontSize = 9.sp,
                                        color = if (codeConf >= 0.75f) Color(0xFF16A34A) else Color(0xFFD97706),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            // Profound Candidate Profile Fetching from database attempts
                            val candidateAttempts = remember(editableRollNumber, allAttempts) {
                                if (editableRollNumber.isNotBlank()) {
                                    allAttempts.filter { it.getCandidateRollNumber() == editableRollNumber && it.isSubmitted }
                                } else emptyList()
                            }
                            if (candidateAttempts.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFFF0FDF4),
                                    border = BorderStroke(0.6.dp, Color(0xFF22C55E).copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Candidate Profile: ${candidateAttempts.size} prior attempt(s) • Best Score: ${candidateAttempts.maxOf { it.score }.toInt()} marks",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF15803D)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Breakdown pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BreakdownStatChip(
                        label = "Correct",
                        count = correct,
                        color = colors.green,
                        bgColor = colors.greenLight,
                        modifier = Modifier.weight(1f)
                    )
                    BreakdownStatChip(
                        label = "Incorrect",
                        count = incorrect,
                        color = colors.red,
                        bgColor = colors.redLight,
                        modifier = Modifier.weight(1f)
                    )
                    BreakdownStatChip(
                        label = "Unanswered",
                        count = unanswered,
                        color = colors.muted,
                        bgColor = colors.surface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Questions audit filter tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs)
        ) {
            val filterOptions = listOf(
                "ALL" to "All (${result.questionResults.size})",
                "CORRECT" to "Correct ($correct)",
                "INCORRECT" to "Incorrect ($incorrect)",
                "UNANSWERED" to "Skipped ($unanswered)"
            )
            filterOptions.forEach { (key, label) ->
                val isSelected = auditFilter == key
                Surface(
                    shape = RoundedCornerShape(tokens.pillRadius),
                    color = if (isSelected) Color(0xFF0284C7) else colors.surfaceVariant,
                    border = BorderStroke(0.8.dp, if (isSelected) Color(0xFF0284C7) else colors.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = tokens.minTouchTarget)
                        .clickable { auditFilter = key }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else colors.inkBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Filtered Question list
        val allQuestionsList = result.questionResults.values.toList().sortedBy { it.questionNum }
        val filteredList = allQuestionsList.filter { item ->
            val officialQuestion = paper.questions.getOrNull(item.questionNum - 1)
            val isNeutralized = officialQuestion?.isNeutralized == true
            val officialAnswerRaw = officialQuestion?.correctAnswer.orEmpty()
            val markedChar = item.selectedOption?.toString()
            val isCorrect = !item.isMultipleMarked && markedChar != null &&
                (isNeutralized || AnswerKeyMatcher.areKeysEquivalent(officialAnswerRaw, markedChar))
            val isIncorrect = !item.isMultipleMarked && markedChar != null &&
                !isNeutralized && !AnswerKeyMatcher.areKeysEquivalent(officialAnswerRaw, markedChar)
            val isUnanswered = !item.isMultipleMarked && markedChar == null

            when (auditFilter) {
                "CORRECT" -> isCorrect
                "INCORRECT" -> isIncorrect || item.isMultipleMarked
                "UNANSWERED" -> isUnanswered
                else -> true
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(filteredList, key = { it.questionNum }) { item ->
                val officialQuestion = paper.questions.getOrNull(item.questionNum - 1)
                val isNeutralized = officialQuestion?.isNeutralized == true
                val officialAnswerRaw = officialQuestion?.correctAnswer.orEmpty()
                val displayKey = if (isNeutralized) {
                    "Dropped"
                } else {
                    AnswerKeyMatcher.formatKeyForDisplay(officialAnswerRaw).ifBlank { "—" }
                }
                val markedChar = item.selectedOption?.toString()

                val isCorrect = !item.isMultipleMarked && markedChar != null &&
                    (isNeutralized || AnswerKeyMatcher.areKeysEquivalent(officialAnswerRaw, markedChar))
                val isIncorrect = !item.isMultipleMarked && markedChar != null &&
                    !isNeutralized && !AnswerKeyMatcher.areKeysEquivalent(officialAnswerRaw, markedChar)

                val itemMarks = result.questionMarks[item.questionNum] ?: when {
                    isCorrect || (isNeutralized && !item.isMultipleMarked) -> posMarks
                    isIncorrect || item.isMultipleMarked -> -negMarks
                    else -> -unkMarks
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.surface,
                    border = BorderStroke(0.6.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = String.format(java.util.Locale.US, "Q%03d", item.questionNum),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.width(44.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Marked: ${if (item.isMultipleMarked) "Multiple" else markedChar ?: "—"}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    isCorrect -> colors.green
                                    isIncorrect -> colors.red
                                    item.isMultipleMarked -> colors.amber
                                    else -> colors.muted
                                }
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Key: $displayKey",
                                fontSize = 11.5.sp,
                                color = colors.muted
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val (badgeBg, badgeFg, label) = when {
                                isCorrect || (isNeutralized && !item.isMultipleMarked) ->
                                    Triple(colors.greenLight, colors.green, formatSignedOmrMarks(itemMarks))
                                isIncorrect ->
                                    Triple(colors.redLight, colors.red, formatSignedOmrMarks(itemMarks))
                                item.isMultipleMarked ->
                                    Triple(colors.amberLight, colors.amber, formatSignedOmrMarks(itemMarks))
                                else ->
                                    Triple(colors.surfaceVariant, colors.muted, formatSignedOmrMarks(itemMarks))
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = badgeBg
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Action Buttons: Re-scan vs Share vs Save Verified Result
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useWrapActions = maxWidth < 400.dp || LocalDensity.current.fontScale >= 1.3f
            if (useWrapActions) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRescan,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = colors.inkBold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Re-Scan", fontSize = 11.5.sp, color = colors.inkBold)
                        }

                        OutlinedButton(
                            onClick = {
                                val verifiedHeader = (result.headerResult ?: OmrVisionProcessor.OmrHeaderScanResult(
                                    rollNumber = editableRollNumber,
                                    bookletNumber = editableBookletNumber,
                                    bookletCode = editableBookletCode
                                )).copy(
                                    rollNumber = editableRollNumber,
                                    bookletNumber = editableBookletNumber,
                                    bookletCode = editableBookletCode
                                )
                                val answersSnapshot = mutableMapOf<Int, String>()
                                for ((qNum, qResult) in result.questionResults) {
                                    val mark = qResult.selectedOption?.toString()
                                    if (!mark.isNullOrBlank() && !qResult.isMultipleMarked) {
                                        answersSnapshot[qNum] = mark
                                    }
                                }
                                val payload = ExamJsonHelper.OmrExportPayload(
                                    candidateRollNumber = verifiedHeader.rollNumber,
                                    candidateBookletNumber = verifiedHeader.bookletNumber,
                                    candidateSetCode = verifiedHeader.bookletCode,
                                    paperTitle = paper.metadata.title,
                                    paperId = paper.id,
                                    totalQuestions = result.totalQuestions,
                                    score = result.exactScore,
                                    correctCount = result.correctCount,
                                    incorrectCount = result.incorrectCount + result.multipleMarkedCount,
                                    unattemptedCount = result.unattemptedCount,
                                    answers = answersSnapshot
                                )
                                val json = ExamJsonHelper.omrEvaluationToJson(payload)
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, json)
                                    type = "application/json"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, "Share OMR Candidate Evaluation")
                                runCatching { context.startActivity(shareIntent) }
                                    .onFailure {
                                        android.widget.Toast.makeText(
                                            context,
                                            "No app available to share this evaluation.",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF0284C7).copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Evaluation",
                                modifier = Modifier.size(15.dp),
                                tint = Color(0xFF0284C7)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", fontSize = 11.5.sp, color = Color(0xFF0284C7), fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Button(
                        onClick = {
                            val verifiedHeader = (result.headerResult ?: OmrVisionProcessor.OmrHeaderScanResult(
                                rollNumber = editableRollNumber,
                                bookletNumber = editableBookletNumber,
                                bookletCode = editableBookletCode
                            )).copy(
                                rollNumber = editableRollNumber,
                                bookletNumber = editableBookletNumber,
                                bookletCode = editableBookletCode
                            )
                            val verifiedResult = result.copy(headerResult = verifiedHeader)
                            onSubmit(verifiedResult)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("omr_save_score_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.navyBanner,
                            contentColor = colors.navyBannerText
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save & Record Result", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRescan,
                        modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = colors.inkBold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Re-Scan", fontSize = 11.5.sp, color = colors.inkBold)
                    }

                    OutlinedButton(
                        onClick = {
                            val verifiedHeader = (result.headerResult ?: OmrVisionProcessor.OmrHeaderScanResult(
                                rollNumber = editableRollNumber,
                                bookletNumber = editableBookletNumber,
                                bookletCode = editableBookletCode
                            )).copy(
                                rollNumber = editableRollNumber,
                                bookletNumber = editableBookletNumber,
                                bookletCode = editableBookletCode
                            )
                            val answersSnapshot = mutableMapOf<Int, String>()
                            for ((qNum, qResult) in result.questionResults) {
                                val mark = qResult.selectedOption?.toString()
                                if (!mark.isNullOrBlank() && !qResult.isMultipleMarked) {
                                    answersSnapshot[qNum] = mark
                                }
                            }
                            val payload = ExamJsonHelper.OmrExportPayload(
                                candidateRollNumber = verifiedHeader.rollNumber,
                                candidateBookletNumber = verifiedHeader.bookletNumber,
                                candidateSetCode = verifiedHeader.bookletCode,
                                paperTitle = paper.metadata.title,
                                paperId = paper.id,
                                totalQuestions = result.totalQuestions,
                                score = result.exactScore,
                                correctCount = result.correctCount,
                                incorrectCount = result.incorrectCount + result.multipleMarkedCount,
                                unattemptedCount = result.unattemptedCount,
                                answers = answersSnapshot
                            )
                            val json = ExamJsonHelper.omrEvaluationToJson(payload)
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, json)
                                type = "application/json"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Share OMR Candidate Evaluation")
                            runCatching { context.startActivity(shareIntent) }
                                .onFailure {
                                    android.widget.Toast.makeText(
                                        context,
                                        "No app available to share this evaluation.",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                        },
                        modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF0284C7).copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Evaluation",
                            modifier = Modifier.size(15.dp),
                            tint = Color(0xFF0284C7)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share", fontSize = 11.5.sp, color = Color(0xFF0284C7), fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            val verifiedHeader = (result.headerResult ?: OmrVisionProcessor.OmrHeaderScanResult(
                                rollNumber = editableRollNumber,
                                bookletNumber = editableBookletNumber,
                                bookletCode = editableBookletCode
                            )).copy(
                                rollNumber = editableRollNumber,
                                bookletNumber = editableBookletNumber,
                                bookletCode = editableBookletCode
                            )
                            val verifiedResult = result.copy(headerResult = verifiedHeader)
                            onSubmit(verifiedResult)
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("omr_save_score_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.navyBanner,
                            contentColor = colors.navyBannerText
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save & Record Result", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownStatChip(
    label: String,
    count: Int,
    color: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                fontSize = 10.5.sp,
                color = color.copy(alpha = 0.9f)
            )
        }
    }
}

private fun formatOmrMarks(value: Double): String {
    val rounded = (value * 100.0).roundToInt() / 100.0
    return if (abs(rounded - rounded.roundToInt()) < 1e-6) {
        rounded.roundToInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", rounded)
            .trimEnd('0')
            .trimEnd('.')
    }
}

private fun formatSignedOmrMarks(value: Double): String {
    val rounded = (value * 100.0).roundToInt() / 100.0
    return when {
        abs(rounded) < 1e-6 -> "0"
        rounded > 0.0 -> "+${formatOmrMarks(rounded)}"
        else -> formatOmrMarks(rounded)
    }
}
