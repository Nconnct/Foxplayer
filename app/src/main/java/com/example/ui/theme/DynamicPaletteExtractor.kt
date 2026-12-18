package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import com.example.ui.components.FoxImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Immutable
data class MediaPalette(
    val backdropSurface: Color,
    val backdropDeep: Color,
    val cardTint: Color,
    val accentColor: Color,
    val secondaryOrb: Color,
    val pillFill: Color,
    val onPillFill: Color
)

object DefaultMediaPalettes {
    val Dark = MediaPalette(
        backdropSurface = Color(0xFF14161D),
        backdropDeep = Color(0xFF0E0E12),
        cardTint = Color(0x9C20232E),
        accentColor = NetflixCrimson,
        secondaryOrb = FoxAmber,
        pillFill = Color(0xFFECEEF3),
        onPillFill = Color(0xFF13151B)
    )

    val Light = MediaPalette(
        backdropSurface = Color(0xFFF3F5FA),
        backdropDeep = Color(0xFFE7ECF6),
        cardTint = Color(0xD8FFFFFF),
        accentColor = NetflixCrimson,
        secondaryOrb = FoxAmberLightTheme,
        pillFill = Color(0xFF181A22),
        onPillFill = Color.White
    )
}

val LocalDynamicMediaPalette = compositionLocalOf { DefaultMediaPalettes.Dark }

object DynamicPaletteExtractor {
    private val cache = LruCache<String, MediaPalette>(64)
    private val seedCache = LruCache<String, MediaPalette>(64)

    fun getCached(url: String?, isDark: Boolean): MediaPalette? {
        if (url.isNullOrBlank()) return null
        return cache.get("$url|$isDark")
    }

    suspend fun extractFromUrl(
        context: Context,
        imageUrl: String?,
        isDark: Boolean
    ): MediaPalette? {
        if (imageUrl.isNullOrBlank()) return null
        val cacheKey = "$imageUrl|$isDark"
        cache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val loader = FoxImageLoader.get(context)
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(48, 72)
                    .precision(Precision.INEXACT)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request)
                if (result is SuccessResult) {
                    val bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return@withContext null
                    val palette = withContext(Dispatchers.Default) {
                        extractPaletteFromBitmap(bitmap, isDark)
                    }
                    cache.put(cacheKey, palette)
                    palette
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    /**
     * Pure pixel-sampling color quantizer producing PlayStation-OS / VidHub-grade cinema palettes:
     * - Monochrome posters (e.g. True Detective) preserve neutral charcoal-slate without fake hue bleed.
     * - Rich warm/cool posters (e.g. Peaky Blinders olive-bronze, Eternaut icy-slate, Spider-Man crimson-blue,
     *   Kottukkaali terracotta-rust) yield deep atmospheric backdrop surfaces and crisp contrasting accents.
     */
    fun extractPaletteFromBitmap(bitmap: Bitmap, isDark: Boolean): MediaPalette {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return if (isDark) DefaultMediaPalettes.Dark else DefaultMediaPalettes.Light

        val stepX = (w / 18).coerceAtLeast(1)
        val stepY = (h / 22).coerceAtLeast(1)

        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var sampleCount = 0L

        // Also sample lower 25% seam for seamless hero-to-screen gradient matching
        var lowerRSum = 0L
        var lowerGSum = 0L
        var lowerBSum = 0L
        var lowerCount = 0L

        var bestVibrantRgb = 0
        var bestVibrantScore = -1f

        val bucketCounts = HashMap<Int, Int>()
        val bucketRGB = HashMap<Int, LongArray>()
        val hsl = FloatArray(3)

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val pixel = bitmap.getPixel(x, y)
                val alpha = (pixel ushr 24) and 0xFF
                if (alpha >= 180) {
                    val r = (pixel ushr 16) and 0xFF
                    val g = (pixel ushr 8) and 0xFF
                    val b = pixel and 0xFF

                    ColorUtils.RGBToHSL(r, g, b, hsl)
                    val sat = hsl[1]
                    val lum = hsl[2]

                    rSum += r
                    gSum += g
                    bSum += b
                    sampleCount++

                    if (y >= (h * 0.65f).toInt()) {
                        lowerRSum += r
                        lowerGSum += g
                        lowerBSum += b
                        lowerCount++
                    }

                    // Quantize into 24-step buckets (filtering extreme near-white/near-black clipping)
                    if (lum in 0.08f..0.90f) {
                        val key = ((r / 24) shl 10) or ((g / 24) shl 5) or (b / 24)
                        bucketCounts[key] = (bucketCounts[key] ?: 0) + 1
                        val acc = bucketRGB.getOrPut(key) { LongArray(3) }
                        acc[0] += r
                        acc[1] += g
                        acc[2] += b
                    }

                    // Vibrant accent score: favors saturated, medium-bright pixels
                    val vibScore = sat * 2.2f + (1f - abs(lum - 0.54f)) * 0.9f
                    if (sat > 0.22f && lum in 0.24f..0.78f && vibScore > bestVibrantScore) {
                        bestVibrantScore = vibScore
                        bestVibrantRgb = pixel
                    }
                }
                x += stepX
            }
            y += stepY
        }

        if (sampleCount == 0L) return if (isDark) DefaultMediaPalettes.Dark else DefaultMediaPalettes.Light

        // Find dominant non-extreme bucket (preferring mildly colored tones when image has color)
        var dominantKey: Int? = null
        var dominantScore = -1.0
        for ((key, count) in bucketCounts) {
            val acc = bucketRGB[key] ?: continue
            val ar = (acc[0] / count).toInt()
            val ag = (acc[1] / count).toInt()
            val ab = (acc[2] / count).toInt()
            ColorUtils.RGBToHSL(ar, ag, ab, hsl)
            val chromaBoost = 1.0 + hsl[1] * 0.85
            val score = count * chromaBoost
            if (score > dominantScore) {
                dominantScore = score
                dominantKey = key
            }
        }

        val domRgb = if (dominantKey != null) {
            val count = bucketCounts[dominantKey]!!.toLong()
            val acc = bucketRGB[dominantKey]!!
            Triple((acc[0] / count).toInt(), (acc[1] / count).toInt(), (acc[2] / count).toInt())
        } else {
            Triple((rSum / sampleCount).toInt(), (gSum / sampleCount).toInt(), (bSum / sampleCount).toInt())
        }

        // Blend 65% dominant mood + 35% lower artwork edge for seamless hero fade
        val baseR = if (lowerCount > 0) ((domRgb.first * 0.65f) + (lowerRSum / lowerCount * 0.35f)).toInt() else domRgb.first
        val baseG = if (lowerCount > 0) ((domRgb.second * 0.65f) + (lowerGSum / lowerCount * 0.35f)).toInt() else domRgb.second
        val baseB = if (lowerCount > 0) ((domRgb.third * 0.65f) + (lowerBSum / lowerCount * 0.35f)).toInt() else domRgb.third

        val baseHsl = FloatArray(3)
        ColorUtils.RGBToHSL(baseR, baseG, baseB, baseHsl)

        val vibHsl = FloatArray(3)
        if (bestVibrantScore > 0f) {
            ColorUtils.colorToHSL(bestVibrantRgb, vibHsl)
        } else {
            vibHsl[0] = baseHsl[0]
            vibHsl[1] = baseHsl[1]
            vibHsl[2] = baseHsl[2]
        }

        return buildPaletteFromHsl(baseHsl, vibHsl, isDark)
    }

    /**
     * Generates a tasteful deterministic fallback palette while artwork loads or offline.
     */
    fun seedPaletteForTitle(title: String?, isDark: Boolean): MediaPalette {
        if (title.isNullOrBlank()) return if (isDark) DefaultMediaPalettes.Dark else DefaultMediaPalettes.Light
        val key = "${title.lowercase()}|$isDark"
        seedCache.get(key)?.let { return it }
        val h = (abs(title.lowercase().hashCode()) % 360).toFloat()
        val baseHsl = floatArrayOf(h, 0.28f, 0.24f)
        val vibHsl = floatArrayOf((h + 18f) % 360f, 0.62f, 0.58f)
        return buildPaletteFromHsl(baseHsl, vibHsl, isDark).also { seedCache.put(key, it) }
    }

    private fun buildPaletteFromHsl(
        baseHsl: FloatArray,
        vibHsl: FloatArray,
        isDark: Boolean
    ): MediaPalette {
        val isMonochrome = baseHsl[1] < 0.08f && vibHsl[1] < 0.14f

        if (isDark) {
            val surfaceSat = if (isMonochrome) 0.03f else baseHsl[1].coerceIn(0.14f, 0.44f)
            val surfaceLum = if (isMonochrome) 0.27f else baseHsl[2].coerceIn(0.20f, 0.30f)

            val deepSat = if (isMonochrome) 0.03f else (surfaceSat * 0.92f).coerceIn(0.12f, 0.42f)
            val deepLum = (surfaceLum * 0.78f).coerceIn(0.14f, 0.24f)

            val cardLum = (surfaceLum * 0.86f).coerceIn(0.17f, 0.27f)

            val accentSat = if (isMonochrome) 0.08f else vibHsl[1].coerceIn(0.55f, 0.88f)
            val accentLum = if (isMonochrome) 0.78f else vibHsl[2].coerceIn(0.54f, 0.72f)

            val orb2Hue = (baseHsl[0] + 35f) % 360f
            val orb2Sat = if (isMonochrome) 0.04f else surfaceSat.coerceIn(0.20f, 0.50f)

            val backdropSurface = Color(ColorUtils.HSLToColor(floatArrayOf(baseHsl[0], surfaceSat, surfaceLum)))
            val backdropDeep = Color(ColorUtils.HSLToColor(floatArrayOf(baseHsl[0], deepSat, deepLum)))
            val cardBase = Color(ColorUtils.HSLToColor(floatArrayOf(baseHsl[0], deepSat, cardLum)))
            val accent = Color(ColorUtils.HSLToColor(floatArrayOf(vibHsl[0], accentSat, accentLum)))
            val secondaryOrb = Color(ColorUtils.HSLToColor(floatArrayOf(orb2Hue, orb2Sat, 0.42f)))

            // Frosted light-tinted pill button matching reference screenshots
            val pillFill = Color(ColorUtils.HSLToColor(floatArrayOf(baseHsl[0], if (isMonochrome) 0.03f else 0.14f, 0.90f)))
            val onPillFill = Color(ColorUtils.HSLToColor(floatArrayOf(baseHsl[0], if (isMonochrome) 0.04f else 0.22f, 0.12f)))

            return MediaPalette(
                backdropSurface = backdropSurface,
                backdropDeep = backdropDeep,
                cardTint = cardBase.copy(alpha = 0.78f),
                accentColor = accent,
                secondaryOrb = secondaryOrb,
                pillFill = pillFill,
                onPillFill = onPillFill
            )
        } else {
            val surfaceSat = if (isMonochrome) 0.03f else baseHsl[1].coerceIn(0.10f, 0.26f)
            val surfaceLum = 0.92f
            val deepLum = 0.87f
            val accentSat = if (isMonochrome) 0.12f else vibHsl[1].coerceIn(0.58f, 0.84f)
            val accentLum = if (isMonochrome) 0.28f else vibHsl[2].coerceIn(0.36f, 0.48f)

            val backdropSurface = Color(ColorUtils.HSLToColor(floatArrayOf(baseHsl[0], surfaceSat, surfaceLum)))
            val backdropDeep = Color(ColorUtils.HSLToColor(floatArrayOf(baseHsl[0], surfaceSat, deepLum)))
            val accent = Color(ColorUtils.HSLToColor(floatArrayOf(vibHsl[0], accentSat, accentLum)))
            val secondaryOrb = Color(ColorUtils.HSLToColor(floatArrayOf((baseHsl[0] + 30f) % 360f, surfaceSat, 0.74f)))
            val pillFill = Color(ColorUtils.HSLToColor(floatArrayOf(baseHsl[0], if (isMonochrome) 0.04f else 0.24f, 0.18f)))

            return MediaPalette(
                backdropSurface = backdropSurface,
                backdropDeep = backdropDeep,
                cardTint = Color(0xD8FFFFFF),
                accentColor = accent,
                secondaryOrb = secondaryOrb,
                pillFill = pillFill,
                onPillFill = Color.White
            )
        }
    }
}

@Composable
fun rememberAnimatedMediaPalette(
    imageUrl: String?,
    titleSeed: String? = null,
    isDark: Boolean = FoxTheme.colors.isDark,
    fallbackPalette: MediaPalette? = null
): MediaPalette {
    val context = LocalContext.current
    val baseFallback = fallbackPalette ?: remember(titleSeed, isDark) {
        if (!imageUrl.isNullOrBlank()) {
            DynamicPaletteExtractor.getCached(imageUrl, isDark)
                ?: DynamicPaletteExtractor.seedPaletteForTitle(titleSeed, isDark)
        } else {
            DynamicPaletteExtractor.seedPaletteForTitle(titleSeed, isDark)
        }
    }

    var targetPalette by remember(imageUrl, titleSeed, isDark) {
        mutableStateOf(
            DynamicPaletteExtractor.getCached(imageUrl, isDark) ?: baseFallback
        )
    }

    LaunchedEffect(imageUrl, isDark) {
        if (!imageUrl.isNullOrBlank()) {
            val extracted = DynamicPaletteExtractor.extractFromUrl(context, imageUrl, isDark)
            if (extracted != null) {
                targetPalette = extracted
            }
        } else {
            targetPalette = baseFallback
        }
    }

    val animSpec = remember { tween<Color>(durationMillis = 340, easing = androidx.compose.animation.core.FastOutSlowInEasing) }
    val backdropSurface by animateColorAsState(targetPalette.backdropSurface, animSpec, label = "dyn_surface")
    val backdropDeep by animateColorAsState(targetPalette.backdropDeep, animSpec, label = "dyn_deep")
    val cardTint by animateColorAsState(targetPalette.cardTint, animSpec, label = "dyn_card")
    val accentColor by animateColorAsState(targetPalette.accentColor, animSpec, label = "dyn_accent")
    val secondaryOrb by animateColorAsState(targetPalette.secondaryOrb, animSpec, label = "dyn_orb2")
    val pillFill by animateColorAsState(targetPalette.pillFill, animSpec, label = "dyn_pill")
    val onPillFill by animateColorAsState(targetPalette.onPillFill, animSpec, label = "dyn_onpill")

    return MediaPalette(
        backdropSurface = backdropSurface,
        backdropDeep = backdropDeep,
        cardTint = cardTint,
        accentColor = accentColor,
        secondaryOrb = secondaryOrb,
        pillFill = pillFill,
        onPillFill = onPillFill
    )
}
