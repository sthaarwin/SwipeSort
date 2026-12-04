package com.sthaarwin.swipesort

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private val Teal = Color(0xFF0D766E)
private val TealLight = Color(0xFFB7E4DE)
private val WarmBackground = Color(0xFFF7F8F6)
private val DarkBackground = Color(0xFF101413)
private val DarkSurface = Color(0xFF1C2321)
private val TrashRed = Color(0xFFBA1A1A)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SwipeSortApp(
    state: PhotoReviewState,
    onRequestPhotoAccess: () -> Unit,
    onRefresh: () -> Unit,
    onKeep: () -> Unit,
    onTrash: () -> Unit,
    onUndo: () -> Unit,
    onRemovePending: (Long) -> Unit,
    onRequestTrash: () -> Unit,
    onShowPending: () -> Unit,
    onShowPhotos: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val darkTheme = androidx.compose.foundation.isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (darkTheme) {
            darkColorScheme(
                primary = TealLight,
                onPrimary = Color(0xFF003731),
                secondary = Color(0xFFB7CCC8),
                background = DarkBackground,
                surface = DarkSurface,
                error = Color(0xFFFFB4AB),
            )
        } else {
            lightColorScheme(
                primary = Teal,
                onPrimary = Color.White,
                secondary = Color(0xFF496561),
                background = WarmBackground,
                surface = Color.White,
                error = TrashRed,
            )
        },
    ) {
        LaunchedEffect(state.message) {
            state.message?.let { snackbarHostState.showSnackbar(it) }
        }
        if (state.destination == ReviewDestination.PENDING_TRASH) {
            BackHandler(onBack = onShowPhotos)
        }

        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (state.destination == ReviewDestination.PENDING_TRASH) {
                                "Review before Trash"
                            } else {
                                "SwipeSort"
                            },
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    navigationIcon = {
                        if (state.destination == ReviewDestination.PENDING_TRASH) {
                            IconButton(onClick = onShowPhotos) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to photos")
                            }
                        }
                    },
                    actions = {
                        if (state.destination == ReviewDestination.PHOTOS) {
                            TextButton(onClick = onShowPending) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Trash (${state.pendingTrashIds.size})")
                            }
                        }
                    },
                )
            },
        ) { contentPadding ->
            when (state.destination) {
                ReviewDestination.PHOTOS -> PhotosScreen(
                    state = state,
                    onRequestPhotoAccess = onRequestPhotoAccess,
                    onRefresh = onRefresh,
                    onKeep = onKeep,
                    onTrash = onTrash,
                    onUndo = onUndo,
                    modifier = Modifier.padding(contentPadding),
                )
                ReviewDestination.PENDING_TRASH -> PendingTrashScreen(
                    state = state,
                    onRemovePending = onRemovePending,
                    onRequestTrash = onRequestTrash,
                    onShowPhotos = onShowPhotos,
                    modifier = Modifier.padding(contentPadding),
                )
            }
        }
    }
}

@Composable
private fun PhotosScreen(
    state: PhotoReviewState,
    onRequestPhotoAccess: () -> Unit,
    onRefresh: () -> Unit,
    onKeep: () -> Unit,
    onTrash: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var decisionFeedback by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(decisionFeedback) {
        if (decisionFeedback != null) {
            delay(1400)
            decisionFeedback = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            !state.hasAccess -> AccessRequiredState(onRequestPhotoAccess)
            state.isLoading -> LoadingState()
            state.error != null -> ErrorState(state.error, onRefresh)
            state.photos.isEmpty() -> EmptyLibraryState(onRefresh)
            state.currentPhoto == null -> FinishedState(
                reviewedCount = state.decisions.size,
                pendingCount = state.pendingTrashIds.size,
                onRefresh = onRefresh,
            )
            else -> {
                val photo = requireNotNull(state.currentPhoto)
                var requestedDecision by remember(photo.id) { mutableStateOf<PhotoDecision?>(null) }
                val reviewedCount = state.decisions.size
                Text(
                    text = "${reviewedCount + 1} of ${state.photos.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                )
                AnimatedVisibility(
                    visible = decisionFeedback != null,
                    enter = fadeIn(tween(durationMillis = 120)),
                    exit = fadeOut(tween(durationMillis = 160)),
                ) {
                    Text(
                        text = decisionFeedback.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                PhotoCard(
                    photo = photo,
                    requestedDecision = requestedDecision,
                    onDecisionRequested = { decision ->
                        if (requestedDecision == null) requestedDecision = decision
                    },
                    onDecisionAnimationFinished = { decision ->
                        when (decision) {
                            PhotoDecision.KEEP -> {
                                onKeep()
                                decisionFeedback = "Kept"
                            }
                            PhotoDecision.TRASH -> {
                                onTrash()
                                decisionFeedback = "Added to Trash review"
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                PhotoMetadata(photo, modifier = Modifier.padding(top = 12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { requestedDecision = PhotoDecision.TRASH },
                        enabled = requestedDecision == null,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Trash")
                    }
                    Button(
                        onClick = { requestedDecision = PhotoDecision.KEEP },
                        enabled = requestedDecision == null,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Keep")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onUndo,
                        enabled = state.lastAction != null && requestedDecision == null,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Undo")
                    }
                    Text(
                        "Swipe left to Trash · right to Keep",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoCard(
    photo: PhotoItem,
    requestedDecision: PhotoDecision?,
    onDecisionRequested: (PhotoDecision) -> Unit,
    onDecisionAnimationFinished: (PhotoDecision) -> Unit,
    modifier: Modifier = Modifier,
) {
    val offsetX = remember(photo.id) { Animatable(0f) }
    val scaleAnim = remember(photo.id) { Animatable(0.94f) }
    val alphaAnim = remember(photo.id) { Animatable(0f) }
    val enterOffsetY = remember(photo.id) { Animatable(18f) }
    var cardWidthPx by remember(photo.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(photo.id) {
        coroutineScope {
            launch { scaleAnim.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 420f)) }
            launch { alphaAnim.animateTo(1f, tween(durationMillis = 180)) }
            launch { enterOffsetY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 380f)) }
        }
    }

    LaunchedEffect(photo.id, requestedDecision) {
        val decision = requestedDecision ?: return@LaunchedEffect
        val direction = if (decision == PhotoDecision.KEEP) 1f else -1f
        val exitDistance = cardWidthPx * 1.25f * direction
        coroutineScope {
            launch { offsetX.animateTo(exitDistance, tween(durationMillis = 190)) }
            launch { scaleAnim.animateTo(0.94f, tween(durationMillis = 190)) }
            launch { alphaAnim.animateTo(0f, tween(durationMillis = 160)) }
        }
        onDecisionAnimationFinished(decision)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .onSizeChanged { cardWidthPx = it.width.toFloat() }
            .graphicsLayer {
                translationX = offsetX.value
                translationY = enterOffsetY.value
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
                alpha = alphaAnim.value
                rotationZ = if (size.width > 0f) {
                    (offsetX.value / size.width * 12f).coerceIn(-12f, 12f)
                } else {
                    0f
                }
            }
            .pointerInput(photo.id, requestedDecision, cardWidthPx) {
                if (requestedDecision == null) {
                    coroutineScope {
                        val gestureScope = this
                        var dragDistance = 0f
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                dragDistance = (dragDistance + amount).coerceIn(-cardWidthPx, cardWidthPx)
                                gestureScope.launch { offsetX.snapTo(dragDistance) }
                            },
                            onDragEnd = {
                                val threshold = cardWidthPx * 0.25f
                                val decision = when {
                                    dragDistance > threshold -> PhotoDecision.KEEP
                                    dragDistance < -threshold -> PhotoDecision.TRASH
                                    else -> null
                                }
                                if (decision != null) {
                                    onDecisionRequested(decision)
                                } else {
                                    gestureScope.launch {
                                        offsetX.animateTo(
                                            0f,
                                            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f),
                                        )
                                    }
                                }
                                dragDistance = 0f
                            },
                            onDragCancel = {
                                gestureScope.launch {
                                    offsetX.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f),
                                    )
                                }
                                dragDistance = 0f
                            },
                        )
                    }
                }
            }
            .semantics { contentDescription = "Photo. Swipe left to mark for Trash or right to keep." },
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 1.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            AsyncImage(
                model = photo.uri,
                contentDescription = "Photo${if (photo.isFavorite) ", favorite" else ""}",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
            )
            if (photo.isFavorite) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Favorite", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            val swipeStrength = if (cardWidthPx > 0f) {
                (kotlin.math.abs(offsetX.value) / cardWidthPx * 1.5f).coerceIn(0f, 1f)
            } else {
                0f
            }
            val swipeLabel = when {
                offsetX.value > 0f -> "KEEP"
                offsetX.value < 0f -> "TRASH"
                else -> null
            }
            if (swipeLabel != null && swipeStrength > 0f) {
                Surface(
                    modifier = Modifier
                        .align(if (offsetX.value > 0f) Alignment.TopStart else Alignment.TopEnd)
                        .padding(20.dp)
                        .graphicsLayer { alpha = swipeStrength },
                    color = if (offsetX.value > 0f) Teal else MaterialTheme.colorScheme.error,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        swipeLabel,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoMetadata(photo: PhotoItem, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val date = DateFormat.getMediumDateFormat(context).format(Date(photo.dateTimeMillis))
    val time = DateFormat.getTimeFormat(context).format(Date(photo.dateTimeMillis))
    val size = photo.sizeBytes?.let(::formatFileSize) ?: "Size unavailable"
    Text(
        "$date, $time · $size",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.secondary,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
private fun AccessRequiredState(onRequestPhotoAccess: () -> Unit) {
    EmptyState(
        title = "Your photos stay on this device",
        body = "Allow photo access to review your library. SwipeSort does not upload your photos.",
        actionLabel = "Allow photo access",
        onAction = onRequestPhotoAccess,
    )
}

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorState(message: String, onRefresh: () -> Unit) {
    EmptyState(
        title = "Could not load photos",
        body = message,
        actionLabel = "Try again",
        onAction = onRefresh,
    )
}

@Composable
private fun EmptyLibraryState(onRefresh: () -> Unit) {
    EmptyState(
        title = "No accessible photos",
        body = "There are no photos available to review. Check photo access or try again.",
        actionLabel = "Refresh library",
        onAction = onRefresh,
    )
}

@Composable
private fun FinishedState(reviewedCount: Int, pendingCount: Int, onRefresh: () -> Unit) {
    EmptyState(
        title = "You’re all caught up",
        body = "$reviewedCount photos reviewed · $pendingCount waiting for Trash review.",
        actionLabel = "Refresh library",
        onAction = onRefresh,
    )
}

@Composable
private fun EmptyState(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAction, modifier = Modifier.height(52.dp)) {
            Text(actionLabel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PendingTrashScreen(
    state: PhotoReviewState,
    onRemovePending: (Long) -> Unit,
    onRequestTrash: () -> Unit,
    onShowPhotos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
    ) {
        if (state.pendingPhotos.isEmpty()) {
            EmptyState(
                title = "Nothing queued",
                body = "Photos you mark for Trash will appear here for a final review.",
                actionLabel = "Back to photos",
                onAction = onShowPhotos,
            )
        } else {
            val knownSizes = state.pendingPhotos.mapNotNull(PhotoItem::sizeBytes)
            val sizeSummary = if (knownSizes.isEmpty()) {
                "size unavailable"
            } else {
                "about ${formatFileSize(knownSizes.sum())}"
            }
            Text(
                "${state.pendingPhotos.size} photos · $sizeSummary",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.pendingPhotos, key = PhotoItem::id) { photo ->
                    PendingPhotoRow(photo, onRemove = { onRemovePending(photo.id) })
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onRequestTrash,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Move ${state.pendingPhotos.size} to system Trash")
            }
            Text(
                "Android will ask you to confirm.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun PendingPhotoRow(photo: PhotoItem, onRemove: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = photo.uri,
                contentDescription = if (photo.isFavorite) "Favorite photo marked for Trash" else "Photo marked for Trash",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    if (photo.isFavorite) "Favorite photo" else "Selected photo",
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    photo.sizeBytes?.let(::formatFileSize) ?: "Size unavailable",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            TextButton(onClick = onRemove) {
                Text("Remove")
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    val megabytes = bytes / (1024f * 1024f)
    return if (megabytes >= 1024f) {
        String.format(Locale.getDefault(), "%.1f GB", megabytes / 1024f)
    } else {
        String.format(Locale.getDefault(), "%.1f MB", megabytes)
    }
}
