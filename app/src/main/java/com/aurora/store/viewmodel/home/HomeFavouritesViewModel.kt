/*
 * Corus Store TV frontend — persisted favourites for the Home landing row.
 */

package com.aurora.store.viewmodel.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Artwork
import com.aurora.store.data.model.AppSource
import com.aurora.store.data.model.FDroidDefaults
import com.aurora.store.data.model.GitHubDefaults
import com.aurora.store.data.room.favourite.FavouriteDao
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Exposes the locally persisted favourite apps as Play-style [App] cards for Home.
 * Favourites remain device-local; this ViewModel only adapts the Room rows.
 */
@HiltViewModel
class HomeFavouritesViewModel @Inject constructor(
    favouriteDao: FavouriteDao
) : ViewModel() {

    val favourites = favouriteDao.favourites()
        .map { favourites ->
            favourites
                .sortedByDescending { it.added }
                .take(HOME_FAVOURITE_LIMIT)
                .map { favourite ->
                    App(
                        packageName = favourite.packageName,
                        displayName = favourite.displayName,
                        iconArtwork = Artwork(url = favourite.iconURL),
                        // Keep the source marker so Home's favourite cards open the right
                        // details entry even when the same package exists in both catalogues.
                        categoryName = when (favourite.source) {
                            AppSource.FDROID -> FDroidDefaults.SOURCE_LABEL
                            AppSource.GITHUB -> GitHubDefaults.SOURCE_LABEL
                            AppSource.PLAY -> ""
                        }
                    )
                }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private companion object {
        const val HOME_FAVOURITE_LIMIT = 8
    }
}
