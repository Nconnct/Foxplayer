package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface FoxRoute {
    @Serializable
    data object Home : FoxRoute

    @Serializable
    data object Search : FoxRoute

    @Serializable
    data object Cleanup : FoxRoute

    @Serializable
    data object Settings : FoxRoute

    @Serializable
    data class MovieDetail(val mediaItemId: Long) : FoxRoute

    @Serializable
    data class SeriesDetail(val seriesId: Long) : FoxRoute

    @Serializable
    data class Player(val mediaItemId: Long, val overrideFileUri: String? = null) : FoxRoute
}
