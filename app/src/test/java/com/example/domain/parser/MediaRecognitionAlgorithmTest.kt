package com.example.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaRecognitionAlgorithmTest {

    @Test
    fun `extractImdbId finds tt id in filenames and folder paths`() {
        assertEquals("tt0903747", MediaRecognitionAlgorithm.extractImdbId("Breaking.Bad.tt0903747.1080p.mkv"))
        assertEquals("tt10872600", MediaRecognitionAlgorithm.extractImdbId("/Movies/Spider-Man [TT10872600]/movie.mp4"))
        assertNull(MediaRecognitionAlgorithm.extractImdbId("Peaky.Blinders.S04E06.mkv"))
    }

    @Test
    fun `hybrid similarity handles typos, acronyms, and camelCase robustly`() {
        val typoScore = MediaRecognitionAlgorithm.computeHybridSimilarity(
            query = "Braking Bd",
            candidateTitle = "Breaking Bad",
            aliases = listOf("bb")
        )
        assertTrue("Expected high score for typo 'Braking Bd', got $typoScore", typoScore >= 0.78)

        val acronymScore = MediaRecognitionAlgorithm.computeHybridSimilarity(
            query = "tdk",
            candidateTitle = "The Dark Knight"
        )
        assertTrue("Expected acronym 'tdk' to match The Dark Knight, got $acronymScore", acronymScore >= 0.80)

        val camelScore = MediaRecognitionAlgorithm.computeHybridSimilarity(
            query = "SpiderMan No Way Home",
            candidateTitle = "Spider-Man: No Way Home",
            queryYear = 2021,
            candidateYear = 2021
        )
        assertTrue("Expected >= 0.90 for SpiderMan No Way Home, got $camelScore", camelScore >= 0.90)
    }

    @Test
    fun `year mismatch penalizes wrong candidate`() {
        val exactYear = MediaRecognitionAlgorithm.computeHybridSimilarity(
            query = "Dune",
            candidateTitle = "Dune",
            queryYear = 2021,
            candidateYear = 2021
        )
        val wrongYear = MediaRecognitionAlgorithm.computeHybridSimilarity(
            query = "Dune",
            candidateTitle = "Dune",
            queryYear = 2021,
            candidateYear = 1984
        )
        assertTrue("Exact year ($exactYear) should outrank 1984 ($wrongYear)", exactYear > wrongYear + 0.2)
    }
}
