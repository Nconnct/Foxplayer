package com.example.data.remote

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PosterEnrichmentParserTest {

    private val service = PosterEnrichmentService()

    @Test
    fun `formatIsoDate converts yyyy-mm-dd cleanly`() {
        assertEquals("12/19/2017", service.formatIsoDate("2017-12-19"))
        assertEquals("4/29/2025", service.formatIsoDate("2025-04-29T00:00:00Z"))
        assertNull(service.formatIsoDate(""))
        assertNull(service.formatIsoDate(null))
    }

    @Test
    fun `parseTvMazeShowJson extracts poster, background, country, episodes, and stills`() {
        val sampleJson = JSONObject(
            """
            {
              "id": 269,
              "name": "Peaky Blinders",
              "genres": ["Drama", "Crime", "History"],
              "premiered": "2013-09-12",
              "rating": { "average": 8.5 },
              "network": { "country": { "name": "United Kingdom" } },
              "image": {
                "medium": "https://static.tvmaze.com/uploads/images/medium_portrait/48/122213.jpg",
                "original": "https://static.tvmaze.com/uploads/images/original_untouched/48/122213.jpg"
              },
              "summary": "<p>A gangster family epic set in <b>1919</b> Birmingham.</p>",
              "_embedded": {
                "images": [
                  {
                    "type": "background",
                    "resolutions": {
                      "original": { "url": "https://static.tvmaze.com/uploads/images/original_untouched/200/500123.jpg" }
                    }
                  }
                ],
                "episodes": [
                  {
                    "season": 4,
                    "number": 5,
                    "name": "The Duel",
                    "summary": "<p>Tommy prepares for confrontation.</p>",
                    "image": {
                      "original": "https://static.tvmaze.com/uploads/images/original_untouched/138/346100.jpg"
                    }
                  },
                  {
                    "season": 4,
                    "number": 6,
                    "name": "The Company",
                    "summary": "<p>The night of the big fight.</p>",
                    "image": {
                      "medium": "https://static.tvmaze.com/uploads/images/medium_landscape/138/346101.jpg"
                    }
                  }
                ]
              }
            }
            """.trimIndent()
        )

        val result = service.parseTvMazeShowJson(sampleJson, fallbackTitle = "peaky blinders")
        assertEquals("Peaky Blinders", result.canonicalTitle)
        assertEquals("https://static.tvmaze.com/uploads/images/original_untouched/48/122213.jpg", result.posterUrl)
        assertEquals("https://static.tvmaze.com/uploads/images/original_untouched/200/500123.jpg", result.backdropUrl)
        assertEquals("United Kingdom", result.country)
        assertEquals("9/12/2013", result.releaseDate)
        assertEquals(2013, result.year)
        assertEquals("Drama,Crime", result.genres)
        assertEquals("TV-MA", result.certification)
        assertEquals("A gangster family epic set in 1919 Birmingham.", result.overview)
        assertEquals("tvmaze:269", result.providerId)

        val ep5 = result.episodeMap[4 to 5]
        val ep6 = result.episodeMap[4 to 6]
        assertNotNull(ep5)
        assertNotNull(ep6)
        assertEquals("The Duel", ep5?.title)
        assertEquals("https://static.tvmaze.com/uploads/images/original_untouched/138/346100.jpg", ep5?.stillUrl)
        assertEquals("The Company", ep6?.title)
        assertEquals("https://static.tvmaze.com/uploads/images/medium_landscape/138/346101.jpg", ep6?.stillUrl)
    }

    @Test
    fun `parseImdbSuggestionJson selects matching movie and upgrades poster URL`() {
        val imdbJson = JSONObject(
            """
            {
              "d": [
                {
                  "id": "tt10872600",
                  "l": "Spider-Man: No Way Home",
                  "qid": "movie",
                  "y": 2021,
                  "i": {
                    "imageUrl": "https://m.media-amazon.com/images/M/MV5BZWMyYzFjYTYt._V1_.jpg"
                  }
                },
                {
                  "id": "tt9999999",
                  "l": "Spider-Man Behind the Scenes",
                  "qid": "tvSeries",
                  "y": 2021,
                  "i": {
                    "imageUrl": "https://m.media-amazon.com/images/M/OTHER._V1_.jpg"
                  }
                }
              ]
            }
            """.trimIndent()
        )

        val movie = service.parseImdbSuggestionJson(
            json = imdbJson,
            fallbackTitle = "Spider-Man: No Way Home",
            wantSeries = false,
            year = 2021
        )
        assertNotNull(movie)
        assertEquals("Spider-Man: No Way Home", movie?.canonicalTitle)
        assertEquals(2021, movie?.year)
        assertTrue(movie?.posterUrl?.endsWith("._V1_FMjpg_UX1000_.jpg") == true)
        assertEquals("imdb:tt10872600", movie?.providerId)
    }

    @Test
    fun `parseImdbJsonLdObject extracts official IMDb rating, certification, genres, and UX1000 poster`() {
        val jsonLd = JSONObject(
            """
            {
              "@type": "TVSeries",
              "name": "True Detective",
              "image": "https://m.media-amazon.com/images/M/MV5BNTEz._V1_.jpg",
              "contentRating": "TV-MA",
              "datePublished": "2014-01-12",
              "genre": ["Crime", "Drama", "Mystery"],
              "description": "Seasonal anthology series following police investigations.",
              "aggregateRating": {
                "ratingValue": 8.9
              }
            }
            """.trimIndent()
        )

        val parsed = service.parseImdbJsonLdObject(jsonLd, imdbId = "tt2356777", fallbackTitle = "True Detective")
        assertNotNull(parsed)
        assertEquals("True Detective", parsed?.canonicalTitle)
        assertEquals(8.9, parsed?.rating ?: 0.0, 0.01)
        assertEquals("TV-MA", parsed?.certification)
        assertEquals("1/12/2014", parsed?.releaseDate)
        assertEquals("Crime,Drama,Mystery", parsed?.genres)
        assertEquals("https://m.media-amazon.com/images/M/MV5BNTEz._V1_FMjpg_UX1000_.jpg", parsed?.posterUrl)
        assertEquals("imdb:tt2356777", parsed?.providerId)
    }
}
