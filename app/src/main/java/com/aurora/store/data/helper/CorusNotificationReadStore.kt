/*
 * Corus Store notification read state.
 *
 * Read IDs are persisted because the TV shell clears its back stack when returning
 * Home. Keeping them only in a screen's remember state made "Mark all as read"
 * disappear as soon as the user left Notifications.
 */

package com.aurora.store.data.helper

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class CorusNotificationReadStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val preferences: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _readIds = MutableStateFlow(
        preferences.getStringSet(KEY_READ_IDS, emptySet()).orEmpty().toSet()
    )
    val readIds: StateFlow<Set<String>> = _readIds.asStateFlow()

    fun markRead(id: String) {
        update(_readIds.value + id)
    }

    fun markAllRead(ids: Collection<String>) {
        update(_readIds.value + ids)
    }

    private fun update(ids: Set<String>) {
        _readIds.value = ids
        preferences.edit().putStringSet(KEY_READ_IDS, ids).apply()
    }

    private companion object {
        const val PREFS_NAME = "corus_notifications"
        const val KEY_READ_IDS = "read_ids"
    }
}
