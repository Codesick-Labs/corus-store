package com.aurora.store.data.room.favourite

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aurora.store.data.model.AppSource
import kotlinx.coroutines.flow.Flow

@Dao
interface FavouriteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favourite: Favourite)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(favourites: List<Favourite>)

    @Query("SELECT * FROM favourite")
    fun favourites(): Flow<List<Favourite>>

    @Query("SELECT * FROM favourite")
    fun pagedFavourites(): PagingSource<Int, Favourite>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM favourite " +
            "WHERE packageName = :packageName AND source = :source)"
    )
    suspend fun isFavourite(packageName: String, source: AppSource = AppSource.PLAY): Boolean

    @Query("DELETE FROM favourite WHERE packageName = :packageName AND source = :source")
    suspend fun delete(packageName: String, source: AppSource = AppSource.PLAY)

    @Query("DELETE FROM favourite")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM favourite")
    suspend fun count(): Int
}
