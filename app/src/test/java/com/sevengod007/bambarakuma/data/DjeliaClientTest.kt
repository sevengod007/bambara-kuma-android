package com.sevengod007.bambarakuma.data

import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Offline contract tests; requests are captured by MockWebServer, never Djelia. */
class DjeliaClientTest {
    private val server = MockWebServer()

    @After
    fun shutDownServer() {
        server.shutdown()
    }

    private fun client(http: OkHttpClient? = null): DjeliaClient {
        val baseUrl = server.url("/openai/v1/").toString()
        return if (http == null) DjeliaClient("unit-test-secret", baseUrl)
        else DjeliaClient("unit-test-secret", baseUrl, http)
    }

    @Test
    fun translatePostsOpenAiCompatibleRequestAndReturnsContent() {
        server.enqueue(jsonResponse("""{"choices":[{"message":{"content":"Aw ni ce"}}]}"""))

        assertEquals("Aw ni ce", client().translate("Bonjour", "fra_Latn", "bam_Latn"))
        val request = takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/openai/v1/chat/completions", request.path)
        assertEquals("Bearer unit-test-secret", request.getHeader("Authorization"))
        assertTrue(request.getHeader("Content-Type")!!.startsWith("application/json"))
        val payload = JSONObject(request.body.readUtf8())
        assertEquals("banjugu-1", payload.getString("model"))
        assertEquals("Bonjour", payload.getJSONArray("messages").getJSONObject(0).getString("content"))
        assertEquals("user", payload.getJSONArray("messages").getJSONObject(0).getString("role"))
        assertEquals("fra_Latn", payload.getJSONObject("djelia").getString("source_language"))
        assertEquals("bam_Latn", payload.getJSONObject("djelia").getString("target_language"))
    }

    @Test
    fun translateBambaraTextToFrenchPreservesReverseDirection() {
        assertReverseTranslation("fra_Latn", "Bonjour")
    }

    @Test
    fun translateBambaraTextToEnglishPreservesReverseDirection() {
        assertReverseTranslation("eng_Latn", "Hello")
    }

    private fun assertReverseTranslation(target: String, translated: String) {
        val body = JSONObject().put("choices", org.json.JSONArray().put(
            JSONObject().put("message", JSONObject().put("content", translated))
        ))
        server.enqueue(jsonResponse(body.toString()))
        assertEquals(translated, client().translate("I ni ce", "bam_Latn", target))
        val request = takeRequest()
        assertEquals("/openai/v1/chat/completions", request.path)
        val payload = JSONObject(request.body.readUtf8())
        assertEquals("banjugu-1", payload.getString("model"))
        assertEquals("I ni ce", payload.getJSONArray("messages").getJSONObject(0).getString("content"))
        assertEquals("bam_Latn", payload.getJSONObject("djelia").getString("source_language"))
        assertEquals(target, payload.getJSONObject("djelia").getString("target_language"))
    }

    @Test
    fun translateRejectsJsonNullInsteadOfReturningTheWordNull() {
        server.enqueue(jsonResponse("""{"choices":[{"message":{"content":null}}]}"""))
        val error = assertThrows<IOException> {
            client().translate("Bonjour", "fra_Latn", "bam_Latn")
        }
        assertTrue(error.message!!.contains("vide", ignoreCase = true))
    }

    @Test
    fun translateRejectsEmptyContent() {
        server.enqueue(jsonResponse("""{"choices":[{"message":{"content":"  "}}]}"""))
        assertThrows<IOException> { client().translate("Bonjour", "fra_Latn", "bam_Latn") }
    }

    @Test
    fun transcribeSendsMultipartAudioAndReturnsText() {
        val audio = File.createTempFile("djelia-contract-", ".m4a")
        try {
            audio.writeBytes(byteArrayOf(0, 1, 2, 3, 4))
            server.enqueue(jsonResponse("""{"text":"Aw ni ce"}"""))

            assertEquals("Aw ni ce", client().transcribe(audio))
            val request = takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/openai/v1/audio/transcriptions", request.path)
            assertEquals("Bearer unit-test-secret", request.getHeader("Authorization"))
            assertTrue(request.getHeader("Content-Type")!!.startsWith("multipart/form-data;"))
            val multipart = request.body.readUtf8()
            assertTrue(multipart.contains("name=\"model\""))
            assertTrue(multipart.contains("sunjata-1"))
            assertTrue(multipart.contains("name=\"response_format\""))
            assertTrue(multipart.contains("json"))
            assertTrue(multipart.contains("name=\"file\"; filename=\"${audio.name}\""))
            assertTrue(multipart.contains("Content-Type: audio/mp4"))
            assertTrue(multipart.contains(audio.readBytes().toString(Charsets.UTF_8)))
            assertFalse(multipart.contains("name=\"language\""))
        } finally {
            audio.delete()
        }
    }

    @Test
    fun transcribeDoesNotTreatJsonNullAsTranscript() {
        val audio = File.createTempFile("djelia-contract-", ".m4a")
        try {
            server.enqueue(jsonResponse("""{"text":null}"""))
            val error = assertThrows<IOException> { client().transcribe(audio) }
            assertTrue(error.message!!.contains("reconnu", ignoreCase = true))
        } finally {
            audio.delete()
        }
    }

    @Test
    fun transcribeRejectsEmptyTranscript() {
        val audio = File.createTempFile("djelia-contract-", ".m4a")
        try {
            server.enqueue(jsonResponse("""{"text":"  "}"""))
            assertThrows<IOException> { client().transcribe(audio) }
        } finally {
            audio.delete()
        }
    }

    @Test
    fun synthesizePostsDocumentedMp3AudioRequestAndReturnsRawBytes() {
        val audio = byteArrayOf(0x49, 0x44, 0x33, 0x01)
        server.enqueue(MockResponse().setResponseCode(200).setBody(okio.Buffer().write(audio)))

        assertArrayEquals(audio, client().synthesize("I ni ce", "Moussa"))
        val request = takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/openai/v1/audio/speech", request.path)
        assertEquals("Bearer unit-test-secret", request.getHeader("Authorization"))
        val payload = JSONObject(request.body.readUtf8())
        assertEquals("jifili-1", payload.getString("model"))
        assertEquals("I ni ce", payload.getString("input"))
        assertEquals("moussa", payload.getString("voice"))
        assertEquals("mp3", payload.getString("response_format"))
        assertEquals("audio", payload.getString("stream_format"))
    }

    @Test
    fun synthesizeRejectsEmptyAudioResponse() {
        server.enqueue(MockResponse().setResponseCode(200).setBody(okio.Buffer()))
        val error = assertThrows<IOException> { client().synthesize("I ni ce", "moussa") }
        assertTrue(error.message!!.contains("aucun audio", ignoreCase = true))
    }

    @Test
    fun synthesizeRejectsUnavailableVoiceWithoutMakingRequest() {
        val error = assertThrows<IOException> { client().synthesize("I ni ce", "sekou") }
        assertTrue(error.message!!.contains("Moussa"))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun successfulJsonEndpointRejectsEmptyBody() {
        server.enqueue(MockResponse().setResponseCode(200).setBody(""))
        val error = assertThrows<IOException> {
            client().translate("Bonjour", "fra_Latn", "bam_Latn")
        }
        assertTrue(error.message!!.contains("vide", ignoreCase = true))
    }

    @Test
    fun successfulJsonEndpointRejectsMalformedJson() {
        server.enqueue(jsonResponse("not-json"))
        val error = assertThrows<IOException> {
            client().translate("Bonjour", "fra_Latn", "bam_Latn")
        }
        assertTrue(error.message!!.contains("illisible", ignoreCase = true))
    }

    @Test
    fun httpErrorsAreFriendlyAndNeverExposeProviderResponseSecrets() {
        val cases = listOf(
            400 to "invalide",
            401 to "Clé API refusée",
            402 to "Crédit Djelia insuffisant",
            429 to "Trop de demandes",
            503 to "temporairement indisponible"
        )
        cases.forEach { (status, expectedMessage) ->
            server.enqueue(MockResponse().setResponseCode(status).setBody(
                """{"error":{"message":"provider-secret-$status"}}"""
            ))
            val error = assertThrows<IOException> {
                client().translate("Bonjour", "fra_Latn", "bam_Latn")
            }
            assertTrue("status=$status: ${error.message}", error.message!!.contains(expectedMessage, ignoreCase = true))
            assertFalse(error.message!!.contains("provider-secret"))
        }
    }

    @Test
    fun malformedHttpErrorBodyUsesSafeStatusFallback() {
        server.enqueue(MockResponse().setResponseCode(502).setBody("not-json"))
        val error = assertThrows<IOException> {
            client().translate("Bonjour", "fra_Latn", "bam_Latn")
        }
        assertNotNull(error.message)
        assertTrue(error.message!!.contains("temporairement", ignoreCase = true))
    }

    @Test
    fun emptyHttpErrorBodyUsesFriendlyStatusFallback() {
        server.enqueue(MockResponse().setResponseCode(404).setBody(""))
        val error = assertThrows<IOException> {
            client().translate("Bonjour", "fra_Latn", "bam_Latn")
        }
        assertTrue(error.message!!.contains("introuvable", ignoreCase = true))
    }

    @Test
    fun transcribeRejectsInvalidJsonAndEmptyHttpBody() {
        val audio = File.createTempFile("djelia-contract-", ".m4a")
        try {
            listOf("not-json", "").forEach { body ->
                server.enqueue(jsonResponse(body))
                assertThrows<IOException> { client().transcribe(audio) }
            }
        } finally {
            audio.delete()
        }
    }

    @Test
    fun transcribeHttpErrorNeverExposesProviderCredentials() {
        val audio = File.createTempFile("djelia-contract-", ".m4a")
        try {
            server.enqueue(MockResponse().setResponseCode(401).setBody(
                """{"error":{"message":"Bearer unit-test-secret; provider-secret"}}"""
            ))
            val error = assertThrows<IOException> { client().transcribe(audio) }
            assertTrue(error.message!!.contains("Clé API refusée"))
            assertFalse(error.message!!.contains("secret"))
            assertEquals(null, error.cause)
        } finally {
            audio.delete()
        }
    }

    @Test
    fun synthesizeHttpErrorNeverReturnsErrorBodyAsAudioOrExposesSecrets() {
        server.enqueue(MockResponse().setResponseCode(402).setBody(
            """{"error":{"message":"unit-test-secret; provider-secret"}}"""
        ))
        val error = assertThrows<IOException> { client().synthesize("I ni ce", "moussa") }
        assertTrue(error.message!!.contains("Crédit"))
        assertFalse(error.message!!.contains("secret"))
        assertEquals(null, error.cause)
    }

    @Test
    fun injectsTheProvidedHttpClient() {
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("X-Contract-Test", "injected").build())
        }.build()
        try {
            server.enqueue(jsonResponse("""{"choices":[{"message":{"content":"Aw ni ce"}}]}"""))
            assertEquals("Aw ni ce", client(http).translate("Bonjour", "fra_Latn", "bam_Latn"))
            assertEquals("injected", takeRequest().getHeader("X-Contract-Test"))
        } finally {
            http.connectionPool.evictAll()
            http.dispatcher.executorService.shutdown()
        }
    }

    @Test
    fun translateRejectsMissingAndNonStringContentButPreservesLiteralNullText() {
        val malformed = listOf(
            "{}", """{"choices":[]}""",
            """{"choices":[{"message":{}}]}""",
            """{"choices":[{"message":{"content":123}}]}"""
        )
        malformed.forEach { body ->
            server.enqueue(jsonResponse(body))
            assertThrows<IOException> { client().translate("Bonjour", "fra_Latn", "bam_Latn") }
        }
        server.enqueue(jsonResponse("""{"choices":[{"message":{"content":"null"}}]}"""))
        assertEquals("null", client().translate("Bonjour", "fra_Latn", "bam_Latn"))
    }

    @Test
    fun synthesisPreservesDocumentedOpenAiVoiceAliases() {
        listOf("alloy", "nova", "coral").forEach { voice ->
            server.enqueue(MockResponse().setBody("ID3"))
            assertArrayEquals("ID3".toByteArray(), client().synthesize("I ni ce", voice))
            assertEquals("moussa", JSONObject(takeRequest().body.readUtf8()).getString("voice"))
        }
    }

    @Test
    fun invalidApiKeysAreRejectedWithoutLeakingTheirValueOrMakingRequests() {
        listOf("", "  ", "private\ncredential", "private credential", "clé-secrète").forEach { invalid ->
            val error = assertThrows<IOException> {
                DjeliaClient(invalid, server.url("/openai/v1").toString())
            }
            assertEquals("Clé API Djelia invalide. Vérifiez votre clé.", error.message)
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun trimsPastedApiKeyBeforeBuildingAuthorizationHeader() {
        server.enqueue(jsonResponse("""{"choices":[{"message":{"content":"I ni ce"}}]}"""))
        val paddedClient = DjeliaClient("  test-only-key  ", server.url("/openai/v1").toString())
        assertEquals("I ni ce", paddedClient.translate("Bonjour", "fra_Latn", "bam_Latn"))
        assertEquals("Bearer test-only-key", takeRequest().getHeader("Authorization"))
    }

    private fun takeRequest(): RecordedRequest = server.takeRequest(5, TimeUnit.SECONDS)
        ?: throw AssertionError("No request received by the offline server")

    private fun jsonResponse(body: String): MockResponse = MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    /** Small JUnit4-compatible replacement for JUnit 4.13's assertThrows. */
    private inline fun <reified T : Throwable> assertThrows(noinline block: () -> Unit): T {
        try {
            block()
        } catch (throwable: Throwable) {
            if (throwable is T) return throwable
            throw AssertionError("Expected ${T::class.java.name}, got ${throwable::class.java.name}", throwable)
        }
        throw AssertionError("Expected ${T::class.java.name} to be thrown")
    }
}
