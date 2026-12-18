package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface FoxRoute {
    @Serializable
    data object Home : FoxRoute

    @Serializable
    data object Files : FoxRoute

    @Serializable
    data object Servers : FoxRoute

    @Serializable
    data object Settings : FoxRoute

    @Serializable
    data class Search(val initialQuery: String? = null) : FoxRoute

    @Serializable
    data object AddStorage : FoxRoute

    @Serializable
    data object Cleanup : FoxRoute

    @Serializable
    data class MovieDetail(val mediaItemId: Long) : FoxRoute

    @Serializable
    data class SeriesDetail(val seriesId: Long) : FoxRoute

    @Serializable
    data class Player(val mediaItemId: Long, val overrideFileUri: String? = null) : FoxRoute
}
