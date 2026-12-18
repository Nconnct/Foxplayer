package com.example

import android.content.Context
import androidx.room.Room
import com.example.ai.AiRecognitionRepository
import com.example.data.local.FoxDatabase
import com.example.data.local.ImdbEmbeddedDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.MediaServerClient
import com.example.data.remote.PosterEnrichmentService
import com.example.data.repository.LibraryRepository
import com.example.data.scanner.SafMediaScanner
import com.example.data.scanner.VideoFrameThumbnailer

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: FoxDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            FoxDatabase::class.java,
            "foxplayer.db"
        )
            .addMigrations(FoxDatabase.MIGRATION_2_3)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val scanner: SafMediaScanner by lazy {
        SafMediaScanner(appContext)
    }

    val thumbnailer: VideoFrameThumbnailer by lazy {
        VideoFrameThumbnailer(appContext)
    }

    val imdbDatabase: ImdbEmbeddedDatabase by lazy {
        ImdbEmbeddedDatabase(appContext)
    }

    val aiRepository: AiRecognitionRepository by lazy {
        AiRecognitionRepository()
    }

    val posterService: PosterEnrichmentService by lazy {
        PosterEnrichmentService()
    }

    val mediaServerClient: MediaServerClient by lazy {
        MediaServerClient()
    }

    val libraryRepository: LibraryRepository by lazy {
        LibraryRepository(
            db = database,
            scanner = scanner,
            thumbnailer = thumbnailer,
            imdbDb = imdbDatabase,
            aiRepo = aiRepository,
            posterService = posterService,
            serverClient = mediaServerClient,
            settingsDataStore = settingsDataStore
        )
    }

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun get(context: Context): AppContainer {
            return instance ?: synchronized(this) {
                instance ?: AppContainer(context).also { instance = it }
            }
        }
    }
}
