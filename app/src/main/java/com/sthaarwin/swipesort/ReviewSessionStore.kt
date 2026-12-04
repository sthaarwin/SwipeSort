package com.sthaarwin.swipesort

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.reviewSessionDataStore by preferencesDataStore(name = "review-session")

data class SavedReviewSession(
    val decisions: Map<Long, PhotoDecision>,
    val pendingTrashIds: Set<Long>,
    val lastAction: ReviewAction?,
)

class ReviewSessionStore(context: Context) {
    private val dataStore = context.applicationContext.reviewSessionDataStore

    suspend fun load(): SavedReviewSession {
        val preferences = dataStore.data.first()
        val decisions = preferences[DECISIONS].orEmpty().mapNotNull { entry ->
            val (idText, decisionText) = entry.split(":", limit = 2)
            val id = idText.toLongOrNull() ?: return@mapNotNull null
            val decision = PhotoDecision.entries.firstOrNull { it.name == decisionText }
                ?: return@mapNotNull null
            id to decision
        }.toMap()
        val pendingIds = preferences[PENDING_TRASH].orEmpty()
            .mapNotNullTo(mutableSetOf()) { it.toLongOrNull() }
        val lastAction = preferences[LAST_ACTION]?.split(":", limit = 2)?.let { parts ->
            val id = parts[0].toLongOrNull()
            val decision = parts.getOrNull(1)?.let { value ->
                PhotoDecision.entries.firstOrNull { it.name == value }
            }
            if (id != null && decision != null) ReviewAction(id, decision) else null
        }
        return SavedReviewSession(decisions, pendingIds, lastAction)
    }

    suspend fun save(session: SavedReviewSession) {
        dataStore.edit { preferences ->
            preferences[DECISIONS] = session.decisions.mapTo(mutableSetOf()) { (id, decision) ->
                "$id:${decision.name}"
            }
            preferences[PENDING_TRASH] = session.pendingTrashIds.mapTo(mutableSetOf(), Long::toString)
            session.lastAction?.let { action ->
                preferences[LAST_ACTION] = "${action.photoId}:${action.decision.name}"
            } ?: preferences.remove(LAST_ACTION)
        }
    }

    private companion object {
        val DECISIONS = stringSetPreferencesKey("decisions")
        val PENDING_TRASH = stringSetPreferencesKey("pending-trash")
        val LAST_ACTION = androidx.datastore.preferences.core.stringPreferencesKey("last-action")
    }
}
