package com.mtgmanager.screens

import com.mtgmanager.core.model.tr
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.mtgmanager.core.model.SetRecord
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.theme.MtgTheme
import com.mtgmanager.state.CardScannerState
import com.mtgmanager.state.ScannedSessionItem
import com.mtgmanager.state.ScannerTargetMode
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

private const val SCANNER_IDLE_TIMEOUT_MS = 45_000L

private data class BackCameraLensOption(
    val cameraId: String,
    val label: String,
    val focalLength: Float,
)

@Composable
actual fun CardScannerOverlay(
    scannerState: CardScannerState,
    catalogCardCount: Long,
    availableSets: List<SetRecord>,
    binders: List<BinderSummary>,
    selectedBinderId: String?,
    decks: List<DeckSummary>,
    selectedDeckId: String?,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    eurToUsdRate: Double,
    onCandidateDetected: (CardScanCandidate) -> Unit,
    onFrameEmpty: () -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onSetReviewOpen: (Boolean) -> Unit,
    onTargetModeChange: (ScannerTargetMode) -> Unit,
    onDefaultFinishChange: (CardFinish) -> Unit,
    onDefaultBoardChange: (DeckBoard) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleLockedSet: (String) -> Unit,
    onClearLockedSets: () -> Unit,
    onRescanLockedCard: () -> Unit,
    onSelectMatchedPrinting: (String) -> Unit,
    onClearMatch: () -> Unit,
    onStageMatchedCard: (finish: CardFinish, board: DeckBoard) -> Unit,
    onToggleStagedSelected: (itemId: String) -> Unit,
    onSelectAllStaged: (Boolean) -> Unit,
    onBulkUpdateStagedFinish: (CardFinish) -> Unit,
    onBulkUpdateStagedBoard: (DeckBoard) -> Unit,
    onAdjustStagedQuantity: (itemId: String, delta: Int) -> Unit,
    onRemoveStagedItem: (itemId: String) -> Unit,
    onToggleStagedFinish: (itemId: String) -> Unit,
    onCycleStagedBoard: (itemId: String) -> Unit,
    onChangeStagedPrinting: (itemId: String, scryfallId: String) -> Unit,
    onCommitToBinder: (binderId: String) -> Unit,
    onCommitToDeck: (deckId: String) -> Unit,
    onKeepInMemoryAndClose: () -> Unit,
    onDiscardSessionAndClose: () -> Unit,
    onDownloadCatalogClick: () -> Unit,
) {
    BackHandler {
        when {
            scannerState.isReviewOpen -> onSetReviewOpen(false)
            scannerState.stagedItems.isNotEmpty() -> onSetReviewOpen(true)
            else -> onKeepInMemoryAndClose()
        }
    }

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

    // Non-interrupting media-stream tone generator for value-tiered scan feedback
    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 62) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { toneGenerator?.release() } }
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var availableLenses by remember { mutableStateOf<List<BackCameraLensOption>>(emptyList()) }
    var selectedLensIndex by remember { mutableIntStateOf(0) }
    var currentZoomRatio by remember { mutableFloatStateOf(1f) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var focusTriggerId by remember { mutableIntStateOf(0) }
    var showSetLockDialog by remember { mutableStateOf(false) }
    var autoPausedForInactivity by remember { mutableStateOf(false) }
    var lastActivityAtMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    fun markScannerActivity() {
        lastActivityAtMs = SystemClock.elapsedRealtime()
        if (autoPausedForInactivity) {
            autoPausedForInactivity = false
        }
    }

    // 45-second inactivity auto-pause timer to save battery & prevent heat
    LaunchedEffect(scannerState.isPaused, scannerState.isReviewOpen, hasCameraPermission, catalogCardCount) {
        if (scannerState.isPaused || scannerState.isReviewOpen || !hasCameraPermission || catalogCardCount == 0L) return@LaunchedEffect
        while (true) {
            delay(3000L)
            val elapsed = SystemClock.elapsedRealtime() - lastActivityAtMs
            if (elapsed >= SCANNER_IDLE_TIMEOUT_MS) {
                autoPausedForInactivity = true
                onTogglePause(true)
                break
            }
        }
    }

    val nonDeckBinders = remember(binders) { binders.filter { !it.binder.isDeckBinder } }
    var activeBinderId by remember(nonDeckBinders, selectedBinderId) {
        mutableStateOf(
            selectedBinderId?.takeIf { id -> nonDeckBinders.any { it.binder.id == id } }
                ?: nonDeckBinders.firstOrNull()?.binder?.id
                ?: binders.firstOrNull()?.binder?.id,
        )
    }
    var activeDeckId by remember(decks, selectedDeckId) {
        mutableStateOf(
            selectedDeckId?.takeIf { id -> decks.any { it.deck.id == id } }
                ?: decks.firstOrNull()?.deck?.id,
        )
    }

    var visibleScannerToast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(scannerState.lastAddedLabel, scannerState.totalStagedCards) {
        val label = scannerState.lastAddedLabel
        visibleScannerToast = label
        if (label != null) {
            markScannerActivity()
            delay(2200L)
            if (visibleScannerToast == label) {
                visibleScannerToast = null
            }
        }
    }

    // Haptic + optional value-tiered media-stream audio chime whenever a card is staged
    var previousStagedTotal by remember { mutableIntStateOf(scannerState.totalStagedCards) }
    LaunchedEffect(scannerState.totalStagedCards) {
        if (scannerState.totalStagedCards > previousStagedTotal) {
            markScannerActivity()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (scannerState.soundEnabled) {
                val matched = scannerState.matchedCard
                val unitPrice = matched?.let { card ->
                    computeCardPrice(
                        card = card,
                        finish = scannerState.defaultFinish,
                        activeStore = activeStore,
                        priceMetric = priceMetric,
                        displayCurrency = displayCurrency,
                        eurToUsdRate = eurToUsdRate,
                    ).first ?: 0.0
                } ?: 0.0
                val tone = when {
                    unitPrice >= 10.0 -> ToneGenerator.TONE_PROP_ACK
                    unitPrice >= 2.0 -> ToneGenerator.TONE_PROP_BEEP2
                    else -> ToneGenerator.TONE_PROP_BEEP
                }
                val durationMs = if (unitPrice >= 10.0) 150 else 80
                runCatching { toneGenerator?.startTone(tone, durationMs) }
            }
        }
        previousStagedTotal = scannerState.totalStagedCards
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
                        onKeepInMemoryAndClose()
                        onDownloadCatalogClick()
                    },
                    onDismiss = onKeepInMemoryAndClose,
                )
            }

            !hasCameraPermission -> {
                CameraPermissionNotice(
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onDismiss = onKeepInMemoryAndClose,
                )
            }

            cameraError != null -> {
                CameraErrorNotice(
                    message = cameraError.orEmpty(),
                    onDismiss = onKeepInMemoryAndClose,
                )
            }

            else -> {
                val activeLensCameraId = availableLenses.getOrNull(selectedLensIndex)?.cameraId

                // Live CameraX Preview + ML Kit OCR pipeline (PERFORMANCE surface, 720p selector, pinch zoom, tap/double-tap gestures)
                CameraXCardPreview(
                    isPaused = scannerState.isPaused || scannerState.isReviewOpen,
                    torchEnabled = torchEnabled && !scannerState.isReviewOpen && !scannerState.isPaused,
                    preferredCameraId = activeLensCameraId,
                    isCardLockedInFrame = scannerState.isCardLockedInFrame,
                    onAvailableLensesChanged = { lenses ->
                        if (lenses != availableLenses) {
                            availableLenses = lenses
                            if (selectedLensIndex >= lenses.size) selectedLensIndex = 0
                        }
                    },
                    onZoomRatioChanged = { ratio ->
                        currentZoomRatio = ratio
                        markScannerActivity()
                    },
                    onFocusTriggered = { offset ->
                        focusTapOffset = offset
                        focusTriggerId++
                        markScannerActivity()
                    },
                    onSingleTapWhileLocked = {
                        markScannerActivity()
                        onRescanLockedCard()
                    },
                    onCandidateDetected = { cand ->
                        markScannerActivity()
                        onCandidateDetected(cand)
                    },
                    onFrameEmpty = onFrameEmpty,
                    onCameraError = { cameraError = it },
                )

                // Viewfinder framing overlay + animated focus reticle
                ScannerViewfinderOverlay(
                    hasMatch = scannerState.isCardLockedInFrame,
                    isPaused = scannerState.isPaused,
                    focusTapOffset = focusTapOffset,
                    focusTriggerId = focusTriggerId,
                )

                // Top HUD bar (Clean ManaBox-style controls)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    if (scannerState.stagedItems.isNotEmpty()) {
                                        onSetReviewOpen(true)
                                    } else {
                                        onKeepInMemoryAndClose()
                                    }
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = Color.Black.copy(alpha = 0.65f),
                                    contentColor = Color.White,
                                ),
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = t("Chiudi o rivedi sessione", "Close or review session"))
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (scannerState.totalStagedCards > 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Black.copy(alpha = 0.65f)
                                },
                                contentColor = if (scannerState.totalStagedCards > 0) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    Color.White
                                },
                                modifier = Modifier.clickable { onSetReviewOpen(true) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.FactCheck,
                                        contentDescription = t("Apri coda scansione", "Open scan queue"),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = t("Coda (${scannerState.totalStagedCards})", "Queue (${scannerState.totalStagedCards})"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            // Lens switcher (only shown if multiple back lenses exist, avoids blurry macro lens)
                            if (availableLenses.size > 1) {
                                val currentLens = availableLenses.getOrNull(selectedLensIndex)
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color.Black.copy(alpha = 0.65f),
                                    contentColor = Color.White,
                                    modifier = Modifier.clickable {
                                        markScannerActivity()
                                        selectedLensIndex = (selectedLensIndex + 1) % availableLenses.size
                                    },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    ) {
                                        Icon(Icons.Outlined.Cameraswitch, contentDescription = t("Cambia lente", "Switch lens"), modifier = Modifier.size(16.dp))
                                        Text(
                                            text = currentLens?.label ?: "1x",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    markScannerActivity()
                                    onToggleSound(!scannerState.soundEnabled)
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = Color.Black.copy(alpha = 0.65f),
                                    contentColor = if (scannerState.soundEnabled) Color.White else Color.White.copy(alpha = 0.45f),
                                ),
                            ) {
                                Icon(
                                    imageVector = if (scannerState.soundEnabled) {
                                        Icons.AutoMirrored.Outlined.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Outlined.VolumeOff
                                    },
                                    contentDescription = t("Suono scansione", "Scan sound"),
                                )
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    markScannerActivity()
                                    onTogglePause(!scannerState.isPaused)
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = Color.Black.copy(alpha = 0.65f),
                                    contentColor = Color.White,
                                ),
                            ) {
                                Icon(
                                    imageVector = if (scannerState.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                    contentDescription = if (scannerState.isPaused) t("Riprendi scansione", "Resume scanning") else t("Metti in pausa", "Pause"),
                                )
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    markScannerActivity()
                                    torchEnabled = !torchEnabled
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (torchEnabled) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.65f),
                                    contentColor = Color.White,
                                ),
                            ) {
                                Icon(
                                    imageVector = if (torchEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                                    contentDescription = t("Torcia", "Flashlight"),
                                )
                            }
                        }
                    }

                    // Second slim HUD strip: Set Locking pill + live Zoom badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val lockedSets = scannerState.lockedSetCodes
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (lockedSets.isNotEmpty()) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
                            } else {
                                Color.Black.copy(alpha = 0.58f)
                            },
                            contentColor = if (lockedSets.isNotEmpty()) MaterialTheme.colorScheme.onPrimary else Color.White,
                            modifier = Modifier.clickable {
                                markScannerActivity()
                                showSetLockDialog = true
                            },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = if (lockedSets.isNotEmpty()) Icons.Outlined.Lock else Icons.Outlined.FilterList,
                                    contentDescription = t("Blocca espansione", "Lock expansion"),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (lockedSets.isEmpty()) {
                                        t("Blocca Set", "Lock Set")
                                    } else {
                                        t("Set: ${lockedSets.sorted().joinToString(", ")}", "Set: ${lockedSets.sorted().joinToString(", ")}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        if (currentZoomRatio > 1.05f) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.Black.copy(alpha = 0.65f),
                                contentColor = Color.White,
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1fx", currentZoomRatio),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                // Inactivity Auto-Pause overlay (1-tap resume)
                if (autoPausedForInactivity && scannerState.isPaused && !scannerState.isReviewOpen) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable {
                                markScannerActivity()
                                onTogglePause(false)
                            },
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = t("Fotocamera in pausa", "Camera paused"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = t("Tocca ovunque per riprendere la scansione", "Tap anywhere to resume scanning"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Bottom Live Match & Queue-Staging Sheet
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    // Instant staged confirmation pill (auto-hides after 2.5s)
                    visibleScannerToast?.let { added ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MtgTheme.extendedColors.legalBg.copy(alpha = 0.96f),
                            contentColor = Color.White,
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
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                Text(
                                    text = if (scannerState.isPaused) {
                                        t("Scansione in pausa", "Scanning paused")
                                    } else {
                                        t("Inquadra la carta · doppio tap per fuoco · pizzica per zoom", "Frame the card · double-tap to focus · pinch to zoom")
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = scannerState.lastDetectedText?.let { t("Lettura OCR: \"$it\"", "OCR reading: \"$it\"") }
                                        ?: t("Allinea il titolo della carta nella fascia superiore evidenziata", "Align the card title inside the highlighted top band"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                if (scannerState.totalStagedCards > 0) {
                                    FilledTonalButton(
                                        onClick = { onSetReviewOpen(true) },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(t("Rivedi e carica ${scannerState.totalStagedCards} carte in coda", "Review and add ${scannerState.totalStagedCards} queued cards"))
                                    }
                                }
                            }
                        }
                    } else {
                        val alreadyInQueueCount = scannerState.stagedItems
                            .filter { it.card.scryfallId == matched.scryfallId }
                            .sumOf { it.quantity }

                        LiveMatchStageCard(
                            card = matched,
                            ownedInCollectionCount = scannerState.matchedCardOwnedCount,
                            isCardLockedInFrame = scannerState.isCardLockedInFrame,
                            lastDetectedText = scannerState.lastDetectedText,
                            targetMode = scannerState.targetMode,
                            defaultFinish = scannerState.defaultFinish,
                            defaultBoard = scannerState.defaultBoard,
                            alreadyInQueueCount = alreadyInQueueCount,
                            totalStagedCards = scannerState.totalStagedCards,
                            activeStore = activeStore,
                            priceMetric = priceMetric,
                            displayCurrency = displayCurrency,
                            eurToUsdRate = eurToUsdRate,
                            onToggleFinish = {
                                markScannerActivity()
                                val next = if (scannerState.defaultFinish == CardFinish.FOIL) CardFinish.NONFOIL else CardFinish.FOIL
                                onDefaultFinishChange(next)
                            },
                            onCycleBoard = {
                                markScannerActivity()
                                val next = when (scannerState.defaultBoard) {
                                    DeckBoard.MAIN -> DeckBoard.SIDEBOARD
                                    DeckBoard.SIDEBOARD -> DeckBoard.COMMANDER
                                    DeckBoard.COMMANDER -> DeckBoard.MAYBEBOARD
                                    DeckBoard.MAYBEBOARD, DeckBoard.COMPANION -> DeckBoard.MAIN
                                }
                                onDefaultBoardChange(next)
                            },
                            onSelectPrinting = { id ->
                                markScannerActivity()
                                onSelectMatchedPrinting(id)
                            },
                            onStageClick = {
                                markScannerActivity()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStageMatchedCard(scannerState.defaultFinish, scannerState.defaultBoard)
                            },
                            onOpenReview = { onSetReviewOpen(true) },
                        )
                    }
                }

                // Set Locking picker dialog
                if (showSetLockDialog) {
                    ScannerSetLockDialog(
                        availableSets = availableSets,
                        lockedSetCodes = scannerState.lockedSetCodes,
                        onToggleSet = onToggleLockedSet,
                        onClearAll = onClearLockedSets,
                        onDismiss = { showSetLockDialog = false },
                    )
                }

                // Dedicated Full-Screen Manual Review & Commit Menu
                if (scannerState.isReviewOpen) {
                    ScannerSessionReviewMenu(
                        scannerState = scannerState,
                        binders = nonDeckBinders.ifEmpty { binders },
                        activeBinderId = activeBinderId,
                        decks = decks,
                        activeDeckId = activeDeckId,
                        activeStore = activeStore,
                        priceMetric = priceMetric,
                        displayCurrency = displayCurrency,
                        eurToUsdRate = eurToUsdRate,
                        onBackToCamera = {
                            markScannerActivity()
                            onSetReviewOpen(false)
                        },
                        onTargetModeChange = onTargetModeChange,
                        onSelectBinder = { activeBinderId = it },
                        onSelectDeck = { activeDeckId = it },
                        onToggleSelected = onToggleStagedSelected,
                        onSelectAll = onSelectAllStaged,
                        onBulkUpdateFinish = onBulkUpdateStagedFinish,
                        onBulkUpdateBoard = onBulkUpdateStagedBoard,
                        onAdjustQuantity = onAdjustStagedQuantity,
                        onRemoveItem = onRemoveStagedItem,
                        onToggleFinish = onToggleStagedFinish,
                        onCycleBoard = onCycleStagedBoard,
                        onChangePrinting = onChangeStagedPrinting,
                        onCommitClick = {
                            when (scannerState.targetMode) {
                                ScannerTargetMode.COLLECTION -> activeBinderId?.let(onCommitToBinder)
                                ScannerTargetMode.DECK -> activeDeckId?.let(onCommitToDeck)
                            }
                        },
                        onKeepInMemory = onKeepInMemoryAndClose,
                        onDiscardSession = onDiscardSessionAndClose,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveMatchStageCard(
    card: CatalogCardDetail,
    ownedInCollectionCount: Int,
    isCardLockedInFrame: Boolean,
    lastDetectedText: String?,
    targetMode: ScannerTargetMode,
    defaultFinish: CardFinish,
    defaultBoard: DeckBoard,
    alreadyInQueueCount: Int,
    totalStagedCards: Int,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    eurToUsdRate: Double,
    onToggleFinish: () -> Unit,
    onCycleBoard: () -> Unit,
    onSelectPrinting: (String) -> Unit,
    onStageClick: () -> Unit,
    onOpenReview: () -> Unit,
) {
    var showPrintingsMenu by remember { mutableStateOf(false) }
    val (priceAmount, priceCurrency) = computeCardPrice(
        card = card,
        finish = if (targetMode == ScannerTargetMode.COLLECTION) defaultFinish else CardFinish.NONFOIL,
        activeStore = activeStore,
        priceMetric = priceMetric,
        displayCurrency = displayCurrency,
        eurToUsdRate = eurToUsdRate,
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MtgTheme.extendedColors.legalFg.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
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
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = t("Cambia edizione", "Change printing"), modifier = Modifier.size(16.dp))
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

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = MoneyFormatter.format(priceAmount, priceCurrency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = activeStore.shortCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // Live ManaBox ownership badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (ownedInCollectionCount > 0) {
                            MtgTheme.extendedColors.legalBg
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ) {
                        Text(
                            text = if (ownedInCollectionCount > 0) t("In coll: ${ownedInCollectionCount}x", "Owned: ${ownedInCollectionCount}x") else t("Nuova", "New"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ownedInCollectionCount > 0) {
                                MtgTheme.extendedColors.legalFg
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (targetMode == ScannerTargetMode.COLLECTION) {
                    FilterChip(
                        selected = defaultFinish == CardFinish.FOIL,
                        onClick = onToggleFinish,
                        label = { Text(if (defaultFinish == CardFinish.FOIL) "Foil" else "Normal") },
                    )
                } else {
                    FilterChip(
                        selected = defaultBoard != DeckBoard.MAIN,
                        onClick = onCycleBoard,
                        label = { Text(defaultBoard.localizedLabel(currentAppLanguage())) },
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (totalStagedCards > 0) {
                    TextButton(onClick = onOpenReview) {
                        Icon(Icons.AutoMirrored.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(t("Rivedi ($totalStagedCards)", "Review ($totalStagedCards)"))
                    }
                }
            }

            // Continuous scanning status + quick actions
            Text(
                text = if (isCardLockedInFrame) {
                    t("✓ In coda · tocca lo schermo per +1 copia o inquadra la prossima", "✓ Queued · tap screen for +1 copy or frame next card")
                } else if (!lastDetectedText.isNullOrBlank()) {
                    t("Lettura OCR: \"$lastDetectedText\"…", "OCR reading: \"$lastDetectedText\"…")
                } else {
                    t("Pronto · inquadra la prossima carta", "Ready · frame the next card")
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isCardLockedInFrame) MtgTheme.extendedColors.legalFg else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onStageClick,
                    modifier = Modifier.weight(0.46f),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (alreadyInQueueCount > 0) t("+1 copia (x$alreadyInQueueCount)", "+1 copy (x$alreadyInQueueCount)") else t("+1 in coda", "+1 to queue"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = onOpenReview,
                    modifier = Modifier.weight(0.54f),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t("Rivedi coda ($totalStagedCards)", "Review queue ($totalStagedCards)"))
                }
            }
        }
    }
}

@Composable
private fun ScannerSessionReviewMenu(
    scannerState: CardScannerState,
    binders: List<BinderSummary>,
    activeBinderId: String?,
    decks: List<DeckSummary>,
    activeDeckId: String?,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    eurToUsdRate: Double,
    onBackToCamera: () -> Unit,
    onTargetModeChange: (ScannerTargetMode) -> Unit,
    onSelectBinder: (String) -> Unit,
    onSelectDeck: (String) -> Unit,
    onToggleSelected: (itemId: String) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onBulkUpdateFinish: (CardFinish) -> Unit,
    onBulkUpdateBoard: (DeckBoard) -> Unit,
    onAdjustQuantity: (itemId: String, delta: Int) -> Unit,
    onRemoveItem: (itemId: String) -> Unit,
    onToggleFinish: (itemId: String) -> Unit,
    onCycleBoard: (itemId: String) -> Unit,
    onChangePrinting: (itemId: String, scryfallId: String) -> Unit,
    onCommitClick: () -> Unit,
    onKeepInMemory: () -> Unit,
    onDiscardSession: () -> Unit,
) {
    var showTargetMenu by remember { mutableStateOf(false) }

    val selectedCount = scannerState.selectedStagedCardsCount
    val currency = if (activeStore == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
    val estimatedTotal = remember(scannerState.stagedItems, scannerState.targetMode, activeStore, priceMetric, displayCurrency, eurToUsdRate) {
        scannerState.stagedItems.filter { it.isSelected }.sumOf { item ->
            val finish = if (scannerState.targetMode == ScannerTargetMode.COLLECTION) item.finish else CardFinish.NONFOIL
            val (amt, _) = computeCardPrice(item.card, finish, activeStore, priceMetric, displayCurrency, eurToUsdRate)
            (amt ?: 0.0) * item.quantity
        }
    }

    val targetLabel = when (scannerState.targetMode) {
        ScannerTargetMode.COLLECTION -> binders.firstOrNull { it.binder.id == activeBinderId }?.binder?.name ?: t("Raccoglitore", "Binder")
        ScannerTargetMode.DECK -> decks.firstOrNull { it.deck.id == activeDeckId }?.deck?.name ?: t("Mazzo", "Deck")
    }
    val canCommit = selectedCount > 0 && !scannerState.isCommitting && when (scannerState.targetMode) {
        ScannerTargetMode.COLLECTION -> activeBinderId != null
        ScannerTargetMode.DECK -> activeDeckId != null
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("Sessione di Scansione", "Scan Session"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = t("${scannerState.totalStagedCards} carte in coda · ${selectedCount} selezionate · ${MoneyFormatter.format(estimatedTotal, currency)}", "${scannerState.totalStagedCards} queued cards · ${selectedCount} selected · ${MoneyFormatter.format(estimatedTotal, currency)}"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(onClick = onBackToCamera) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t("Scansiona", "Scan"))
                }
            }

            // Target destination bar (pre-filled from where scanner was opened)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(
                    text = t("Destinazione:", "Destination:"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilterChip(
                    selected = scannerState.targetMode == ScannerTargetMode.COLLECTION,
                    onClick = { onTargetModeChange(ScannerTargetMode.COLLECTION) },
                    label = { Text(t("Raccoglitore", "Binder")) },
                )
                FilterChip(
                    selected = scannerState.targetMode == ScannerTargetMode.DECK,
                    onClick = { onTargetModeChange(ScannerTargetMode.DECK) },
                    enabled = decks.isNotEmpty(),
                    label = { Text(t("Mazzo", "Deck")) },
                )

                Box {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clickable { showTargetMenu = true },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = targetLabel,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = showTargetMenu,
                        onDismissRequest = { showTargetMenu = false },
                    ) {
                        if (scannerState.targetMode == ScannerTargetMode.COLLECTION) {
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
            }

            // Bulk Edit Bar (ManaBox-style batch actions on selected staged items)
            if (scannerState.stagedItems.isNotEmpty()) {
                val allSelected = scannerState.stagedItems.all { it.isSelected }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    FilterChip(
                        selected = allSelected,
                        onClick = { onSelectAll(!allSelected) },
                        label = { Text(if (allSelected) t("Deseleziona tutte", "Deselect all") else t("Seleziona tutte", "Select all")) },
                    )
                    if (scannerState.targetMode == ScannerTargetMode.COLLECTION) {
                        FilterChip(
                            selected = false,
                            onClick = { onBulkUpdateFinish(CardFinish.FOIL) },
                            label = { Text(t("Tutte Foil", "All Foil")) },
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onBulkUpdateFinish(CardFinish.NONFOIL) },
                            label = { Text(t("Tutte Normal", "All Normal")) },
                        )
                    } else {
                        FilterChip(
                            selected = false,
                            onClick = { onBulkUpdateBoard(DeckBoard.MAIN) },
                            label = { Text(t("Tutte Main", "All Main")) },
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onBulkUpdateBoard(DeckBoard.SIDEBOARD) },
                            label = { Text(t("Tutte Sideboard", "All Sideboard")) },
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(top = 6.dp),
            )

            // List of staged scanned cards for manual check
            if (scannerState.stagedItems.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = t("Nessuna carta in coda", "No cards in queue"),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = t("Torna alla fotocamera, inquadra le carte e premi \"+ Metti in coda\" per salvarle qui temporaneamente.", "Return to the camera, frame your cards and tap \"+ Add to queue\" to stage them here."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    items(scannerState.stagedItems, key = { it.id }) { item ->
                        StagedCardReviewRow(
                            item = item,
                            targetMode = scannerState.targetMode,
                            activeStore = activeStore,
                            priceMetric = priceMetric,
                            displayCurrency = displayCurrency,
                            eurToUsdRate = eurToUsdRate,
                            onToggleSelected = { onToggleSelected(item.id) },
                            onAdjustQuantity = { delta -> onAdjustQuantity(item.id, delta) },
                            onRemove = { onRemoveItem(item.id) },
                            onToggleFinish = { onToggleFinish(item.id) },
                            onCycleBoard = { onCycleBoard(item.id) },
                            onChangePrinting = { scryfallId -> onChangePrinting(item.id, scryfallId) },
                        )
                    }
                }
            }

            // Bottom 3-action decision panel: Carica / Tieni in memoria / Elimina sessione
            Surface(
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Button(
                        onClick = onCommitClick,
                        enabled = canCommit,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (scannerState.isCommitting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = if (scannerState.targetMode == ScannerTargetMode.COLLECTION) {
                                t("Carica $selectedCount carte in $targetLabel", "Add $selectedCount cards to $targetLabel")
                            } else {
                                t("Carica $selectedCount carte nel mazzo $targetLabel", "Add $selectedCount cards to deck $targetLabel")
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = onKeepInMemory,
                            enabled = !scannerState.isCommitting,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(t("Tieni in memoria", "Keep in memory"))
                        }

                        OutlinedButton(
                            onClick = onDiscardSession,
                            enabled = !scannerState.isCommitting,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(t("Elimina sessione", "Discard session"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StagedCardReviewRow(
    item: ScannedSessionItem,
    targetMode: ScannerTargetMode,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    eurToUsdRate: Double,
    onToggleSelected: () -> Unit,
    onAdjustQuantity: (Int) -> Unit,
    onRemove: () -> Unit,
    onToggleFinish: () -> Unit,
    onCycleBoard: () -> Unit,
    onChangePrinting: (String) -> Unit,
) {
    var showPrintingsMenu by remember { mutableStateOf(false) }
    val finish = if (targetMode == ScannerTargetMode.COLLECTION) item.finish else CardFinish.NONFOIL
    val (unitAmount, unitCurrency) = computeCardPrice(
        card = item.card,
        finish = finish,
        activeStore = activeStore,
        priceMetric = priceMetric,
        displayCurrency = displayCurrency,
        eurToUsdRate = eurToUsdRate,
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Checkbox(
                    checked = item.isSelected,
                    onCheckedChange = { onToggleSelected() },
                )

                CardThumbnail(
                    imageUrl = item.card.imageUriNormal ?: item.card.faces.firstOrNull()?.imageUriNormal,
                    contentDescription = item.card.name,
                    cornerRadius = 6.dp,
                    modifier = Modifier.width(44.dp),
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.card.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable(enabled = item.card.reprints.size > 1) {
                                showPrintingsMenu = true
                            },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "${item.card.setCode} #${item.card.collectorNumber} · ${item.card.setName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (item.card.reprints.size > 1) {
                                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = t("Cambia edizione", "Change printing"), modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = showPrintingsMenu,
                            onDismissRequest = { showPrintingsMenu = false },
                        ) {
                            item.card.reprints.take(25).forEach { reprint ->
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
                                        onChangePrinting(reprint.scryfallId)
                                    },
                                )
                            }
                        }
                    }
                }

                Text(
                    text = MoneyFormatter.format(unitAmount?.times(item.quantity), unitCurrency),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp),
            ) {
                if (targetMode == ScannerTargetMode.COLLECTION) {
                    FilterChip(
                        selected = item.finish == CardFinish.FOIL,
                        onClick = onToggleFinish,
                        label = { Text(if (item.finish == CardFinish.FOIL) "Foil" else "Normal") },
                    )
                } else {
                    FilterChip(
                        selected = item.board != DeckBoard.MAIN,
                        onClick = onCycleBoard,
                        label = { Text(item.board.localizedLabel(currentAppLanguage())) },
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onAdjustQuantity(-1) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Remove, contentDescription = t("Diminuisci", "Decrease"), modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "${item.quantity}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    IconButton(onClick = { onAdjustQuantity(1) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Add, contentDescription = t("Aumenta", "Increase"), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = t("Rimuovi dalla coda", "Remove from queue"),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun computeCardPrice(
    card: CatalogCardDetail,
    finish: CardFinish,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    eurToUsdRate: Double,
): Pair<Double?, Currency> {
    val matchingPrice = card.prices.firstOrNull { it.provider == activeStore && it.finish == finish }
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
    return converted.amount to converted.currency
}

@OptIn(ExperimentalCamera2Interop::class)
@Composable
private fun CameraXCardPreview(
    isPaused: Boolean,
    torchEnabled: Boolean,
    preferredCameraId: String?,
    isCardLockedInFrame: Boolean,
    onAvailableLensesChanged: (List<BackCameraLensOption>) -> Unit,
    onZoomRatioChanged: (Float) -> Unit,
    onFocusTriggered: (Offset) -> Unit,
    onSingleTapWhileLocked: () -> Unit,
    onCandidateDetected: (CardScanCandidate) -> Unit,
    onFrameEmpty: () -> Unit,
    onCameraError: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestPaused by rememberUpdatedState(isPaused)
    val latestCardLocked by rememberUpdatedState(isCardLockedInFrame)
    val latestOnCandidate by rememberUpdatedState(onCandidateDetected)
    val latestOnFrameEmpty by rememberUpdatedState(onFrameEmpty)
    val latestOnError by rememberUpdatedState(onCameraError)
    val latestOnLenses by rememberUpdatedState(onAvailableLensesChanged)
    val latestOnZoom by rememberUpdatedState(onZoomRatioChanged)
    val latestOnFocus by rememberUpdatedState(onFocusTriggered)
    val latestOnSingleTapLocked by rememberUpdatedState(onSingleTapWhileLocked)

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val textRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val isProcessingFrame = remember { AtomicBoolean(false) }
    val lastAnalyzedAtMs = remember { AtomicLong(0L) }
    val emptyFrameStreak = remember { java.util.concurrent.atomic.AtomicInteger(0) }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
            // PERFORMANCE uses hardware SurfaceView compositor (lower latency & battery than TextureView)
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
        }
    }

    LaunchedEffect(torchEnabled, boundCamera) {
        runCatching {
            if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                boundCamera?.cameraControl?.enableTorch(torchEnabled)
            }
        }
    }

    DisposableEffect(lifecycleOwner, preferredCameraId) {
        val future = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            runCatching {
                val provider = future.get()
                cameraProviderRef = provider

                // Enumerate back lenses via Camera2CameraInfo so user can avoid blurry macro/ultrawide lenses
                val backLenses = provider.availableCameraInfos.mapNotNull { info ->
                    runCatching {
                        val c2 = Camera2CameraInfo.from(info)
                        val facing = c2.getCameraCharacteristic(CameraCharacteristics.LENS_FACING)
                        if (facing != CameraCharacteristics.LENS_FACING_BACK) return@mapNotNull null
                        val focal = c2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                            ?.firstOrNull() ?: 4.0f
                        BackCameraLensOption(
                            cameraId = c2.cameraId,
                            label = "",
                            focalLength = focal,
                        )
                    }.getOrNull()
                }.distinctBy { it.cameraId }
                    .sortedBy { it.focalLength }
                    .let { sorted ->
                        val baseFocal = sorted.firstOrNull { it.focalLength >= 3.5f }?.focalLength
                            ?: sorted.firstOrNull()?.focalLength ?: 4.0f
                        sorted.mapIndexed { idx, opt ->
                            val ratio = if (baseFocal > 0f) opt.focalLength / baseFocal else 1f
                            val label = when {
                                sorted.size == 1 -> "1x"
                                ratio < 0.75f -> "0.5x"
                                ratio <= 1.35f -> "1x"
                                else -> String.format(Locale.US, "%.0fx", ratio.coerceAtLeast(2f))
                            }
                            opt.copy(label = if (sorted.count { it.focalLength == opt.focalLength } > 1) "Cam ${idx + 1}" else label)
                        }
                    }
                if (backLenses.isNotEmpty()) {
                    mainHandler.post { latestOnLenses(backLenses) }
                }

                val selector = if (preferredCameraId != null) {
                    CameraSelector.Builder()
                        .addCameraFilter { infos: List<CameraInfo> ->
                            val matched = infos.filter { info ->
                                runCatching { Camera2CameraInfo.from(info).cameraId == preferredCameraId }.getOrDefault(false)
                            }
                            matched.ifEmpty { infos }
                        }
                        .build()
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                // Target ~1280x720 for OCR: crisp card title + collector footer without 12MP CPU bloat
                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            android.util.Size(1280, 720),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                        ),
                    )
                    .build()

                val imageAnalysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    analyzeCameraFrame(
                        imageProxy = imageProxy,
                        isPaused = latestPaused,
                        isProcessingFrame = isProcessingFrame,
                        lastAnalyzedAtMs = lastAnalyzedAtMs,
                        emptyFrameStreak = emptyFrameStreak,
                        textRecognizer = textRecognizer,
                        onCandidate = { candidate ->
                            mainHandler.post { latestOnCandidate(candidate) }
                        },
                        onFrameEmpty = {
                            mainHandler.post { latestOnFrameEmpty() }
                        },
                    )
                }

                provider.unbindAll()
                val camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageAnalysis,
                )
                boundCamera = camera
                mainHandler.post { latestOnZoom(1f) }

                fun triggerFocusAt(x: Float, y: Float) {
                    val point = previewView.meteringPointFactory.createPoint(x, y)
                    val action = FocusMeteringAction.Builder(
                        point,
                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
                    )
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    camera.cameraControl.startFocusAndMetering(action)
                    mainHandler.post { latestOnFocus(Offset(x, y)) }
                }

                val scaleDetector = ScaleGestureDetector(
                    context,
                    object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                        override fun onScale(detector: ScaleGestureDetector): Boolean {
                            val zoomState = camera.cameraInfo.zoomState.value ?: return false
                            val nextZoom = (zoomState.zoomRatio * detector.scaleFactor)
                                .coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio.coerceAtMost(5f))
                            camera.cameraControl.setZoomRatio(nextZoom)
                            mainHandler.post { latestOnZoom(nextZoom) }
                            return true
                        }
                    },
                )

                val gestureDetector = GestureDetector(
                    context,
                    object : GestureDetector.SimpleOnGestureListener() {
                        override fun onDown(e: MotionEvent): Boolean = true

                        override fun onDoubleTap(e: MotionEvent): Boolean {
                            triggerFocusAt(e.x, e.y)
                            return true
                        }

                        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                            if (latestCardLocked) {
                                // ManaBox back-to-back scan gesture: single tap adds another copy without lifting card
                                mainHandler.post { latestOnSingleTapLocked() }
                            } else {
                                triggerFocusAt(e.x, e.y)
                            }
                            return true
                        }
                    },
                )

                previewView.setOnTouchListener { view, event ->
                    val scaleHandled = scaleDetector.onTouchEvent(event)
                    val gestureHandled = if (!scaleDetector.isInProgress) {
                        gestureDetector.onTouchEvent(event)
                    } else {
                        false
                    }
                    if (event.action == MotionEvent.ACTION_UP) {
                        view.performClick()
                    }
                    scaleHandled || gestureHandled || true
                }
            }.onFailure { err ->
                mainHandler.post {
                    latestOnError(err.message ?: tr("Impossibile avviare la fotocamera posteriore.", "Unable to start rear camera."))
                }
            }
        }
        future.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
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
    emptyFrameStreak: java.util.concurrent.atomic.AtomicInteger,
    textRecognizer: com.google.mlkit.vision.text.TextRecognizer,
    onCandidate: (CardScanCandidate) -> Unit,
    onFrameEmpty: () -> Unit,
) {
    if (isPaused) {
        imageProxy.close()
        return
    }
    val now = SystemClock.elapsedRealtime()
    if (now - lastAnalyzedAtMs.get() < 320L) {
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
            val hasCandidate = candidate.titleCandidates.isNotEmpty() ||
                (candidate.allSetCodeCandidates.isNotEmpty() && candidate.allCollectorNumberCandidates.isNotEmpty())
            if (hasCandidate) {
                emptyFrameStreak.set(0)
                onCandidate(candidate)
            } else {
                // After ~3 consecutive empty frames (~0.95s with card removed), unlock for next scan hands-free!
                if (emptyFrameStreak.incrementAndGet() == 3) {
                    onFrameEmpty()
                }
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

    val leftBound = imageWidth * 0.06f
    val rightBound = imageWidth * 0.94f
    val topBound = imageHeight * 0.06f
    val bottomBound = imageHeight * 0.80f
    val frameHeight = bottomBound - topBound

    data class PositionedLine(val text: String, val centerY: Float)

    val framedLines = mutableListOf<PositionedLine>()
    val allUpperLines = mutableListOf<PositionedLine>()

    for (block in visionText.textBlocks) {
        for (line in block.lines) {
            val box = line.boundingBox ?: continue
            val cx = box.exactCenterX()
            val cy = box.exactCenterY()
            val pos = PositionedLine(line.text, cy)
            if (cy <= imageHeight * 0.65f) {
                allUpperLines += pos
            }
            if (cx in leftBound..rightBound && cy in topBound..bottomBound) {
                framedLines += pos
            }
        }
    }

    val sortedFramed = framedLines.sortedBy { it.centerY }
    val titleZoneMaxY = topBound + (frameHeight * 0.38f)

    val topTitleLines = sortedFramed
        .filter { it.centerY <= titleZoneMaxY }
        .take(4)
        .map { it.text }
        .ifEmpty {
            sortedFramed.take(4).map { it.text }
                .ifEmpty { allUpperLines.sortedBy { it.centerY }.take(4).map { it.text } }
        }

    // Pass ALL framed lines for collector number & set code extraction so cards held closer/farther
    // still match `EOE • EN` + `U 0169` accurately!
    val collectorCandidateLines = sortedFramed.map { it.text }

    return CardScannerParser.extractCandidates(
        topLines = topTitleLines,
        bottomLines = collectorCandidateLines,
    )
}

@Composable
private fun ScannerViewfinderOverlay(
    hasMatch: Boolean,
    isPaused: Boolean,
    focusTapOffset: Offset?,
    focusTriggerId: Int,
) {
    val frameAccent = when {
        isPaused -> MaterialTheme.colorScheme.secondary
        hasMatch -> MtgTheme.extendedColors.legalFg
        else -> MaterialTheme.colorScheme.primary
    }

    val focusRingAlpha = remember { Animatable(0f) }
    val focusRingScale = remember { Animatable(1.35f) }
    LaunchedEffect(focusTriggerId) {
        if (focusTriggerId > 0 && focusTapOffset != null) {
            focusRingAlpha.snapTo(1f)
            focusRingScale.snapTo(1.35f)
            focusRingScale.animateTo(1f, animationSpec = tween(180))
            delay(450L)
            focusRingAlpha.animateTo(0f, animationSpec = tween(280))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            val maxFrameWidth = size.width * 0.76f
            val maxFrameHeight = size.height * 0.52f
            val cardRatio = 63f / 88f
            val frameWidth = minOf(maxFrameWidth, maxFrameHeight * cardRatio)
            val frameHeight = frameWidth / cardRatio

            val left = (size.width - frameWidth) / 2f
            val top = (size.height * 0.14f).coerceAtLeast(124f)
            val cardRect = Rect(left, top, left + frameWidth, top + frameHeight)
            val corner = 24f

            drawRect(color = Color.Black.copy(alpha = 0.56f))

            drawRoundRect(
                color = Color.Transparent,
                topLeft = cardRect.topLeft,
                size = cardRect.size,
                cornerRadius = CornerRadius(corner, corner),
                blendMode = BlendMode.Clear,
            )

            drawRoundRect(
                color = frameAccent.copy(alpha = 0.14f),
                topLeft = Offset(cardRect.left + 10f, cardRect.top + 10f),
                size = Size(cardRect.width - 20f, cardRect.height * 0.15f),
                cornerRadius = CornerRadius(12f, 12f),
            )

            drawRoundRect(
                color = frameAccent.copy(alpha = 0.45f),
                topLeft = cardRect.topLeft,
                size = cardRect.size,
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = 2.dp.toPx()),
            )

            val bracketLen = 34.dp.toPx()
            val stroke = 4.dp.toPx()
            drawLine(frameAccent, Offset(cardRect.left, cardRect.top + bracketLen), Offset(cardRect.left, cardRect.top), stroke, StrokeCap.Round)
            drawLine(frameAccent, Offset(cardRect.left, cardRect.top), Offset(cardRect.left + bracketLen, cardRect.top), stroke, StrokeCap.Round)
            drawLine(frameAccent, Offset(cardRect.right - bracketLen, cardRect.top), Offset(cardRect.right, cardRect.top), stroke, StrokeCap.Round)
            drawLine(frameAccent, Offset(cardRect.right, cardRect.top), Offset(cardRect.right, cardRect.top + bracketLen), stroke, StrokeCap.Round)
            drawLine(frameAccent, Offset(cardRect.left, cardRect.bottom - bracketLen), Offset(cardRect.left, cardRect.bottom), stroke, StrokeCap.Round)
            drawLine(frameAccent, Offset(cardRect.left, cardRect.bottom), Offset(cardRect.left + bracketLen, cardRect.bottom), stroke, StrokeCap.Round)
            drawLine(frameAccent, Offset(cardRect.right - bracketLen, cardRect.bottom), Offset(cardRect.right, cardRect.bottom), stroke, StrokeCap.Round)
            drawLine(frameAccent, Offset(cardRect.right, cardRect.bottom), Offset(cardRect.right, cardRect.bottom - bracketLen), stroke, StrokeCap.Round)

            // Animated focus reticle ring
            if (focusTapOffset != null && focusRingAlpha.value > 0.01f) {
                val radius = 28.dp.toPx() * focusRingScale.value
                drawCircle(
                    color = Color.White.copy(alpha = focusRingAlpha.value),
                    radius = radius,
                    center = focusTapOffset,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun ScannerSetLockDialog(
    availableSets: List<SetRecord>,
    lockedSetCodes: Set<String>,
    onToggleSet: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(availableSets, search, lockedSetCodes) {
        val q = search.trim().lowercase()
        val list = if (q.isEmpty()) {
            availableSets.take(60)
        } else {
            availableSets.filter {
                it.code.lowercase().contains(q) || it.name.lowercase().contains(q)
            }.take(60)
        }
        // Always pin currently locked sets at top
        val lockedFirst = availableSets.filter { it.code.uppercase() in lockedSetCodes }
        (lockedFirst + list).distinctBy { it.code }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(t("Blocca Espansione (Set)", "Lock Expansion (Set)"))
                if (lockedSetCodes.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text(t("Sblocca tutti", "Unlock all"))
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = t("Ideale quando apri bustine o box: lo scanner darà priorità assoluta alle stampe dei set bloccati.", "Ideal when opening packs or boxes: the scanner will prioritize printings from locked sets."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(t("Cerca codice o nome set (es. FDN, DSK)…", "Search set code or name (e.g. FDN, DSK)…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                ) {
                    items(filtered, key = { it.code }) { set ->
                        val codeUpper = set.code.uppercase()
                        val isLocked = codeUpper in lockedSetCodes
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleSet(codeUpper) }
                                .padding(vertical = 6.dp),
                        ) {
                            Checkbox(
                                checked = isLocked,
                                onCheckedChange = { onToggleSet(codeUpper) },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = set.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isLocked) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$codeUpper · ${set.releasedAt ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(t("Fatto", "Done"))
            }
        },
    )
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
            contentColor = MaterialTheme.colorScheme.onSurface,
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
                    text = t("Scarica prima il catalogo offline", "Download the offline catalog first"),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = t("Lo scanner riconosce le carte istantaneamente offline confrontandole con il database locale. Avvia il download del catalogo Scryfall per iniziare.", "The scanner recognizes cards offline by matching against the local database. Download the Scryfall catalog to begin."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
                    Button(onClick = onDownloadCatalogClick) { Text(t("Scarica Catalogo", "Download Catalog")) }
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
            contentColor = MaterialTheme.colorScheme.onSurface,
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
                    text = t("Permesso Fotocamera Richiesto", "Camera Permission Required"),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = t("Concedi l'accesso alla fotocamera per inquadrare e riconoscere automaticamente le tue carte Magic offline.", "Grant camera access to frame and recognize your Magic cards offline automatically."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss) { Text(t("Chiudi", "Close")) }
                    Button(onClick = onRequestPermission) { Text(t("Consenti Fotocamera", "Allow Camera")) }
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
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Text(t("Fotocamera non disponibile", "Camera unavailable"), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onDismiss) { Text(t("Chiudi", "Close")) }
            }
        }
    }
}
