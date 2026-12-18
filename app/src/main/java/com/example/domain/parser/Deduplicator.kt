package com.example.domain.parser

import java.util.Locale

data class DeduplicatedVariant(
    val parsed: ParsedMediaFile,
    val canonicalKey: String,
    val isPrimary: Boolean,
    val isHidden: Boolean
)

data class LogicalMediaGroup(
    val canonicalKey: String,
    val mediaType: ParsedMediaType,
    val seriesSlug: String?,
    val canonicalSeriesTitle: String?,
    val displayTitle: String,
    val season: Int?,
    val episodeStart: Int?,
    val episodeEnd: Int?,
    val year: Int?,
    val edition: String?,
    val variants: List<DeduplicatedVariant>
)

object Deduplicator {

    /**
     * Builds Tier-2 Canonical Logical Key while preserving Tier-3 Safe Exception Rules:
     * - Part 1 vs Part 2 are never merged
     * - Specials (S00E01) remain distinct from Season 1+
     * - Distinct Editions (Director's Cut vs Theatrical) stay separate
     */
    fun buildCanonicalKey(
        file: ParsedMediaFile,
        canonicalSeriesSlug: String? = null
    ): String {
        val editionSuffix = file.edition?.let { ":${MediaParser.toSlug(it)}" }.orEmpty()
        val partSuffix = file.partNumber?.let { ":pt$it" }.orEmpty()

        return if (file.mediaType == ParsedMediaType.SHOW) {
            val slug = canonicalSeriesSlug ?: MediaParser.toSlug(file.rawTitle)
            val s = file.season ?: 1
            val eStart = file.episodeStart ?: 1
            val eRange = if (file.episodeEnd != null && file.episodeEnd != eStart) {
                "e%02d-e%02d".format(Locale.US, eStart, file.episodeEnd)
            } else {
                "e%02d".format(Locale.US, eStart)
            }
            "show:$slug:s%02d$eRange$partSuffix$editionSuffix".format(Locale.US, s)
        } else {
            val slug = MediaParser.toSlug(file.rawTitle)
            val yearToken = file.year?.toString() ?: "unknown"
            "movie:$slug:$yearToken$partSuffix$editionSuffix"
        }
    }

    /**
     * Executes 3-Tier Deduplication:
     * - Tier 1: Exact binary partial fingerprint matches merge even if filenames differ
     * - Tier 2: Canonical Logical Key groups 720p/1080p/4K/copy variants into 1 logical item
     * - Tier 3: Safe Exception Rules + user_overrides guarantee manual choice always wins
     */
    fun deduplicate(
        parsedFiles: List<ParsedMediaFile>,
        seriesClusters: List<SeriesCluster>,
        userOverrides: Map<String, String>
    ): List<LogicalMediaGroup> {
        val fileToCluster = mutableMapOf<String, SeriesCluster>()
        for (cluster in seriesClusters) {
            for (member in cluster.members) {
                fileToCluster[member.uriString] = cluster
            }
        }

        // Map each valid parsed file to its canonical key
        val groupedByKey = linkedMapOf<String, MutableList<Pair<ParsedMediaFile, SeriesCluster?>>>()
        val partialHashToCanonicalKey = mutableMapOf<String, String>()

        for (file in parsedFiles) {
            if (file.status != ParseStatus.PARSED) continue

            val cluster = fileToCluster[file.uriString]
            val logicalKey = buildCanonicalKey(file, cluster?.canonicalSlug)

            // Tier 1: Binary Partial Fingerprint check (if non-empty hash already mapped to a key of same media type)
            val effectiveKey = if (file.partialHash.isNotBlank() && partialHashToCanonicalKey.containsKey(file.partialHash)) {
                val existingKey = partialHashToCanonicalKey.getValue(file.partialHash)
                if (existingKey.startsWith(if (file.mediaType == ParsedMediaType.SHOW) "show:" else "movie:")) {
                    existingKey
                } else {
                    logicalKey
                }
            } else {
                if (file.partialHash.isNotBlank()) {
                    partialHashToCanonicalKey[file.partialHash] = logicalKey
                }
                logicalKey
            }

            groupedByKey.getOrPut(effectiveKey) { mutableListOf() }.add(file to cluster)
        }

        return groupedByKey.map { (key, entries) ->
            val forcedPath = userOverrides[key]
            val sortedEntries = entries.sortedWith(
                compareByDescending<Pair<ParsedMediaFile, SeriesCluster?>> { it.first.quality.score }
                    .thenByDescending { it.first.fileSizeBytes }
            )

            val hasForcedMatch = forcedPath != null && sortedEntries.any { it.first.uriString == forcedPath }

            val variants = sortedEntries.mapIndexed { index, (parsed, _) ->
                val isPrimary = if (hasForcedMatch) {
                    parsed.uriString == forcedPath
                } else {
                    index == 0
                }
                DeduplicatedVariant(
                    parsed = parsed,
                    canonicalKey = key,
                    isPrimary = isPrimary,
                    isHidden = !isPrimary
                )
            }

            val rep = sortedEntries.first().first
            val cluster = sortedEntries.firstNotNullOfOrNull { it.second }
            val displayTitle = if (rep.mediaType == ParsedMediaType.SHOW) {
                val baseSeries = cluster?.canonicalTitle ?: rep.rawTitle
                val s = rep.season ?: 1
                val e1 = rep.episodeStart ?: 1
                val eStr = if (rep.episodeEnd != null && rep.episodeEnd != e1) {
                    "S%02dE%02d-E%02d".format(Locale.US, s, e1, rep.episodeEnd)
                } else {
                    "S%02dE%02d".format(Locale.US, s, e1)
                }
                "$baseSeries • $eStr"
            } else {
                buildString {
                    append(rep.rawTitle)
                    rep.partNumber?.let { append(" Part $it") }
                    rep.edition?.let { append(" ($it)") }
                }
            }

            LogicalMediaGroup(
                canonicalKey = key,
                mediaType = rep.mediaType,
                seriesSlug = cluster?.canonicalSlug ?: if (rep.mediaType == ParsedMediaType.SHOW) MediaParser.toSlug(rep.rawTitle) else null,
                canonicalSeriesTitle = cluster?.canonicalTitle ?: if (rep.mediaType == ParsedMediaType.SHOW) rep.rawTitle else null,
                displayTitle = displayTitle,
                season = rep.season,
                episodeStart = rep.episodeStart,
                episodeEnd = rep.episodeEnd,
                year = rep.year,
                edition = rep.edition,
                variants = variants
            )
        }
    }
}
