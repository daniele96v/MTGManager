package com.mtgmanager.core.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import com.mtgmanager.core.ui.i18n.t

/**
 * Full-bleed landscape art-crop backdrop with a crisp dark scrim so white foreground
 * text, mana symbols, badges, and price/quantity controls remain highly legible.
 * Mirrors the Android deck-preview art style across Windows deck lists and card list rows.
 */
@Composable
fun ArtCropBackdrop(
    artCropUrl: String?,
    fallbackUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val resolvedUrl = artCropUrl?.takeIf { it.isNotBlank() } ?: fallbackUrl?.takeIf { it.isNotBlank() }
    val isArtCrop = !artCropUrl.isNullOrBlank()
    val fallbackBrush = Brush.linearGradient(
        listOf(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    )

    Box(modifier = modifier.background(fallbackBrush)) {
        if (resolvedUrl != null) {
            AsyncImage(
                model = resolvedUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alignment = if (isArtCrop) Alignment.Center else Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Horizontal scrim: dark left for text/symbols, lighter center for vivid art, dark right for price/controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color.Black.copy(alpha = 0.86f),
                        0.42f to Color.Black.copy(alpha = 0.62f),
                        0.68f to Color.Black.copy(alpha = 0.42f),
                        1.0f to Color.Black.copy(alpha = 0.80f),
                    ),
                ),
        )
        // Subtle vertical vignette for crisp edge contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.26f),
                        0.5f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.34f),
                    ),
                ),
        )
    }
}

/**
 * Compact landscape art-crop thumbnail for card list rows.
 * Uses [AsyncImage] directly (never `SubcomposeAsyncImage`) so it works safely in all layouts.
 */
@Composable
fun CardArtThumbnail(
    artCropUrl: String?,
    fallbackUrl: String?,
    contentDescription: String,
    cornerRadius: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    val resolvedUrl = artCropUrl?.takeIf { it.isNotBlank() } ?: fallbackUrl?.takeIf { it.isNotBlank() }
    val isArtCrop = !artCropUrl.isNullOrBlank()
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), shape),
    ) {
        if (resolvedUrl != null) {
            AsyncImage(
                model = resolvedUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alignment = if (isArtCrop) Alignment.Center else Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Style,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Authentic Magic: The Gathering physical card ratio (63mm x 88mm). */
const val MTG_CARD_ASPECT_RATIO = 63f / 88f

@Composable
fun CardThumbnail(
    imageUrl: String?,
    contentDescription: String,
    cornerRadius: Dp = 6.dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(MTG_CARD_ASPECT_RATIO)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (imageUrl.isNullOrBlank()) {
            Icon(
                imageVector = Icons.Outlined.Style,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
        } else {
            SubcomposeAsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Style,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                error = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BrokenImage,
                            contentDescription = contentDescription,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
            )
        }
    }
}

/**
 * Full-resolution card artwork with smooth 3D Y-axis flip animation for double-faced cards (DFC)
 * and a click-to-zoom affordance.
 */
@Composable
fun FlippableCardArtwork(
    frontImageUrl: String?,
    backImageUrl: String?,
    isFlipped: Boolean,
    contentDescription: String,
    onZoomClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped && !backImageUrl.isNullOrBlank()) 180f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "dfc_card_flip",
    )
    val showingBack = rotation > 90f && !backImageUrl.isNullOrBlank()
    val activeUrl = if (showingBack) backImageUrl else frontImageUrl

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(MTG_CARD_ASPECT_RATIO)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = !activeUrl.isNullOrBlank(), onClick = onZoomClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Counter-mirror the back face once rotated past 90 degrees so text reads normally
                    if (showingBack) {
                        rotationY = 180f
                    }
                },
        ) {
            if (activeUrl.isNullOrBlank()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Style,
                        contentDescription = contentDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = t("Immagine non disponibile", "Image unavailable"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                SubcomposeAsyncImage(
                    model = activeUrl,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    },
                    error = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BrokenImage,
                                contentDescription = contentDescription,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = t("Immagine offline", "Image offline"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ZoomIn,
                        contentDescription = t("Ingrandisci carta", "Zoom card"),
                        tint = Color.White,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CardZoomLightbox(
    imageUrl: String,
    cardName: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 460.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = cardName,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(end = 36.dp),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = t("Chiudi", "Close"))
                    }
                }
                SubcomposeAsyncImage(
                    model = imageUrl,
                    contentDescription = cardName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(MTG_CARD_ASPECT_RATIO)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onDismiss),
                    loading = {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            CircularProgressIndicator()
                        }
                    },
                )
            }
        }
    }
}
