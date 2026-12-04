package com.sthaarwin.swipesort

import android.content.ContentResolver
import android.content.IntentSender
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

class PhotoReviewViewModel : ViewModel() {
    private val _state = MutableStateFlow(PhotoReviewState())
    val state = _state.asStateFlow()

    private var repository: PhotoRepository? = null
    private var sessionStore: ReviewSessionStore? = null
    private var sessionRestored = false
    private var pendingRequestIds: Set<Long> = emptySet()

    fun refreshPhotos(hasAccess: Boolean) {
        if (!hasAccess) {
            _state.value = _state.value.copy(hasAccess = false, isLoading = false)
            return
        }
        val photoRepository = repository ?: return

        viewModelScope.launch {
            _state.value = _state.value.copy(hasAccess = true, isLoading = true, error = null)
            try {
                if (!sessionRestored) {
                    val savedSession = requireNotNull(sessionStore).load()
                    _state.value = _state.value.copy(
                        decisions = savedSession.decisions,
                        pendingTrashIds = savedSession.pendingTrashIds,
                        lastAction = savedSession.lastAction,
                    )
                    sessionRestored = true
                }
                val photos = photoRepository.loadPhotos()
                val existingIds = photos.mapTo(mutableSetOf()) { it.id }
                _state.value = _state.value.copy(
                    hasAccess = true,
                    isLoading = false,
                    photos = photos,
                    decisions = _state.value.decisions.filterKeys { it in existingIds },
                    pendingTrashIds = _state.value.pendingTrashIds.intersect(existingIds),
                    error = null,
                )
                persistSession()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: IOException) {
                _state.value = _state.value.copy(
                    hasAccess = true,
                    isLoading = false,
                    error = exception.localizedMessage ?: "The review session could not be loaded.",
                )
            } catch (exception: SecurityException) {
                _state.value = _state.value.copy(
                    hasAccess = false,
                    isLoading = false,
                    error = exception.localizedMessage ?: "Photo access was revoked.",
                )
            } catch (exception: IllegalArgumentException) {
                _state.value = _state.value.copy(
                    hasAccess = true,
                    isLoading = false,
                    error = exception.localizedMessage ?: "Photos could not be loaded.",
                )
            } catch (exception: IllegalStateException) {
                _state.value = _state.value.copy(
                    hasAccess = true,
                    isLoading = false,
                    error = exception.localizedMessage ?: "Photos could not be loaded.",
                )
            }
        }
    }

    fun initialize(contentResolver: ContentResolver, context: Context, hasAccess: Boolean) {
        repository = PhotoRepository(contentResolver)
        sessionStore = ReviewSessionStore(context)
        refreshPhotos(hasAccess)
    }

    fun keepCurrent() = decideCurrent(PhotoDecision.KEEP)

    fun trashCurrent() = decideCurrent(PhotoDecision.TRASH)

    private fun decideCurrent(decision: PhotoDecision) {
        val photo = _state.value.currentPhoto ?: return
        val decisions = _state.value.decisions + (photo.id to decision)
        val pending = if (decision == PhotoDecision.TRASH) {
            _state.value.pendingTrashIds + photo.id
        } else {
            _state.value.pendingTrashIds
        }
        _state.value = _state.value.copy(
            decisions = decisions,
            pendingTrashIds = pending,
            lastAction = ReviewAction(photo.id, decision),
        )
        persistSession()
    }

    fun undo() {
        val action = _state.value.lastAction ?: return
        val decisions = _state.value.decisions - action.photoId
        val pending = if (action.decision == PhotoDecision.TRASH) {
            _state.value.pendingTrashIds - action.photoId
        } else {
            _state.value.pendingTrashIds
        }
        _state.value = _state.value.copy(
            decisions = decisions,
            pendingTrashIds = pending,
            lastAction = null,
        )
        persistSession()
    }

    fun removePending(photoId: Long) {
        val current = _state.value
        _state.value = current.copy(
            pendingTrashIds = current.pendingTrashIds - photoId,
            decisions = current.decisions - photoId,
            lastAction = current.lastAction?.takeUnless { it.photoId == photoId },
        )
        persistSession()
    }

    fun showPending() {
        _state.value = _state.value.copy(destination = ReviewDestination.PENDING_TRASH)
    }

    fun showPhotos() {
        _state.value = _state.value.copy(destination = ReviewDestination.PHOTOS)
    }

    fun createTrashRequest(contentResolver: ContentResolver): IntentSender? {
        val selected = _state.value.pendingPhotos
        if (selected.isEmpty() || Build.VERSION.SDK_INT < 30) return null
        pendingRequestIds = selected.mapTo(mutableSetOf()) { it.id }
        return MediaStore.createTrashRequest(
            contentResolver,
            selected.map(PhotoItem::uri),
            true,
        ).intentSender
    }

    fun onTrashRequestResult(resultCode: Int, hasAccess: Boolean) {
        if (resultCode == Activity.RESULT_OK) {
            val current = _state.value
            val completedIds = pendingRequestIds.ifEmpty { current.pendingTrashIds }
            _state.value = current.copy(
                photos = current.photos.filterNot { it.id in completedIds },
                decisions = current.decisions - completedIds,
                pendingTrashIds = current.pendingTrashIds - completedIds,
                lastAction = null,
                message = "System Trash request completed. Refreshing your library.",
            )
            persistSession()
            refreshPhotos(hasAccess)
        } else {
            _state.value = _state.value.copy(message = "No photos were moved to Trash.")
        }
        pendingRequestIds = emptySet()
    }

    private fun persistSession() {
        val store = sessionStore ?: return
        val current = _state.value
        viewModelScope.launch {
            try {
                store.save(
                    SavedReviewSession(
                        decisions = current.decisions,
                        pendingTrashIds = current.pendingTrashIds,
                        lastAction = current.lastAction,
                    ),
                )
            } catch (exception: IOException) {
                _state.value = _state.value.copy(
                    error = exception.localizedMessage ?: "Review progress could not be saved.",
                )
            }
        }
    }
}
