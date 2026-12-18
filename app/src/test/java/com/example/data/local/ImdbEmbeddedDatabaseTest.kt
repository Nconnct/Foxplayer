package com.example.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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
class ImdbEmbeddedDatabaseTest {

    private fun createDb(): ImdbEmbeddedDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return ImdbEmbeddedDatabase(context = context)
    }

    @Test
    fun `embedded imdb_catalog asset loads rich global catalog`() {
        val db = createDb()
        assertTrue("Expected >= 80 embedded IMDb entries, got ${db.size()}", db.size() >= 80)
        assertNotNull(db.findById("tt2442560"))
        assertEquals("Peaky Blinders", db.findById("tt2442560")?.title)
    }

    @Test
    fun `findBestMatch resolves abbreviations, typos, and direct IMDb IDs offline`() {
        val db = createDb()

        val directId = db.findBestMatch(
            queryTitle = "unknown movie",
            displayPath = "/Movies/Film [tt10872600]/video.mkv"
        )
        assertEquals("Spider-Man: No Way Home", directId?.entry?.title)
        assertEquals("ImdbId", directId?.matchSource)

        val acronym = db.findBestMatch(queryTitle = "bb", mediaTypeHint = "show")
        assertEquals("Breaking Bad", acronym?.entry?.title)
        assertEquals("tt0903747", acronym?.entry?.imdbId)

        val typo = db.findBestMatch(queryTitle = "Interstelar", mediaTypeHint = "movie")
        assertEquals("Interstellar", typo?.entry?.title)

        val anime = db.findBestMatch(queryTitle = "aot", mediaTypeHint = "anime")
        assertEquals("Attack on Titan", anime?.entry?.title)

        val regional = db.findBestMatch(queryTitle = "Kottukkaali Featurettes", mediaTypeHint = "show")
        assertEquals("Kottukkaali", regional?.entry?.title)
    }

    @Test
    fun `findBestMatch rejects unrelated random strings`() {
        val db = createDb()
        val miss = db.findBestMatch(queryTitle = "xyzzq random family picnic video")
        assertNull(miss)
    }
}
