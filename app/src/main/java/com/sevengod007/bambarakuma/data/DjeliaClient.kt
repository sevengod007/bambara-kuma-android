package com.sevengod007.bambarakuma.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Synchronous OpenAI-compatible client for Djelia. Call from an IO dispatcher. */
class DjeliaClient(
    apiKey: String,
    baseUrl: String = DEFAULT_BASE_URL,
    private val http: OkHttpClient = sharedHttpClient
) {
    // Validate before OkHttp can include an invalid Authorization value in an exception.
    private val apiKey = apiKey.trim().also { key ->
        if (key.isEmpty() || key.any { it !in '!'..'~' }) {
            throw IOException("Clé API Djelia invalide. Vérifiez votre clé.")
        }
    }
    private val baseUrl = baseUrl.trimEnd('/')

    fun translate(text: String, source: String, target: String): String {
        val payload = JSONObject()
            .put("model", "banjugu-1")
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", text)))
            .put("djelia", JSONObject().put("source_language", source).put("target_language", target))
        val result = postJson("$baseUrl/chat/completions", payload)
        val translated = result.optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.stringValue("content")
            ?.trim()
        return translated?.takeIf(String::isNotEmpty)
            ?: throw IOException("La réponse de traduction est vide.")
    }

    /** Djelia's current ASR is Bambara-only; its documented `language` field is ignored. */
    fun transcribe(audioFile: File): String {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("model", "sunjata-1")
            .addFormDataPart("response_format", "json")
            .addFormDataPart(
                "file", audioFile.name,
                audioFile.asRequestBody("audio/mp4".toMediaType())
            )
            .build()
        val request = Request.Builder()
            .url("$baseUrl/audio/transcriptions")
            .header("Authorization", "Bearer $apiKey")
            .post(body)
            .build()
        val transcript = executeJson(request).stringValue("text")?.trim()
        return transcript?.takeIf(String::isNotEmpty)
            ?: throw IOException("Le service n'a pas reconnu de parole.")
    }

    fun synthesize(text: String, voice: String): ByteArray {
        // Documented voice IDs are lowercase; the OpenAI aliases resolve to Moussa.
        val canonicalVoice = when (val requested = voice.trim().lowercase(Locale.ROOT)) {
            "alloy", "nova", "coral" -> "moussa"
            else -> requested
        }
        if (canonicalVoice != "moussa") {
            throw IOException("La voix demandée n'est pas disponible. Choisissez Moussa.")
        }
        val payload = JSONObject()
            .put("model", "jifili-1")
            .put("input", text)
            .put("voice", canonicalVoice)
            .put("response_format", "mp3")
            .put("stream_format", "audio")
        val request = Request.Builder()
            .url("$baseUrl/audio/speech")
            .header("Authorization", "Bearer $apiKey")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw apiError(response.code)
            return response.body?.bytes()?.takeIf { it.isNotEmpty() }
                ?: throw IOException("Le service vocal n'a renvoyé aucun audio.")
        }
    }

    private fun postJson(url: String, payload: JSONObject): JSONObject {
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        return executeJson(request)
    }

    private fun executeJson(request: Request): JSONObject {
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw apiError(response.code)
            val text = response.body?.string().orEmpty()
            if (text.isBlank()) throw IOException("Le service Djelia a renvoyé une réponse vide.")
            return try {
                JSONObject(text)
            } catch (_: JSONException) {
                throw IOException("Le service a renvoyé une réponse illisible.")
            }
        }
    }

    /** Never surface provider-supplied text: it may contain credentials or internal data. */
    private fun apiError(status: Int): IOException {
        val message = when (status) {
            400 -> "La demande envoyée au service Djelia est invalide."
            401, 403 -> "Clé API refusée ou accès non autorisé. Vérifiez votre clé Djelia."
            402 -> "Crédit Djelia insuffisant."
            404 -> "Le modèle ou le service demandé est introuvable."
            413 -> "Le fichier audio est trop volumineux."
            429 -> "Trop de demandes. Réessayez dans un instant."
            in 500..599 -> "Le service Djelia est temporairement indisponible. Réessayez plus tard."
            else -> "Erreur du service Djelia ($status)."
        }
        return IOException(message)
    }

    /** Returns only actual JSON strings; JSONObject.NULL must never become the text "null". */
    private fun JSONObject.stringValue(name: String): String? = when (val value = opt(name)) {
        is String -> value
        else -> null
    }

    private companion object {
        const val DEFAULT_BASE_URL = "https://api.djelia.cloud/openai/v1"

        val sharedHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(90, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .callTimeout(180, TimeUnit.SECONDS)
                .build()
        }
    }
}
