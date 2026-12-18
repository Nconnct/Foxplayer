package com.example.ui.theme

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DynamicPaletteExtractorTest {

    private fun solidBitmap(colorInt: Int, width: Int = 36, height: Int = 44): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(colorInt)
        return bmp
    }

    @Test
    fun `warm olive bitmap produces warm bronze-olive dark cinema backdrop`() {
        val bmp = solidBitmap(AndroidColor.rgb(122, 116, 72)) // Peaky Blinders olive-khaki
        val palette = DynamicPaletteExtractor.extractPaletteFromBitmap(bmp, isDark = true)

        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.backdropSurface.toArgb(), hsl)
        // Olive/yellow-green hue lies in ~35..80 degrees, muted cinema darkness
        assertTrue("Expected warm olive hue, got ${hsl[0]}", hsl[0] in 30f..85f)
        assertTrue("Expected dark cinema luminance, got ${hsl[2]}", hsl[2] in 0.16f..0.34f)
    }

    @Test
    fun `cool steel blue bitmap produces slate-blue theme`() {
        val bmp = solidBitmap(AndroidColor.rgb(58, 95, 128)) // The Eternaut icy slate
        val palette = DynamicPaletteExtractor.extractPaletteFromBitmap(bmp, isDark = true)

        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.backdropSurface.toArgb(), hsl)
        assertTrue("Expected steel-blue hue, got ${hsl[0]}", hsl[0] in 185f..235f)
        assertTrue("Expected discernible saturation, got ${hsl[1]}", hsl[1] >= 0.12f)
    }

    @Test
    fun `crimson red bitmap produces vibrant red accent for spider-man`() {
        val bmp = solidBitmap(AndroidColor.rgb(184, 28, 36))
        val palette = DynamicPaletteExtractor.extractPaletteFromBitmap(bmp, isDark = true)

        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.accentColor.toArgb(), hsl)
        assertTrue("Expected red hue near 0 or 360, got ${hsl[0]}", hsl[0] <= 20f || hsl[0] >= 340f)
        assertTrue("Expected rich accent saturation, got ${hsl[1]}", hsl[1] >= 0.50f)
    }

    @Test
    fun `monochrome gray bitmap preserves neutral stone-slate without hue bleed`() {
        val bmp = solidBitmap(AndroidColor.rgb(104, 104, 104)) // True Detective monochrome
        val palette = DynamicPaletteExtractor.extractPaletteFromBitmap(bmp, isDark = true)

        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.backdropSurface.toArgb(), hsl)
        assertTrue("Expected near-zero saturation on monochrome art, got ${hsl[1]}", hsl[1] <= 0.06f)
    }

    @Test
    fun `light mode produces bright pastel tinted surface`() {
        val bmp = solidBitmap(AndroidColor.rgb(168, 46, 32))
        val palette = DynamicPaletteExtractor.extractPaletteFromBitmap(bmp, isDark = false)

        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.backdropSurface.toArgb(), hsl)
        assertTrue("Expected light surface luminance >= 0.85, got ${hsl[2]}", hsl[2] >= 0.85f)
    }
}
