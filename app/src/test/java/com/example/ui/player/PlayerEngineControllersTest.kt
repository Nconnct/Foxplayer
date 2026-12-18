package com.example.ui.player

import com.example.data.local.DecoderMode
import com.example.data.local.EqualizerPreset
import com.example.data.local.PictureColorProfile
import com.example.data.local.PictureQualityMode
import com.example.data.local.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerEngineControllersTest {

    private data class FakeCodec(
        val name: String,
        val hw: Boolean,
        val sw: Boolean
    )

    @Test
    fun `computeLoudnessGainMb scales linearly up to 300 percent and clamps bounds`() {
        assertEquals(0, computeLoudnessGainMb(100))
        assertEquals(500, computeLoudnessGainMb(150))
        assertEquals(1000, computeLoudnessGainMb(200))
        assertEquals(1500, computeLoudnessGainMb(250))
        assertEquals(2000, computeLoudnessGainMb(300))

        // Out-of-bounds clamping
        assertEquals(0, computeLoudnessGainMb(50))
        assertEquals(2000, computeLoudnessGainMb(450))
    }

    @Test
    fun `isSoftwareCodecDescriptor identifies vendor HW vs Google Android SW codecs`() {
        assertFalse(isSoftwareCodecDescriptor("c2.qti.hevc.decoder", hardwareAcceleratedFlag = true, softwareOnlyFlag = false))
        assertTrue(isSoftwareCodecDescriptor("c2.android.hevc.decoder", hardwareAcceleratedFlag = false, softwareOnlyFlag = true))
        assertTrue(isSoftwareCodecDescriptor("OMX.google.h264.decoder", hardwareAcceleratedFlag = false, softwareOnlyFlag = false))
        assertTrue(isSoftwareCodecDescriptor("c2.ffmpeg.vp9.decoder", hardwareAcceleratedFlag = false, softwareOnlyFlag = false))
    }

    @Test
    fun `prioritizeCodecList orders HW first in HW mode and SW first in SW mode`() {
        val codecs = listOf(
            FakeCodec("c2.android.avc.decoder", hw = false, sw = true),
            FakeCodec("c2.qti.avc.decoder", hw = true, sw = false),
            FakeCodec("OMX.google.h264.decoder", hw = false, sw = false)
        )

        val hwOrder = prioritizeCodecList(codecs, DecoderMode.HW, hardwareAccelerationEnabled = true) {
            isSoftwareCodecDescriptor(it.name, it.hw, it.sw)
        }
        assertEquals("c2.qti.avc.decoder", hwOrder.first().name)

        val swOrder = prioritizeCodecList(codecs, DecoderMode.SW, hardwareAccelerationEnabled = true) {
            isSoftwareCodecDescriptor(it.name, it.hw, it.sw)
        }
        assertEquals("c2.android.avc.decoder", swOrder.first().name)

        // When hardware acceleration switch is turned off, SW wins even if mode was AUTO
        val accelDisabledOrder = prioritizeCodecList(codecs, DecoderMode.AUTO, hardwareAccelerationEnabled = false) {
            isSoftwareCodecDescriptor(it.name, it.hw, it.sw)
        }
        assertEquals("c2.android.avc.decoder", accelDisabledOrder.first().name)
    }

    @Test
    fun `equalizer presets and band mapping respect range limits`() {
        EqualizerPreset.entries.forEach { preset ->
            assertEquals("Preset ${preset.name} must have 5 bands", 5, preset.bandLevelsMb.size)
            preset.bandLevelsMb.forEach { level ->
                assertTrue(level in -1200..1200)
            }
        }

        val bassBands = EqualizerPreset.BASS_BOOST.bandLevelsMb
        val hwFiveBands = mapUiBandsToHardwareBands(bassBands, hwBandCount = 5, minLevelMb = -1500, maxLevelMb = 1500)
        assertEquals(listOf<Short>(900, 650, 150, 0, -100), hwFiveBands)

        // Clamping when hardware range is narrower (-600..600)
        val clampedBands = mapUiBandsToHardwareBands(listOf(1200, 0, -1200, 300, 0), hwBandCount = 5, minLevelMb = -600, maxLevelMb = 600)
        assertEquals(listOf<Short>(600, 0, -600, 300, 0), clampedBands)
    }

    @Test
    fun `user settings defaults enable hardware acceleration and maximum picture quality`() {
        val defaults = UserSettings()
        assertTrue(defaults.hardwareAccelerationEnabled)
        assertEquals(DecoderMode.AUTO, defaults.decoderMode)
        assertEquals(PictureQualityMode.MAXIMUM, defaults.pictureQualityMode)
        assertEquals(100, defaults.volumeBoostPercent)
        assertNull(buildPictureColorMatrix(PictureColorProfile.ORIGINAL))
        assertNotNull(buildPictureColorMatrix(PictureColorProfile.CINEMA))
        assertNotNull(buildPictureColorMatrix(PictureColorProfile.VIVID))
        assertNotNull(buildPictureColorMatrix(PictureColorProfile.CRISP))
    }
}
