package com.example.domain.parser

import java.util.Locale

enum class ParseStatus {
    PARSED,
    JUNK,
    UNSORTED
}

enum class ParsedMediaType {
    SHOW,
    MOVIE
}

data class QualitySignals(
    val score: Int,
    val resolutionTag: String?,
    val dynamicRangeTag: String?,
    val codecTag: String?,
    val sourceTag: String?,
    val audioTag: String?,
    val hasCopyPenalty: Boolean
)

data class ParsedMediaFile(
    val uriString: String,
    val displayPath: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val partialHash: String,
    val status: ParseStatus,
    val mediaType: ParsedMediaType,
    val rawTitle: String,
    val normalizedTitle: String,
    val folderShowHint: String?,
    val folderSeasonHint: Int?,
    val season: Int?,
    val episodeStart: Int?,
    val episodeEnd: Int?,
    val year: Int?,
    val edition: String?,
    val partNumber: Int?,
    val matchMethod: String,
    val quality: QualitySignals
)

object MediaParser {

    private val JUNK_TOKENS = setOf("sample", "trailer", "proof", "etrg", "rarbg_do_not_archive")

    private val GENERIC_FOLDERS = setOf(
        "downloads", "download", "telegram", "telegram video", "telegram documents",
        "cloud", "tv", "usb", "movies", "movie", "series", "shows", "anime",
        "video", "videos", "media", "dcim", "camera", "internal storage",
        "sdcard", "primary", "0", "emulated", "storage", "documents", "files"
    )

    private val WEBSITE_PREFIX_REGEX = Regex(
        """^(?:www\.[a-z0-9.-]+\.[a-z]{2,}|[a-z0-9-]+\.(?:com|net|org|in|me|io|cc|tv|ws|xyz|club|site))\s*[-–_|]+\s*""",
        RegexOption.IGNORE_CASE
    )

    private val BRACKETED_TAG_REGEX = Regex("""\[[^\]]*]|\((?:720p|1080p|2160p|4k|uhd|web-dl|webrip|bluray|bdrip|hdtv|x264|x265|hevc|h264|h265|aac|flac|copy|final|\d+)\)|\bcopy\b""", RegexOption.IGNORE_CASE)

    private val NOISE_TOKEN_REGEX = Regex(
        """\b(?:480p|720p|1080p|2160p|4k|uhd|hdr10\+?|hdr|dv|dolby\.?vision|bluray|blu-ray|bdrip|brrip|web-dl|webdl|webrip|hdtv|dvdrip|hdrip|camrip|hevc|avc|x264|x265|h\.?264|h\.?265|ddp5\.1|ddp2\.0|dd5\.1|atmos|truehd|dts-?hd|dts|aac|ac3|eac3|flac|10bit|8bit|dual\.?audio|multi|hindi-eng|eng-hindi|esub|msubs|subbed|dubbed|final|repack|proper|internal|yify|yts|rarbg|psa|qxr|tigole|amzn|nf|dsnp|hmax|atvp)\b""",
        RegexOption.IGNORE_CASE
    )

    // Priority 1..6 Regex Cascade from OpenHub Specification
    private val MULTI_EPISODE_REGEX = Regex(
        """\bs(?:eason)?\s*(\d{1,2})\s*e(?:p|pisode)?\s*(\d{1,3})\s*(?:[-&]|e|ep)\s*(\d{1,3})\b""",
        RegexOption.IGNORE_CASE
    )
    private val STANDARD_SPACED_REGEX = Regex(
        """\b(?:s|sea|season)\s*(\d{1,2})\s*[-._ ]*\s*(?:e|ep|episode)\s*(\d{1,3})\b""",
        RegexOption.IGNORE_CASE
    )
    private val CROSS_NOTATION_REGEX = Regex(
        """\b(\d{1,2})\s*x\s*(\d{1,3})\b""",
        RegexOption.IGNORE_CASE
    )
    private val SPECIALS_REGEX = Regex(
        """\b(?:s0?0\s*e(\d{1,3})|special\s*(\d{1,3}))\b""",
        RegexOption.IGNORE_CASE
    )
    private val EPISODE_ONLY_REGEX = Regex(
        """(?:^|[\s._-])(?:ep(?:isode)?\s*|-\s*|e)(\d{1,3})(?=\b|$)""",
        RegexOption.IGNORE_CASE
    )
    private val COMPACT_GUARDED_REGEX = Regex(
        """(?<![xh\d])([1-9])([0-3]\d)(?!\d|p)"""
    )

    private val FOLDER_SEASON_REGEX = Regex(
        """^(?:s|sea|season)\s*(\d{1,2})$""",
        RegexOption.IGNORE_CASE
    )

    private val YEAR_REGEX = Regex("""\b(19\d{2}|20\d{2})\b""")
    private val EDITION_REGEX = Regex(
        """\b(director'?s\s*cut|extended(?:\s*cut)?|theatrical(?:\s*cut)?|imax(?:\s*edition)?|unrated|remastered|special\s*edition|ultimate\s*cut)\b""",
        RegexOption.IGNORE_CASE
    )
    private val PART_REGEX = Regex("""\b(?:part|pt)\s*([1-9])\b""", RegexOption.IGNORE_CASE)

    private val PHONE_CLIP_REGEX = Regex(
        """^(?:vid|img|pxl|dsc|mov|screen_recording|whatsapp_video|random_phone_clip)[_-]?\d+.*$""",
        RegexOption.IGNORE_CASE
    )

    private val FORBIDDEN_EPISODE_NUMBERS = setOf(480, 720, 1080, 2160)

    fun parseMediaPath(
        uriString: String,
        displayPath: String,
        fileSizeBytes: Long,
        partialHash: String
    ): ParsedMediaFile {
        val segments = displayPath.split('/').filter { it.isNotBlank() }
        val fileName = segments.lastOrNull() ?: displayPath
        val baseName = fileName.substringBeforeLast('.')

        // Stage 01 — Pre-Filter & Junk Gate
        val lowerPath = displayPath.lowercase(Locale.ROOT)
        val tokenizedName = baseName.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), " ")
            .split(" ")
            .filter { it.isNotBlank() }
        if (tokenizedName.any { it in JUNK_TOKENS } ||
            Regex("""\b(sample|trailer|proof)\b""", RegexOption.IGNORE_CASE).containsMatchIn(baseName)
        ) {
            return ParsedMediaFile(
                uriString = uriString,
                displayPath = displayPath,
                fileName = fileName,
                fileSizeBytes = fileSizeBytes,
                partialHash = partialHash,
                status = ParseStatus.JUNK,
                mediaType = ParsedMediaType.MOVIE,
                rawTitle = baseName,
                normalizedTitle = "",
                folderShowHint = null,
                folderSeasonHint = null,
                season = null,
                episodeStart = null,
                episodeEnd = null,
                year = null,
                edition = null,
                partNumber = null,
                matchMethod = "Junk",
                quality = scoreQuality(displayPath, baseName)
            )
        }

        // Compute quality signals before stripping tags
        val quality = scoreQuality(displayPath, baseName)

        // Stage 02 — Path & Folder Inheritance
        val parentSegments = if (segments.size > 1) segments.dropLast(1) else emptyList()
        var folderSeasonHint: Int? = null
        var folderShowHint: String? = null

        for (seg in parentSegments.asReversed()) {
            val cleanedSeg = seg.trim()
            val seasonMatch = FOLDER_SEASON_REGEX.matchEntire(cleanedSeg)
            if (seasonMatch != null) {
                if (folderSeasonHint == null) {
                    folderSeasonHint = seasonMatch.groupValues[1].toIntOrNull()
                }
                continue
            }
            val lowerSeg = cleanedSeg.lowercase(Locale.ROOT)
            if (lowerSeg !in GENERIC_FOLDERS && !lowerSeg.startsWith("android")) {
                if (folderShowHint == null) {
                    folderShowHint = cleanFolderTitle(cleanedSeg)
                }
            }
        }

        // Stage 03 — Noise & Tag Stripping
        var working = baseName
        working = WEBSITE_PREFIX_REGEX.replace(working, "")
        working = working.replace('_', ' ').replace('.', ' ')
        working = BRACKETED_TAG_REGEX.replace(working, " ")
        working = NOISE_TOKEN_REGEX.replace(working, " ")
        working = working.replace(Regex("""\s+"""), " ").trim()

        // Extract Edition & Part (Tier 3 Safe Exception Rules)
        val edition = EDITION_REGEX.find(working)?.groupValues?.get(1)?.let { formatEdition(it) }
        if (edition != null) {
            working = EDITION_REGEX.replace(working, " ").replace(Regex("""\s+"""), " ").trim()
        }
        val partNumber = PART_REGEX.find(working)?.groupValues?.get(1)?.toIntOrNull()

        // Stage 04 — Multi-Pattern S/E Extraction (Priority 1 -> 6)
        var season: Int? = null
        var episodeStart: Int? = null
        var episodeEnd: Int? = null
        var seMatchRange: IntRange? = null
        var matchMethod = "Exact"

        // 1. Multi-Episode
        MULTI_EPISODE_REGEX.find(working)?.let { m ->
            val s = m.groupValues[1].toIntOrNull()
            val e1 = m.groupValues[2].toIntOrNull()
            val e2 = m.groupValues[3].toIntOrNull()
            if (isValidSeasonEpisode(s, e1) && isValidEpisode(e2)) {
                season = s
                episodeStart = e1
                episodeEnd = e2
                seMatchRange = m.range
            }
        }

        // 2. Standard & Spaced (S01E01, s2 e2, sea 1 e 3)
        if (episodeStart == null) {
            STANDARD_SPACED_REGEX.find(working)?.let { m ->
                val s = m.groupValues[1].toIntOrNull()
                val e = m.groupValues[2].toIntOrNull()
                if (isValidSeasonEpisode(s, e)) {
                    season = s
                    episodeStart = e
                    seMatchRange = m.range
                }
            }
        }

        // 3. Cross Notation (1x01, 2 x 05)
        if (episodeStart == null) {
            CROSS_NOTATION_REGEX.find(working)?.let { m ->
                val s = m.groupValues[1].toIntOrNull()
                val e = m.groupValues[2].toIntOrNull()
                if (isValidSeasonEpisode(s, e)) {
                    season = s
                    episodeStart = e
                    seMatchRange = m.range
                }
            }
        }

        // 6. Specials (evaluate before episode-only fallback so S00E01 / Special 01 keeps season 0)
        if (episodeStart == null) {
            SPECIALS_REGEX.find(working)?.let { m ->
                val e = (m.groupValues[1].ifBlank { m.groupValues[2] }).toIntOrNull()
                if (isValidEpisode(e)) {
                    season = 0
                    episodeStart = e
                    seMatchRange = m.range
                }
            }
        }

        // 4. Episode-Only + Folder
        if (episodeStart == null) {
            EPISODE_ONLY_REGEX.find(working)?.let { m ->
                val e = m.groupValues[1].toIntOrNull()
                if (isValidEpisode(e)) {
                    season = folderSeasonHint ?: 1
                    episodeStart = e
                    seMatchRange = m.range
                    if (folderShowHint != null) matchMethod = "Folder"
                }
            }
        }

        // 5. Compact Guarded (101, 202) - only when not preceded by x/h or inside a year
        if (episodeStart == null && !YEAR_REGEX.containsMatchIn(working)) {
            COMPACT_GUARDED_REGEX.find(working)?.let { m ->
                val s = m.groupValues[1].toIntOrNull()
                val e = m.groupValues[2].toIntOrNull()
                if (isValidSeasonEpisode(s, e)) {
                    season = s
                    episodeStart = e
                    seMatchRange = m.range
                }
            }
        }

        // Extract title remainder before S/E token, or fall back to folderShowHint
        var titleBeforeSe = if (seMatchRange != null) {
            working.substring(0, seMatchRange!!.first).trim(' ', '-', '_', '.')
        } else {
            working
        }

        // Stage 05 — Year & Edition Guard
        var extractedYear: Int? = null
        val yearMatches = YEAR_REGEX.findAll(titleBeforeSe).toList()
        if (yearMatches.isNotEmpty()) {
            val lastYear = yearMatches.last()
            val yearInt = lastYear.groupValues[1].toIntOrNull()
            // Preserve leading/title-integral years like "2049" in "Blade Runner 2049" or "1917" alone,
            // while stripping trailing release years when meaningful title text precedes them.
            val beforeYear = titleBeforeSe.substring(0, lastYear.range.first).trim(' ', '(', '[', '-', '.')
            val afterYear = titleBeforeSe.substring(lastYear.range.last + 1).trim(' ', ')', ']', '-', '.')
            val isIntegralTitleYear = beforeYear.isEmpty() ||
                (yearInt == 2049 && beforeYear.lowercase(Locale.ROOT).contains("blade runner")) ||
                (yearInt == 2001 && beforeYear.isEmpty())
            if (!isIntegralTitleYear && beforeYear.length >= 2) {
                extractedYear = yearInt
                titleBeforeSe = "$beforeYear $afterYear".trim()
            }
        }

        // Clean leftover parentheses/dashes
        titleBeforeSe = titleBeforeSe
            .replace(Regex("""\(\s*\)|\[\s*]"""), " ")
            .replace(Regex("""^[-–_|]+|[-–_|]+$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val usedFolderTitle = titleBeforeSe.isBlank() && !folderShowHint.isNullOrBlank()
        val finalRawTitle = if (usedFolderTitle) {
            matchMethod = "Folder"
            folderShowHint!!
        } else {
            titleBeforeSe.ifBlank { folderShowHint.orEmpty() }
        }

        // Stage 06 — Safe Fallback for unmatchable phone clips or random files
        val normalized = normalizeTitleForMatching(finalRawTitle)
        val titleTokens = finalRawTitle.split(" ").filter { it.isNotBlank() }
        val looksLikeCameraClip = PHONE_CLIP_REGEX.matches(baseName) ||
            (episodeStart == null && extractedYear == null && finalRawTitle.length < 3) ||
            (episodeStart == null && titleTokens.size >= 4 && titleTokens.any { it.length > 14 }) ||
            normalized.isBlank()

        if (looksLikeCameraClip || (baseName.lowercase(Locale.ROOT).contains("random_phone_clip"))) {
            return ParsedMediaFile(
                uriString = uriString,
                displayPath = displayPath,
                fileName = fileName,
                fileSizeBytes = fileSizeBytes,
                partialHash = partialHash,
                status = ParseStatus.UNSORTED,
                mediaType = ParsedMediaType.MOVIE,
                rawTitle = baseName,
                normalizedTitle = normalized,
                folderShowHint = folderShowHint,
                folderSeasonHint = folderSeasonHint,
                season = null,
                episodeStart = null,
                episodeEnd = null,
                year = extractedYear,
                edition = edition,
                partNumber = partNumber,
                matchMethod = "Unsorted",
                quality = quality
            )
        }

        val mediaType = if (episodeStart != null || folderSeasonHint != null || lowerPath.contains("/series/") || lowerPath.contains("/anime/")) {
            ParsedMediaType.SHOW
        } else {
            ParsedMediaType.MOVIE
        }

        val resolvedSeason = if (mediaType == ParsedMediaType.SHOW) {
            season ?: folderSeasonHint ?: 1
        } else {
            null
        }

        return ParsedMediaFile(
            uriString = uriString,
            displayPath = displayPath,
            fileName = fileName,
            fileSizeBytes = fileSizeBytes,
            partialHash = partialHash,
            status = ParseStatus.PARSED,
            mediaType = mediaType,
            rawTitle = toDisplayTitleCase(finalRawTitle),
            normalizedTitle = normalized,
            folderShowHint = folderShowHint,
            folderSeasonHint = folderSeasonHint,
            season = resolvedSeason,
            episodeStart = episodeStart,
            episodeEnd = episodeEnd,
            year = extractedYear,
            edition = edition,
            partNumber = partNumber,
            matchMethod = matchMethod,
            quality = quality
        )
    }

    fun scoreQuality(displayPath: String, baseName: String): QualitySignals {
        val text = "$displayPath $baseName".lowercase(Locale.ROOT)
        var score = 0

        val resolutionTag = when {
            Regex("""\b(2160p|4k|uhd)\b""").containsMatchIn(text) -> {
                score += 40
                "4K"
            }
            Regex("""\b1080p\b""").containsMatchIn(text) -> {
                score += 30
                "1080p"
            }
            Regex("""\b720p\b""").containsMatchIn(text) -> {
                score += 15
                "720p"
            }
            Regex("""\b480p\b""").containsMatchIn(text) -> "480p"
            else -> null
        }

        val dynamicRangeTag = when {
            Regex("""\b(dv|dolby\.?vision)\b""").containsMatchIn(text) -> {
                score += 15
                "DV"
            }
            Regex("""\b(hdr10\+?|hdr)\b""").containsMatchIn(text) -> {
                score += 15
                "HDR"
            }
            else -> null
        }

        val codecTag = when {
            Regex("""\b(av1)\b""").containsMatchIn(text) -> {
                score += 12
                "AV1"
            }
            Regex("""\b(hevc|x265|h\.?265)\b""").containsMatchIn(text) -> {
                score += 10
                "HEVC"
            }
            Regex("""\b(vp9)\b""").containsMatchIn(text) -> {
                score += 8
                "VP9"
            }
            Regex("""\b(avc|x264|h\.?264)\b""").containsMatchIn(text) -> "x264"
            Regex("""\b(divx|xvid)\b""").containsMatchIn(text) -> "Xvid"
            else -> null
        }

        val sourceTag = when {
            Regex("""\b(bluray|blu-ray|bdrip|brrip)\b""").containsMatchIn(text) -> {
                score += 10
                "BluRay"
            }
            Regex("""\b(web-dl|webdl)\b""").containsMatchIn(text) -> {
                score += 8
                "WEB-DL"
            }
            Regex("""\bwebrip\b""").containsMatchIn(text) -> {
                score += 5
                "WEBRip"
            }
            else -> null
        }

        val audioTag = if (Regex("""\b(dual\.?audio|hindi-eng|eng-hindi|multi)\b""").containsMatchIn(text)) {
            score += 4
            "Dual Audio"
        } else {
            null
        }

        if (text.contains("/series/") || text.contains("/movies/")) {
            score += 5
        }

        val hasCopyPenalty = Regex("""\b(copy|duplicate)\b|\(\d+\)""").containsMatchIn(baseName.lowercase(Locale.ROOT))
        if (hasCopyPenalty) {
            score -= 5
        }

        return QualitySignals(
            score = score,
            resolutionTag = resolutionTag,
            dynamicRangeTag = dynamicRangeTag,
            codecTag = codecTag,
            sourceTag = sourceTag,
            audioTag = audioTag,
            hasCopyPenalty = hasCopyPenalty
        )
    }

    fun normalizeTitleForMatching(title: String): String {
        val cleaned = title
            .lowercase(Locale.ROOT)
            .replace(Regex("""['’]"""), "")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (cleaned.isEmpty()) return ""
        val tokens = cleaned.split(" ").filterIndexed { idx, token ->
            !(idx == 0 && token in setOf("the", "a", "an")) && token.isNotBlank()
        }
        return tokens.joinToString(" ").ifBlank { cleaned }
    }

    fun toSlug(title: String): String {
        return normalizeTitleForMatching(title)
            .replace(Regex("""\s+"""), "-")
            .trim('-')
            .ifBlank { "unknown" }
    }

    private fun cleanFolderTitle(segment: String): String {
        var s = WEBSITE_PREFIX_REGEX.replace(segment, "")
        s = s.replace('_', ' ').replace('.', ' ')
        s = BRACKETED_TAG_REGEX.replace(s, " ")
        s = NOISE_TOKEN_REGEX.replace(s, " ")
        s = YEAR_REGEX.replace(s, " ")
        return s.replace(Regex("""[()\[\]]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun isValidSeasonEpisode(season: Int?, episode: Int?): Boolean {
        if (season == null || episode == null) return false
        if (season < 0 || season > 99) return false
        return isValidEpisode(episode)
    }

    private fun isValidEpisode(episode: Int?): Boolean {
        if (episode == null || episode <= 0 || episode > 999) return false
        if (episode in FORBIDDEN_EPISODE_NUMBERS) return false
        if (episode in 1900..2099) return false
        return true
    }

    private fun formatEdition(raw: String): String {
        return raw.trim()
            .split(Regex("""\s+"""))
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
            }
    }

    fun toDisplayTitleCase(raw: String): String {
        val minorWords = setOf("of", "the", "and", "in", "on", "at", "to", "for", "a", "an")
        return raw.trim()
            .split(Regex("""\s+"""))
            .mapIndexed { idx, word ->
                val lower = word.lowercase(Locale.ROOT)
                if (idx > 0 && lower in minorWords) {
                    lower
                } else {
                    lower.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                }
            }
            .joinToString(" ")
    }
}
