package com.echocycle.app

import com.echocycle.app.data.MediaStoreToneImporter
import com.echocycle.app.data.PackArchiveClipEntry
import com.echocycle.app.data.PackArchiveManager
import com.echocycle.app.data.PackArchiveManifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackArchiveManifestTest {

    @Test
    fun manifestRoundTripSerialization() {
        val original = PackArchiveManifest(
            version = 1,
            name = "Gusanos · Hollow Knight",
            subtitle = "Mwa-wa-wa!",
            emblem = "grub",
            seedColorHex = 0xFF22C55EL,
            channelType = "NOTIFICATION",
            clips = listOf(
                PackArchiveClipEntry("audio/00_mwa.ogg", "Mwa-wa-wa!", "audio/ogg", 0),
                PackArchiveClipEntry("audio/01_happy.mp3", "Grub Feliz", "audio/mpeg", 1)
            )
        )

        val encoded = PackArchiveManager.encodeManifest(original)
        val decoded = PackArchiveManager.decodeManifest(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun rejectsZipSlipPaths() {
        assertFalse(PackArchiveManager.isSafeZipPath("../evil.mp3"))
        assertFalse(PackArchiveManager.isSafeZipPath("audio/../../system.ogg"))
        assertFalse(PackArchiveManager.isSafeZipPath("/abs/path.wav"))
        assertFalse(PackArchiveManager.isSafeZipPath(".."))
        assertTrue(PackArchiveManager.isSafeZipPath("pack.json"))
        assertTrue(PackArchiveManager.isSafeZipPath("audio/00_shaw.mp3"))
    }

    @Test
    fun sanitizesFilenamesAndSlugs() {
        assertEquals("shaw_voice.mp3", MediaStoreToneImporter.sanitizeFileName("../dir/shaw_voice.mp3"))
        assertEquals("gusanos_hollow_knight", PackArchiveManager.sanitizeSlug("Gusanos · Hollow Knight!"))
        assertEquals("Shaw voice", MediaStoreToneImporter.cleanDisplayTitle("Shaw_voice.ogg"))
    }
}
