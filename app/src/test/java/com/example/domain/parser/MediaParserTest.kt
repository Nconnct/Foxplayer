package com.example.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaParserTest {

    @Test
    fun `stage 1 drops sample and trailer clips`() {
        val sample = MediaParser.parseMediaPath("u1", "/Movies/Inception/sample.mkv", 10_000L, "h1")
        val trailer = MediaParser.parseMediaPath("u2", "/Downloads/Dune.2021.Trailer.1080p.mp4", 5_000L, "h2")
        assertEquals(ParseStatus.JUNK, sample.status)
        assertEquals(ParseStatus.JUNK, trailer.status)
    }

    @Test
    fun `stage 2 inherits show and season from folder path`() {
        val parsed = MediaParser.parseMediaPath("u1", "/Breaking Bad/Season 1/e1.mkv", 500_000_000L, "h1")
        assertEquals(ParseStatus.PARSED, parsed.status)
        assertEquals(ParsedMediaType.SHOW, parsed.mediaType)
        assertEquals("Breaking Bad", parsed.rawTitle)
        assertEquals(1, parsed.season)
        assertEquals(1, parsed.episodeStart)
        assertEquals("Folder", parsed.matchMethod)
    }

    @Test
    fun `stage 4 and 5 protect 2049 title year and extract trailing release year`() {
        val bladeRunner = MediaParser.parseMediaPath(
            "u1",
            "/Movies/Blade.Runner.2049.2017.2160p.HDR.BluRay.x265.mkv",
            8_000_000_000L,
            "h1"
        )
        assertEquals(ParseStatus.PARSED, bladeRunner.status)
        assertEquals(ParsedMediaType.MOVIE, bladeRunner.mediaType)
        assertTrue(bladeRunner.rawTitle.contains("2049"))
        assertEquals(2017, bladeRunner.year)
        assertEquals("4K", bladeRunner.quality.resolutionTag)
        assertEquals("HDR", bladeRunner.quality.dynamicRangeTag)
        assertEquals("HEVC", bladeRunner.quality.codecTag)
    }

    @Test
    fun `stage 6 isolates random phone clips into unsorted shelf`() {
        val clip = MediaParser.parseMediaPath("u1", "/DCIM/random_phone_clip_9281.mp4", 42_000_000L, "h1")
        assertEquals(ParseStatus.UNSORTED, clip.status)
    }

    @Test
    fun `fuzzy matcher merges typos and acronyms into canonical series cluster`() {
        val f1 = MediaParser.parseMediaPath("u1", "/Series/Breaking.Bad.S01E01.1080p.mkv", 1_000L, "h1")
        val f2 = MediaParser.parseMediaPath("u2", "/Downloads/braking bd s2 e2 720p.mkv", 900L, "h2")
        val f3 = MediaParser.parseMediaPath("u3", "/Telegram/BB.S01E02.WEB-DL.mkv", 800L, "h3")

        val clusters = FuzzySeriesMatcher.clusterSeriesFiles(listOf(f1, f2, f3))
        assertEquals(1, clusters.size)
        assertEquals("Breaking Bad", clusters.first().canonicalTitle)
        assertEquals(3, clusters.first().members.size)
    }

    @Test
    fun `deduplicator groups quality variants and honors user overrides`() {
        val low = MediaParser.parseMediaPath("uri_720", "/Downloads/Inception.2010.720p.WEBRip.mkv", 700_000L, "h_low")
        val high = MediaParser.parseMediaPath("uri_4k", "/Movies/Inception.2010.2160p.HDR.BluRay.x265.mkv", 4_000_000L, "h_high")
        val part1 = MediaParser.parseMediaPath("uri_pt1", "/Movies/Dune.Part.1.2021.1080p.mkv", 2_000_000L, "h_p1")
        val part2 = MediaParser.parseMediaPath("uri_pt2", "/Movies/Dune.Part.2.2024.1080p.mkv", 2_100_000L, "h_p2")

        val groups = Deduplicator.deduplicate(
            parsedFiles = listOf(low, high, part1, part2),
            seriesClusters = emptyList(),
            userOverrides = mapOf("movie:inception:2010" to "uri_720")
        )
        assertEquals(3, groups.size)
        val inception = groups.first { it.canonicalKey == "movie:inception:2010" }
        assertEquals(2, inception.variants.size)
        val primary = inception.variants.first { it.isPrimary }
        assertEquals("uri_720", primary.parsed.uriString)
    }
}
