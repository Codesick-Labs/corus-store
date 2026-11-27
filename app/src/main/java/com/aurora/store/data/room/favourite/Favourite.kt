package com.aurora.store.data.room.favourite

import android.os.Parcelable
import androidx.room.Entity
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.Artwork
import com.aurora.store.data.model.AppSource
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
@Entity(tableName = "favourite", primaryKeys = ["packageName", "source"])
data class Favourite(
    val packageName: String,
    val displayName: String,
    val iconURL: String,
    val added: Long,
    val mode: Mode,
    val source: AppSource = AppSource.PLAY
) : Parcelable {

    companion object {
        fun fromApp(app: App, mode: Mode, source: AppSource = AppSource.PLAY): Favourite =
            Favourite(
                packageName = app.packageName,
                displayName = app.displayName,
                iconURL = app.iconArtwork.url,
                added = System.currentTimeMillis(),
                mode = mode,
                source = source
            )

        fun Favourite.toApp(): App = App(
            packageName = packageName,
            displayName = displayName,
            iconArtwork = Artwork(url = iconURL)
        )
    }

    enum class Mode {
        MANUAL,
        IMPORT
    }
}
