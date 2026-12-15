package com.mtgmanager.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardScanCandidate
import com.mtgmanager.core.model.CardScannerParser
import com.mtgmanager.core.model.CatalogCardDetail
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckSummary
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.PriceConverter
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.theme.MtgTheme
import com.mtgmanager.state.CardScannerState
import com.mtgmanager.state.ScannerTargetMode
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

@Composable
actual fun CardScannerOverlay(
    scannerState: CardScannerState,
    catalogCardCount: Long,
    binders: List<BinderSummary>,
    selectedBinderId: String?,
    decks: List<DeckSummary>,
    selectedDeckId: String?,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    eurToUsdRate: Double,
    onCandidateDetected: (CardScanCandidate) -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onTargetModeChange: (ScannerTargetMode) -> Unit,
    onSelectPrinting: (String) -> Unit,
    onClearMatch: () -> Unit,
    onAddToBinder: (binderId: String, finish: CardFinish) -> Unit,
    onAddToDeck: (deckId: String, board: DeckBoard) -> Unit,
    onDownloadCatalogClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        permissionRequested = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequested) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    var activeBinderId by remember(binders, selectedBinderId) {
        mutableStateOf(
            selectedBinderId?.takeIf { id -> binders.any { it.binder.id == id } }
                ?: binders.firstOrNull()?.binder?.id,
        )
    }
    var activeDeckId by remember(decks, selectedDeckId) {
        mutableStateOf(
            selectedDeckId?.takeIf { id -> decks.any { it.deck.id == id } }
                ?: decks.firstOrNull()?.deck?.id,
        )
    }
    var selectedFinish by remember { mutableStateOf(CardFinish.NONFOIL) }
    var selectedBoard by remember { mutableStateOf(DeckBoard.MAIN) }

    // Haptic confirmation when a card is newly recognized
    LaunchedEffect(scannerState.matchedCard?.scryfallId) {
        if (scannerState.matchedCard != null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when {
            catalogCardCount == 0L -> {
                EmptyCatalogScannerNotice(
                    onDownloadCatalogClick = {
                        onDismiss()
                        onDownloadCatalogClick()
                    },
                    onDismiss = onDismiss,
                )
            }

            !hasCameraPermission -> {
                CameraPermissionNotice(
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onDismiss = onDismiss,
                )
            }

            cameraError != null -> {
                CameraErrorNotice(
                    message = cameraError.orEmpty(),
                    onDismiss = onDismiss,
                )
            }

            else -> {
                // Live CameraX Preview + ML Kit OCR pipeline
                CameraXCardPreview(
                    isPaused = scannerState.isPaused,
                    torchEnabled = torchEnabled,
                    onCandidateDetected = onCandidateDetected,
                    onCameraError = { cameraError = it },
                )

                // Viewfinder framing overlay (63:88 MTG card guide)
                ScannerViewfinderOverlay(
                    hasMatch = scannerState.matchedCard != null,
                    isPaused = scannerState.isPaused,
                )

                // Top HUD bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = onDismiss,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.6f),
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Chiudi scanner")
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Black.copy(alpha = 0.6f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = null,
                                    tint = if (scannerState.matchedCard != null) MtgTheme.extendedColors.legalFg else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (scannerState.sessionAddedCount > 0) {
                                        "Scanner · ${scannerState.sessionAddedCount} aggiunte"
                                    } else {
                                        "Scanner MTG Offline"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(
                            onClick = { onTogglePause(!scannerState.isPaused) },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.6f),
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(
                                imageVector = if (scannerState.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                contentDescription = if (scannerState.isPaused) "Riprendi scansione" else "Metti in pausa",
                            )
                        }

                        FilledTonalIconButton(
                            onClick = { torchEnabled = !torchEnabled },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (torchEnabled) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.6f),
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                                contentDescription = "Torcia",
                            )
                        }
                    }
                }

                // Bottom Live Match & Quick-Add Sheet
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    // Instant added confirmation pill
                    scannerState.lastAddedLabel?.let { added ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MtgTheme.extendedColors.legalBg.copy(alpha = 0.95f),
                            border = BorderStroke(1.dp, MtgTheme.extendedColors.legalFg.copy(alpha = 0.7f)),
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = MtgTheme.extendedColors.legalFg,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = added,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    val matched = scannerState.matchedCard
                    if (matched == null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                Text(
                                    text = if (scannerState.isPaused) {
                                        "Scansione in pausa"
                                    } else {
                                        "Inquadra la carta nel riquadro (tocca per mettere a fuoco)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = scannerState.lastDetectedText?.let { "Lettura OCR: \"$it\"" }
                                        ?: "Allinea il titolo della carta nella fascia superiore evidenziata",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        ScannedCardResultSheet(
                            card = matched,
                            targetMode = scannerState.targetMode,
                            binders = binders,
                            activeBinderId = activeBinderId,
                            decks = decks,
                            activeDeckId = activeDeckId,
                            selectedFinish = selectedFinish,
                            selectedBoard = selectedBoard,
                            activeStore = activeStore,
                            priceMetric = priceMetric,
                            displayCurrency = displayCurrency,
                            eurToUsdRate = eurToUsdRate,
                            onTargetModeChange = onTargetModeChange,
                            onSelectBinder = { activeBinderId = it },
                            onSelectDeck = { activeDeckId = it },
                            onSelectFinish = { selectedFinish = it },
                            onSelectBoard = { selectedBoard = it },
                            onSelectPrinting = onSelectPrinting,
                            onClearMatch = onClearMatch,
                            onAddClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                when (scannerState.targetMode) {
                                    ScannerTargetMode.COLLECTION -> {
                                        activeBinderId?.let { onAddToBinder(it, selectedFinish) }
                                    }

                                    ScannerTargetMode.DECK -> {
                                        activeDeckId?.let { onAddToDeck(it, selectedBoard) }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraXCardPreview(
    isPaused: Boolean,
    torchEnabled: Boolean,
    onCandidateDetected: (CardScanCandidate) -> Unit,
    onCameraError: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestPaused by rememberUpdatedState(isPaused)
    val latestOnCandidate by rememberUpdatedState(onCandidateDetected)
    val latestOnError by rememberUpdatedState(onCameraError)

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val textRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val isProcessingFrame = remember { AtomicBoolean(false) }
    val lastAnalyzedAtMs = remember { AtomicLong(0L) }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(torchEnabled, boundCamera) {
        runCatching {
            if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                boundCamera?.cameraControl?.enableTorch(torchEnabled)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            runCatching {
                val provider = future.get()
                cameraProviderRef = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    analyzeCameraFrame(
                        imageProxy = imageProxy,
                        isPaused = latestPaused,
                        isProcessingFrame = isProcessingFrame,
                        lastAnalyzedAtMs = lastAnalyzedAtMs,
                        textRecognizer = textRecognizer,
                        onCandidate = { candidate ->
                            mainHandler.post { latestOnCandidate(candidate) }
                        },
                    )
                }

                provider.unbindAll()
                val camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis,
                )
                boundCamera = camera

                // Tap-to-focus on preview
                previewView.setOnTouchListener { view, event ->
                    if (event.action == MotionEvent.ACTION_UP) {
                        val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
                        val action = FocusMeteringAction.Builder(point).build()
                        camera.cameraControl.startFocusAndMetering(action)
                        view.performClick()
                    }
                    true
                }
            }.onFailure { err ->
                mainHandler.post {
                    latestOnError(err.message ?: "Impossibile avviare la fotocamera posteriore.")
                }
            }
        }
        future.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
            runCatching { textRecognizer.close() }
            runCatching { analysisExecutor.shutdown() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize(),
    )
}

@OptIn(ExperimentalGetImage::class)
private fun analyzeCameraFrame(
    imageProxy: ImageProxy,
    isPaused: Boolean,
    isProcessingFrame: AtomicBoolean,
    lastAnalyzedAtMs: AtomicLong,
    textRecognizer: com.google.mlkit.vision.text.TextRecognizer,
    onCandidate: (CardScanCandidate) -> Unit,
) {
    if (isPaused) {
        imageProxy.close()
        return
    }
    val now = SystemClock.elapsedRealtime()
    if (now - lastAnalyzedAtMs.get() < 380L) {
        imageProxy.close()
        return
    }
    if (!isProcessingFrame.compareAndSet(false, true)) {
        imageProxy.close()
        return
    }
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        isProcessingFrame.set(false)
        imageProxy.close()
        return
    }

    lastAnalyzedAtMs.set(now)
    val rotation = imageProxy.imageInfo.rotationDegrees
    val uprightWidth = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
    val uprightHeight = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height
    val inputImage = InputImage.fromMediaImage(mediaImage, rotation)

    textRecognizer.process(inputImage)
        .addOnSuccessListener { visionText ->
            val candidate = extractCardCandidateFromVisionText(
                visionText = visionText,
                imageWidth = uprightWidth,
                imageHeight = uprightHeight,
            )
            if (candidate.titleCandidates.isNotEmpty() || (candidate.setCodeHint != null && candidate.collectorNumberHint != null)) {
                onCandidate(candidate)
            }
        }
        .addOnCompleteListener {
            isProcessingFrame.set(false)
            imageProxy.close()
        }
}

private fun extractCardCandidateFromVisionText(
    visionText: Text,
    imageWidth: Int,
    imageHeight: Int,
): CardScanCandidate {
    if (imageWidth <= 0 || imageHeight <= 0) return CardScanCandidate(emptyList())

    // Focus on central card framing area (x: 8%..92%, y: 8%..76% in portrait)
    val leftBound = imageWidth * 0.08f
    val rightBound = imageWidth * 0.92f
    val topBound = imageHeight * 0.08f
    val bottomBound = imageHeight * 0.78f
    val frameHeight = bottomBound - topBound

    data class PositionedLine(val text: String, val centerY: Float, val height: Float)

    val framedLines = mutableListOf<PositionedLine>()
    val allUpperLines = mutableListOf<PositionedLine>()

    for (block in visionText.textBlocks) {
        for (line in block.lines) {
            val box = line.boundingBox ?: continue
            val cx = box.exactCenterX()
            val cy = box.exactCenterY()
            val pos = PositionedLine(line.text, cy, box.height().toFloat())
            if (cy <= imageHeight * 0.65f) {
                allUpperLines += pos
            }
            if (cx in leftBound..rightBound && cy in topBound..bottomBound) {
                framedLines += pos
            }
        }
    }

    val sortedFramed = framedLines.sortedBy { it.centerY }
    val titleZoneMaxY = topBound + (frameHeight * 0.30f)
    val bottomZoneMinY = topBound + (frameHeight * 0.72f)

    val topTitleLines = sortedFramed
        .filter { it.centerY <= titleZoneMaxY }
        .map { it.text }
        .ifEmpty {
            // Fallback: topmost 4 lines in the upper half of the frame
            sortedFramed.take(4).map { it.text }
                .ifEmpty { allUpperLines.sortedBy { it.centerY }.take(4).map { it.text } }
        }

    val bottomCollectorLines = sortedFramed
        .filter { it.centerY >= bottomZoneMinY }
        .map { it.text }

    return CardScannerParser.extractCandidates(
        topLines = topTitleLines,
        bottomLines = bottomCollectorLines,
    )
}

@Composable
private fun ScannerViewfinderOverlay(
    hasMatch: Boolean,
    isPaused: Boolean,
) {
    val frameAccent = when {
        isPaused -> MaterialTheme.colorScheme.secondary
        hasMatch -> MtgTheme.extendedColors.legalFg
        else -> MaterialTheme.colorScheme.primary
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            // Compute 63:88 MTG card frame centered in the upper-middle area (above the bottom result sheet)
            val maxFrameWidth = size.width * 0.76f
            val maxFrameHeight = size.height * 0.52f
            val cardRatio = 63f / 88f
            val frameWidth = minOf(maxFrameWidth, maxFrameHeight * cardRatio)
            val frameHeight = frameWidth / cardRatio

            val left = (size.width - frameWidth) / 2f
            val top = (size.height * 0.13f).coerceAtLeast(110f)
            val cardRect = Rect(left, top, left + frameWidth, top + frameHeight)
            val corner = 24f

            // Dim outside scrim
            drawRect(color = Color.Black.copy(alpha = 0.56f))

            // Punch transparent hole for the card
            drawRoundRect(
                color = Color.Transparent,
                topLeft = cardRect.topLeft,
                size = cardRect.size,
                cornerRadius = CornerRadius(corner, corner),
                blendMode = BlendMode.Clear,
            )

            // Subtle title-zone highlight band at the top ~16% of the card
            drawRoundRect(
                color = frameAccent.copy(alpha = 0.16f),
                topLeft = Offset(cardRect.left + 10f, cardRect.top + 10f),
                size = Size(cardRect.width - 20f, cardRect.height * 0.15f),
                cornerRadius = CornerRadius(12f, 12f),
            )

            // Subtle outline around full card
            drawRoundRect(
                color = frameAccent.copy(alpha = 0.45f),
                topLeft = cardRect.topLeft,
                size = cardRect.size,
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = 2.dp.toPx()),
            )

            // Crisp corner brackets
            val bracketLen = 34.dp.toPx()
            val stroke = 4.dp.toPx()
            // Top-left
            drawLine(frameAccent, Offset(cardRect.left, cardRect.top + bracketLen), Offset(cardRect.left, cardRect.top), stroke, StrokeCap.Round)
            drawLine(frameAccent, Offset(cardRect.left, cardRect.top), Offset(cardRect.left + bracketLen, cardRect.top), stroke, StrokeCap.Round)
            // Top-right
            drawLine(frameAccent, Offset(cardRect.right - bracketLen, cardRect.top), Offset(cardRect.right, cardRect.top), stroke, StrokeCap.Round)
            drawLine(frameAccent, Offset(cardRect.right, cardRect.top), Offset(cardRect.right, cardRect.top + bracketLen), stroke, StrokeCap.Round)
            // Bottom-left
            drawLine(frameAccent, Offset(cardRect.left, cardRect.bottom - bracketLen), Offset(cardRect.left, cardRect.bottom), stroke, StrokeCap.Round)
            drawLine(frameAccent, Offset(cardRect.left, cardRect.bottom), Offset(cardRect.left + bracketLen, cardRect.bottom), stroke, StrokeCap.Round)
            // Bottom-right
            drawLine(frameAccent, Offset(cardRect.right - bracketLen, cardRect.bottom), Offset(cardRect.right, cardRect.bottom), stroke, StrokeCap.Round)
            drawLine(frameAccent, Offset(cardRect.right, cardRect.bottom), Offset(cardRect.right, cardRect.bottom - bracketLen), stroke, StrokeCap.Round)
        }
    }
}

@Composable
private fun ScannedCardResultSheet(
    card: CatalogCardDetail,
    targetMode: ScannerTargetMode,
    binders: List<BinderSummary>,
    activeBinderId: String?,
    decks: List<DeckSummary>,
    activeDeckId: String?,
    selectedFinish: CardFinish,
    selectedBoard: DeckBoard,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    eurToUsdRate: Double,
    onTargetModeChange: (ScannerTargetMode) -> Unit,
    onSelectBinder: (String) -> Unit,
    onSelectDeck: (String) -> Unit,
    onSelectFinish: (CardFinish) -> Unit,
    onSelectBoard: (DeckBoard) -> Unit,
    onSelectPrinting: (String) -> Unit,
    onClearMatch: () -> Unit,
    onAddClick: () -> Unit,
) {
    var showPrintingsMenu by remember { mutableStateOf(false) }
    var showTargetMenu by remember { mutableStateOf(false) }

    val effectiveFinish = if (targetMode == ScannerTargetMode.COLLECTION) selectedFinish else CardFinish.NONFOIL
    val matchingPrice = card.prices.firstOrNull { it.provider == activeStore && it.finish == effectiveFinish }
        ?: card.prices.firstOrNull { it.provider == activeStore && it.finish == CardFinish.NONFOIL }
    val rawAmount = matchingPrice?.let {
        when (priceMetric) {
            PriceMetric.TREND -> it.pricePrimary ?: it.priceAvg ?: it.priceLow
            PriceMetric.LOW -> it.priceLow ?: it.pricePrimary
            PriceMetric.AVG -> it.priceAvg ?: it.pricePrimary
        }
    }
    val converted = PriceConverter.convert(
        amount = rawAmount,
        fromCurrency = matchingPrice?.currency ?: activeStore.nativeCurrency,
        toCurrency = if (activeStore == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency,
        eurToUsdRate = eurToUsdRate,
    )

    val canAdd = when (targetMode) {
        ScannerTargetMode.COLLECTION -> activeBinderId != null
        ScannerTargetMode.DECK -> activeDeckId != null
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MtgTheme.extendedColors.legalFg.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            // Card summary row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CardThumbnail(
                    imageUrl = card.imageUriNormal ?: card.faces.firstOrNull()?.imageUriNormal,
                    contentDescription = card.name,
                    cornerRadius = 8.dp,
                    modifier = Modifier.width(56.dp),
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = card.typeLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // Set/Printing selector pill
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable(enabled = card.reprints.size > 1) {
                                showPrintingsMenu = true
                            },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "${card.setCode} #${card.collectorNumber} · ${card.setName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (card.reprints.size > 1) {
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDropDown,
                                        contentDescription = "Cambia edizione",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = showPrintingsMenu,
                            onDismissRequest = { showPrintingsMenu = false },
                        ) {
                            card.reprints.take(25).forEach { reprint ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${reprint.setCode} #${reprint.collectorNumber} — ${reprint.setName} (${MoneyFormatter.format(reprint.primaryPrice, reprint.priceCurrency)})",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    onClick = {
                                        showPrintingsMenu = false
                                        onSelectPrinting(reprint.scryfallId)
                                    },
                                )
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = MoneyFormatter.format(converted.amount, converted.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = activeStore.shortCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Target selector row: Collezione vs Mazzo + Binder/Deck dropdown + Finish/Board chip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                FilterChip(
                    selected = targetMode == ScannerTargetMode.COLLECTION,
                    onClick = { onTargetModeChange(ScannerTargetMode.COLLECTION) },
                    label = { Text("Collezione") },
                )
                FilterChip(
                    selected = targetMode == ScannerTargetMode.DECK,
                    onClick = { onTargetModeChange(ScannerTargetMode.DECK) },
                    enabled = decks.isNotEmpty(),
                    label = { Text("Mazzo") },
                )

                // Target Binder / Deck picker dropdown
                Box {
                    val targetLabel = when (targetMode) {
                        ScannerTargetMode.COLLECTION -> binders.firstOrNull { it.binder.id == activeBinderId }?.binder?.name ?: "Nessun binder"
                        ScannerTargetMode.DECK -> decks.firstOrNull { it.deck.id == activeDeckId }?.deck?.name ?: "Nessun mazzo"
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { showTargetMenu = true },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = targetLabel,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = showTargetMenu,
                        onDismissRequest = { showTargetMenu = false },
                    ) {
                        if (targetMode == ScannerTargetMode.COLLECTION) {
                            binders.forEach { b ->
                                DropdownMenuItem(
                                    text = { Text(b.binder.name) },
                                    onClick = {
                                        showTargetMenu = false
                                        onSelectBinder(b.binder.id)
                                    },
                                )
                            }
                        } else {
                            decks.forEach { d ->
                                DropdownMenuItem(
                                    text = { Text("${d.deck.name} (${d.deck.format.displayName})") },
                                    onClick = {
                                        showTargetMenu = false
                                        onSelectDeck(d.deck.id)
                                    },
                                )
                            }
                        }
                    }
                }

                // Finish toggle (Collection) or Board toggle (Deck)
                if (targetMode == ScannerTargetMode.COLLECTION) {
                    FilterChip(
                        selected = selectedFinish == CardFinish.FOIL,
                        onClick = {
                            onSelectFinish(if (selectedFinish == CardFinish.FOIL) CardFinish.NONFOIL else CardFinish.FOIL)
                        },
                        label = { Text(if (selectedFinish == CardFinish.FOIL) "Foil" else "Normal") },
                    )
                } else {
                    FilterChip(
                        selected = selectedBoard != DeckBoard.MAIN,
                        onClick = {
                            val next = when (selectedBoard) {
                                DeckBoard.MAIN -> DeckBoard.SIDEBOARD
                                DeckBoard.SIDEBOARD -> DeckBoard.COMMANDER
                                DeckBoard.COMMANDER -> DeckBoard.MAYBEBOARD
                                DeckBoard.MAYBEBOARD, DeckBoard.COMPANION -> DeckBoard.MAIN
                            }
                            onSelectBoard(next)
                        },
                        label = { Text(selectedBoard.labelIt) },
                    )
                }
            }

            // Action buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onClearMatch,
                    modifier = Modifier.weight(0.42f),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Prossima")
                }

                Button(
                    onClick = onAddClick,
                    enabled = canAdd,
                    modifier = Modifier.weight(0.58f),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+1 Aggiungi")
                }
            }
        }
    }
}

@Composable
private fun EmptyCatalogScannerNotice(
    onDownloadCatalogClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = "Scarica prima il catalogo offline",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Lo scanner riconosce le carte istantaneamente offline confrontandole con il database locale. Avvia il download del catalogo Scryfall per iniziare.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss) { Text("Annulla") }
                    Button(onClick = onDownloadCatalogClick) { Text("Scarica Catalogo") }
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionNotice(
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = "Permesso Fotocamera Richiesto",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Concedi l'accesso alla fotocamera per inquadrare e riconoscere automaticamente le tue carte Magic offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss) { Text("Chiudi") }
                    Button(onClick = onRequestPermission) { Text("Consenti Fotocamera") }
                }
            }
        }
    }
}

@Composable
private fun CameraErrorNotice(
    message: String,
    onDismiss: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Text("Fotocamera non disponibile", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onDismiss) { Text("Chiudi") }
            }
        }
    }
}
