package com.sevengod007.bambarakuma

import java.io.File
import java.security.MessageDigest

/** Private, bounded cache for generated Bambara speech. File names never contain source text. */
internal class SpeechCache(
    private val directory: File,
    private val maxBytes: Long = DEFAULT_MAX_BYTES
) {
    init { require(maxBytes > 0) }

    fun find(text: String, voice: String = DEFAULT_VOICE): File? {
        val file = cacheFile(text, voice)
        if (!file.isFile || file.length() == 0L) {
            file.delete()
            return null
        }
        file.setLastModified(System.currentTimeMillis())
        return file
    }

    fun store(text: String, bytes: ByteArray, voice: String = DEFAULT_VOICE): File {
        require(bytes.isNotEmpty()) { "Audio must not be empty" }
        check(directory.isDirectory || directory.mkdirs()) { "Could not create speech cache" }
        val destination = cacheFile(text, voice)
        val temporary = File(directory, ".${destination.name}.tmp")
        try {
            temporary.writeBytes(bytes)
            if (!temporary.renameTo(destination)) {
                temporary.copyTo(destination, overwrite = true)
                temporary.delete()
            }
        } finally {
            temporary.delete()
        }
        prune(except = destination)
        return destination
    }

    fun clear() {
        directory.listFiles()?.forEach { it.delete() }
        directory.delete()
    }

    fun sizeBytes(): Long = directory.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") }
        ?.sumOf { it.length() } ?: 0L

    private fun cacheFile(text: String, voice: String): File {
        val key = "$CACHE_VERSION\u0000jifili-1\u0000$voice\u0000$text"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return File(directory, "$digest.mp3")
    }

    private fun prune(except: File) {
        val files = directory.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
        var total = files.sumOf { it.length() }
        files.filter { it != except }.sortedBy { it.lastModified() }.forEach { file ->
            if (total <= maxBytes) return
            val length = file.length()
            if (file.delete()) total -= length
        }
    }

    private companion object {
        const val CACHE_VERSION = 1
        const val DEFAULT_VOICE = "moussa"
        const val DEFAULT_MAX_BYTES = 25L * 1024L * 1024L
    }
}
