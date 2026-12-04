package com.sthaarwin.swipesort

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.util.Date
import java.util.Locale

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
                val reviewedCount = state.decisions.size
                Text(
                    text = "${reviewedCount + 1} of ${state.photos.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                )
                PhotoCard(
                    photo = photo,
                    onKeep = onKeep,
                    onTrash = onTrash,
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
                        onClick = onTrash,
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
                        onClick = onKeep,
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
                    TextButton(onClick = onUndo, enabled = state.lastAction != null) {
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
    onKeep: () -> Unit,
    onTrash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragAmount by remember(photo.id) { mutableFloatStateOf(0f) }
    val offset by animateFloatAsState(targetValue = dragAmount.coerceIn(-16f, 16f), label = "cardFeedback")
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .offset { IntOffset(offset.toInt(), 0) }
            .pointerInput(photo.id) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, amount -> dragAmount += amount },
                    onDragEnd = {
                        when {
                            dragAmount < -120f -> onTrash()
                            dragAmount > 120f -> onKeep()
                        }
                        dragAmount = 0f
                    },
                    onDragCancel = { dragAmount = 0f },
                )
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
