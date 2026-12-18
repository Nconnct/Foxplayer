package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SeriesDao {
    @Query("SELECT * FROM series ORDER BY createdAt DESC")
    fun observeAllSeries(): Flow<List<SeriesEntity>>

    @Transaction
    @Query("SELECT * FROM series ORDER BY canonicalTitle ASC")
    fun observeAllSeriesWithEpisodes(): Flow<List<SeriesWithItems>>

    @Transaction
    @Query("SELECT * FROM series WHERE id = :seriesId")
    fun observeSeriesWithEpisodes(seriesId: Long): Flow<SeriesWithItems?>

    @Query("SELECT * FROM series WHERE slug = :slug LIMIT 1")
    suspend fun getBySlug(slug: String): SeriesEntity?

    @Query("SELECT * FROM series WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SeriesEntity?

    @Query("SELECT canonicalTitle FROM series")
    suspend fun getAllCanonicalTitles(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeries(series: SeriesEntity): Long

    @Update
    suspend fun updateSeries(series: SeriesEntity)

    @Query("DELETE FROM series WHERE id NOT IN (SELECT DISTINCT seriesId FROM media_items WHERE seriesId IS NOT NULL)")
    suspend fun pruneOrphanSeries()
}

@Dao
interface MediaItemDao {
    @Transaction
    @Query("SELECT * FROM media_items WHERE isUnsorted = 0 ORDER BY id DESC")
    fun observeAllSortedMedia(): Flow<List<MediaItemWithFiles>>

    @Transaction
    @Query("SELECT * FROM media_items WHERE mediaType = 'movie' AND isUnsorted = 0 ORDER BY displayTitle ASC")
    fun observeMovies(): Flow<List<MediaItemWithFiles>>

    @Transaction
    @Query("SELECT * FROM media_items WHERE isUnsorted = 1 ORDER BY id DESC")
    fun observeUnsortedMedia(): Flow<List<MediaItemWithFiles>>

    @Transaction
    @Query("SELECT * FROM media_items WHERE resumePositionMs > 5000 AND (durationMs = 0 OR resumePositionMs < durationMs * 0.94) ORDER BY lastWatchedAt DESC LIMIT 20")
    fun observeContinueWatching(): Flow<List<MediaItemWithFiles>>

    @Transaction
    @Query("SELECT * FROM media_items WHERE id = :itemId")
    fun observeItemWithFiles(itemId: Long): Flow<MediaItemWithFiles?>

    @Transaction
    @Query("SELECT * FROM media_items WHERE id = :itemId")
    suspend fun getItemWithFiles(itemId: Long): MediaItemWithFiles?

    @Query("SELECT * FROM media_items WHERE canonicalKey = :canonicalKey LIMIT 1")
    suspend fun getByCanonicalKey(canonicalKey: String): MediaItemEntity?

    @Transaction
    @Query("SELECT * FROM media_items WHERE id IN (SELECT mediaItemId FROM media_files GROUP BY mediaItemId HAVING COUNT(*) > 1)")
    fun observeDuplicateItems(): Flow<List<MediaItemWithFiles>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaItem(item: MediaItemEntity): Long

    @Update
    suspend fun updateMediaItem(item: MediaItemEntity)

    @Query("UPDATE media_items SET resumePositionMs = :posMs, durationMs = :durMs, lastWatchedAt = :watchedAt WHERE id = :itemId")
    suspend fun updateWatchProgress(itemId: Long, posMs: Long, durMs: Long, watchedAt: Long)

    @Query("SELECT * FROM media_items WHERE mediaType = 'movie' AND isUnsorted = 0 AND (posterUrl IS NULL OR posterUrl = '')")
    suspend fun getMoviesNeedingArtwork(): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE seriesId = :seriesId AND (backdropUrl IS NULL OR backdropUrl = '' OR episodeTitle IS NULL)")
    suspend fun getEpisodesNeedingStills(seriesId: Long): List<MediaItemEntity>

    @Query("DELETE FROM media_items WHERE id = :itemId")
    suspend fun deleteById(itemId: Long)

    @Query("DELETE FROM media_items WHERE id NOT IN (SELECT DISTINCT mediaItemId FROM media_files)")
    suspend fun pruneEmptyMediaItems()
}

@Dao
interface MediaFileDao {
    @Query("SELECT * FROM media_files WHERE sourcePath = :sourcePath LIMIT 1")
    suspend fun getBySourcePath(sourcePath: String): MediaFileEntity?

    @Query("SELECT * FROM media_files WHERE mediaItemId = :mediaItemId")
    suspend fun getFilesForItem(mediaItemId: Long): List<MediaFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaFile(file: MediaFileEntity): Long

    @Query("UPDATE media_files SET isPrimary = (id = :primaryFileId), isHidden = (id != :primaryFileId) WHERE mediaItemId = :mediaItemId")
    suspend fun setPrimaryFileForItem(mediaItemId: Long, primaryFileId: Long)

    @Query("DELETE FROM media_files WHERE id = :fileId")
    suspend fun deleteFileById(fileId: Long)

    @Query("DELETE FROM media_files WHERE sourcePath = :sourcePath")
    suspend fun deleteBySourcePath(sourcePath: String)
}

@Dao
interface UserOverrideDao {
    @Query("SELECT * FROM user_overrides")
    suspend fun getAllOverrides(): List<UserOverrideEntity>

    @Query("SELECT * FROM user_overrides WHERE canonicalKey = :key LIMIT 1")
    suspend fun getOverride(key: String): UserOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverride(override: UserOverrideEntity)
}

@Dao
interface MatchCacheDao {
    @Query("SELECT * FROM match_cache WHERE normalizedQuery = :query LIMIT 1")
    suspend fun getCachedMatch(query: String): MatchCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMatch(match: MatchCacheEntity)

    @Query("DELETE FROM match_cache")
    suspend fun clearCache()
}

@Dao
interface ScanFolderDao {
    @Query("SELECT * FROM scan_folders ORDER BY lastScannedAt DESC")
    fun observeFolders(): Flow<List<ScanFolderEntity>>

    @Query("SELECT * FROM scan_folders")
    suspend fun getAllFolders(): List<ScanFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: ScanFolderEntity)

    @Query("DELETE FROM scan_folders WHERE uriString = :uriString")
    suspend fun deleteFolder(uriString: String)
}

@Dao
interface MediaServerDao {
    @Query("SELECT * FROM media_servers ORDER BY lastSyncedAt DESC")
    fun observeServers(): Flow<List<MediaServerEntity>>

    @Query("SELECT * FROM media_servers")
    suspend fun getAllServers(): List<MediaServerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServer(server: MediaServerEntity): Long

    @Query("DELETE FROM media_servers WHERE id = :serverId")
    suspend fun deleteServer(serverId: Long)
}

@Database(
    entities = [
        SeriesEntity::class,
        MediaItemEntity::class,
        MediaFileEntity::class,
        UserOverrideEntity::class,
        MatchCacheEntity::class,
        ScanFolderEntity::class,
        MediaServerEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class FoxDatabase : RoomDatabase() {
    abstract fun seriesDao(): SeriesDao
    abstract fun mediaItemDao(): MediaItemDao
    abstract fun mediaFileDao(): MediaFileDao
    abstract fun userOverrideDao(): UserOverrideDao
    abstract fun matchCacheDao(): MatchCacheDao
    abstract fun scanFolderDao(): ScanFolderDao
    abstract fun mediaServerDao(): MediaServerDao

    companion object {
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE series ADD COLUMN country TEXT")
                db.execSQL("ALTER TABLE series ADD COLUMN releaseDate TEXT")
                db.execSQL("ALTER TABLE series ADD COLUMN certification TEXT")
                db.execSQL("ALTER TABLE media_items ADD COLUMN country TEXT")
                db.execSQL("ALTER TABLE media_items ADD COLUMN releaseDate TEXT")
                db.execSQL("ALTER TABLE media_items ADD COLUMN certification TEXT")
                db.execSQL("ALTER TABLE match_cache ADD COLUMN country TEXT")
                db.execSQL("ALTER TABLE match_cache ADD COLUMN releaseDate TEXT")
                db.execSQL("ALTER TABLE match_cache ADD COLUMN certification TEXT")
            }
        }
    }
}
