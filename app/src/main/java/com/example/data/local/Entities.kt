package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "series",
    indices = [Index(value = ["slug"], unique = true)]
)
data class SeriesEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slug: String,
    val canonicalTitle: String,
    val mediaType: String = "show", // "show" | "anime"
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val overview: String? = null,
    val genres: String? = null,
    val year: Int? = null,
    val rating: Double? = null,
    val country: String? = null,
    val releaseDate: String? = null,
    val certification: String? = null,
    val providerId: String? = null, // e.g. "tmdb:1396", "anilist:151807", "tvmaze:169"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "media_items",
    foreignKeys = [
        ForeignKey(
            entity = SeriesEntity::class,
            parentColumns = ["id"],
            childColumns = ["seriesId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["canonicalKey"], unique = true),
        Index(value = ["seriesId"])
    ]
)
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaType: String, // "show" | "movie"
    val seriesId: Long? = null,
    val season: Int? = null,
    val episodeStart: Int? = null,
    val episodeEnd: Int? = null,
    val year: Int? = null,
    val edition: String? = null,
    val canonicalKey: String, // e.g. "show:breaking-bad:s01e01" or "movie:inception:2010"
    val displayTitle: String,
    val episodeTitle: String? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val overview: String? = null,
    val genres: String? = null,
    val rating: Double? = null,
    val country: String? = null,
    val releaseDate: String? = null,
    val certification: String? = null,
    val resumePositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastWatchedAt: Long = 0L,
    val isUnsorted: Boolean = false,
    val aiRecognized: Boolean = false,
    val providerId: String? = null
)

@Entity(
    tableName = "media_files",
    foreignKeys = [
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sourcePath"], unique = true),
        Index(value = ["mediaItemId"])
    ]
)
data class MediaFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaItemId: Long,
    val sourcePath: String, // SAF URI string
    val displayPath: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val partialHash: String,
    val qualityScore: Int = 0,
    val resolutionTag: String? = null,
    val dynamicRangeTag: String? = null,
    val codecTag: String? = null,
    val sourceTag: String? = null,
    val audioTag: String? = null,
    val isPrimary: Boolean = false,
    val isHidden: Boolean = true,
    val matchMethod: String = "Exact", // "Exact" | "Folder" | "Acronym" | "Fuzzy" | "Cluster" | "AI"
    val matchConfidence: Double = 1.0
)

@Entity(tableName = "user_overrides")
data class UserOverrideEntity(
    @PrimaryKey val canonicalKey: String,
    val forcedPrimaryPath: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "match_cache",
    indices = [Index(value = ["seriesId"])]
)
data class MatchCacheEntity(
    @PrimaryKey val normalizedQuery: String,
    val seriesId: Long? = null,
    val canonicalTitle: String,
    val mediaType: String, // "movie" | "show" | "anime"
    val year: Int? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val overview: String? = null,
    val genres: String? = null,
    val rating: Double? = null,
    val country: String? = null,
    val releaseDate: String? = null,
    val certification: String? = null,
    val providerId: String? = null,
    val confidence: Double
)

@Entity(tableName = "scan_folders")
data class ScanFolderEntity(
    @PrimaryKey val uriString: String,
    val displayName: String,
    val lastScannedAt: Long = System.currentTimeMillis(),
    val fileCount: Int = 0
)

@Entity(tableName = "media_servers")
data class MediaServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val serverType: String, // "JELLYFIN" | "EMBY" | "PLEX" | "WEBDAV" | "HTTP"
    val baseUrl: String,
    val username: String = "",
    val secret: String = "",
    val authToken: String = "",
    val lastSyncedAt: Long = System.currentTimeMillis(),
    val itemCount: Int = 0
)

data class MediaItemWithFiles(
    @Embedded val item: MediaItemEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "mediaItemId"
    )
    val files: List<MediaFileEntity>,
    @Relation(
        parentColumn = "seriesId",
        entityColumn = "id"
    )
    val series: SeriesEntity?
) {
    val primaryFile: MediaFileEntity?
        get() = files.firstOrNull { it.isPrimary } ?: files.maxByOrNull { it.qualityScore }

    val variantCount: Int
        get() = files.size
}

data class SeriesWithItems(
    @Embedded val series: SeriesEntity,
    @Relation(
        entity = MediaItemEntity::class,
        parentColumn = "id",
        entityColumn = "seriesId"
    )
    val episodes: List<MediaItemWithFiles>
)
