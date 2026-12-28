package com.dalean.everthing.domain

import com.dalean.everthing.data.storage.BackupPayload
import com.dalean.everthing.data.storage.BackupSettings
import com.dalean.everthing.data.storage.pruneOrphanFiles
import com.dalean.everthing.domain.ocr.OcrEngine
import com.dalean.everthing.reminder.ReminderNotifier
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class BugFixesTest {

    @Test
    fun `reminder dedup keys preserve chronological order deduplicate and drop oldest`() {
        val existing = listOf("k1", "k2", "k3", "k4")
        val newlySent = listOf("k2", "k5", "k6")

        val result = ReminderNotifier.appendAndTrimDedupKeys(
            existing = existing,
            newlySent = newlySent,
            maxSize = 4,
        )
        assertEquals(listOf("k3", "k4", "k5", "k6"), result)

        val roundTripped = ReminderNotifier.decodeOrderedDedupKeys(result.joinToString("\n"))
        assertEquals(result, roundTripped)
    }

    @Test
    fun `ocr coordinate scale stays uniform for 90 degree rotated images`() {
        // Post-EXIF-rotation logical image is 1080x2400 (portrait), downscaled 2x to 540x1200.
        // Raw unrotated bitmap before EXIF rotation would be 1200x540 (landscape).
        val (scaleX, scaleY) = OcrEngine.computeCoordinateScale(
            originalWidth = 1080,
            originalHeight = 2400,
            ocrInputWidth = 540,
            ocrInputHeight = 1200,
        )
        assertEquals(2.0f, scaleX, 0.0001f)
        assertEquals(2.0f, scaleY, 0.0001f)
    }

    @Test
    fun `pruneOrphanFiles deletes only unreferenced files older than threshold`() {
        val tempDir: File = Files.createTempDirectory("stow_orphan_test").toFile()
        try {
            val now = 1_000_000L
            val minAge = 600_000L

            val referencedOld = File(tempDir, "keep_ref.webp").apply {
                writeText("ref")
                setLastModified(now - minAge - 5_000L)
            }
            val unreferencedFresh = File(tempDir, "keep_fresh.webp").apply {
                writeText("fresh")
                setLastModified(now - 60_000L)
            }
            val unreferencedOld = File(tempDir, "delete_old.webp").apply {
                writeText("old")
                setLastModified(now - minAge - 10_000L)
            }

            val deleted = pruneOrphanFiles(
                dir = tempDir,
                referencedFileNames = setOf("keep_ref.webp"),
                minAgeMillis = minAge,
                nowMillis = now,
            )

            assertEquals(listOf("delete_old.webp"), deleted)
            assertTrue(referencedOld.exists())
            assertTrue(unreferencedFresh.exists())
            assertFalse(unreferencedOld.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `backup payload supports settings and remains backward compatible without settings`() {
        val json = Json { ignoreUnknownKeys = true }
        val payloadWithSettings = BackupPayload(
            version = 1,
            exportedAt = 123456L,
            settings = BackupSettings(
                themeMode = "DARK",
                defaultCooldownDays = 14,
                remindersEnabled = false,
            ),
        )
        val encoded = json.encodeToString(BackupPayload.serializer(), payloadWithSettings)
        val decoded = json.decodeFromString(BackupPayload.serializer(), encoded)
        assertEquals(payloadWithSettings.settings, decoded.settings)

        val legacyJson = """{"version":1,"exportedAt":100}"""
        val decodedLegacy = json.decodeFromString(BackupPayload.serializer(), legacyJson)
        assertEquals(null, decodedLegacy.settings)
        assertEquals(1, decodedLegacy.version)
    }
}
