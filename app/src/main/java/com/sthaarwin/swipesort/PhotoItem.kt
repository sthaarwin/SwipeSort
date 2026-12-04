package com.sthaarwin.swipesort

import android.net.Uri

data class PhotoItem(
    val id: Long,
    val uri: Uri,
    val dateTimeMillis: Long,
    val sizeBytes: Long?,
    val isFavorite: Boolean,
)

enum class PhotoDecision {
    KEEP,
    TRASH,
}

data class ReviewAction(
    val photoId: Long,
    val decision: PhotoDecision,
)

enum class ReviewDestination {
    PHOTOS,
    PENDING_TRASH,
}

data class PhotoReviewState(
    val hasAccess: Boolean = false,
    val isLoading: Boolean = true,
    val photos: List<PhotoItem> = emptyList(),
    val decisions: Map<Long, PhotoDecision> = emptyMap(),
    val pendingTrashIds: Set<Long> = emptySet(),
    val lastAction: ReviewAction? = null,
    val destination: ReviewDestination = ReviewDestination.PHOTOS,
    val message: String? = null,
    val error: String? = null,
) {
    val currentPhoto: PhotoItem?
        get() = photos.firstOrNull { it.id !in decisions }

    val pendingPhotos: List<PhotoItem>
        get() = photos.filter { it.id in pendingTrashIds }
}
