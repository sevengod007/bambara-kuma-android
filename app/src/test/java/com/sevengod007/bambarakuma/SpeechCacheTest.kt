package com.sevengod007.bambarakuma

import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SpeechCacheTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test fun storedAudioCanBeRetrievedWithoutExposingTextInFilename() {
        val directory = File(temporaryFolder.root, "cache")
        val cache = SpeechCache(directory)
        val bytes = byteArrayOf(1, 2, 3, 4)

        val stored = cache.store("Aw ni ce", bytes)

        assertArrayEquals(bytes, cache.find("Aw ni ce")!!.readBytes())
        assertFalse(stored.name.contains("Aw ni ce"))
        assertNull(cache.find("Different text"))
    }

    @Test fun cacheKeySeparatesVoices() {
        val cache = SpeechCache(File(temporaryFolder.root, "cache"))
        cache.store("Aw ni ce", byteArrayOf(1), "moussa")

        assertNotNull(cache.find("Aw ni ce", "moussa"))
        assertNull(cache.find("Aw ni ce", "other"))
    }

    @Test fun oldEntriesArePrunedToRespectSizeLimit() {
        val directory = File(temporaryFolder.root, "cache")
        val cache = SpeechCache(directory, maxBytes = 5)
        val old = cache.store("old", byteArrayOf(1, 2, 3))
        old.setLastModified(1L)
        cache.store("new", byteArrayOf(4, 5, 6, 7))

        assertNull(cache.find("old"))
        assertNotNull(cache.find("new"))
        assertTrue(cache.sizeBytes() <= 5)
    }

    @Test fun clearRemovesAudioFiles() {
        val directory = File(temporaryFolder.root, "cache")
        val cache = SpeechCache(directory)
        cache.store("saved", byteArrayOf(1, 2))

        cache.clear()

        assertEquals(0L, cache.sizeBytes())
        assertNull(cache.find("saved"))
    }
}
