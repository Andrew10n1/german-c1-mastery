package com.example.ai

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.BufferedSource
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class GeminiGeneratedAudio(
    val bytes: ByteArray,
    val mimeType: String
)

data class GeminiSpeechTurn(
    val text: String,
    val speaker: String? = null,
    val style: String? = null
)

object GeminiApiClient {
    const val TEXT_MODEL = GEMINI_TEXT_MODEL
    const val TEXT_MODEL_FALLBACK = "gemini-3.5-flash"
    /**
     * Third hop (8 Dec 2026): a lighter model whose free-tier quota is separate from the two above. The id follows the
     * family naming and could not be checked against Google's model list from the build sandbox: a 404 on this hop is
     * skipped (the earlier rate-limit error is reported instead), so a wrong id cannot break text generation.
     */
    const val TEXT_MODEL_LITE = "gemini-3.5-flash-lite"
    const val LIVE_MODEL = "gemini-3.8-live"
    const val TTS_MODEL = "gemini-3.8-flash-tts"
    const val TTS_MODEL_FALLBACK = "gemini-3.5-flash-tts"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Execute and consume an OkHttp response without blocking a coroutine worker.
     * The cancellable continuation owns the Call, so cancellation closes both the
     * socket and any response body currently being read (including streamed SSE).
     */
    private suspend fun <T> executeCancellable(
        request: Request,
        consume: suspend (Response) -> T
    ): T = suspendCancellableCoroutine { continuation ->
        val call = httpClient.newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        try {
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, error: IOException) {
                    if (continuation.isActive) continuation.resumeWith(Result.failure(error))
                }

                override fun onResponse(call: Call, response: Response) {
                    if (!continuation.isActive) {
                        response.close()
                        return
                    }
                    val consumerJob = CoroutineScope(continuation.context).launch(Dispatchers.IO) {
                        try {
                            val value = response.use { consume(it) }
                            if (continuation.isActive) continuation.resumeWith(Result.success(value))
                        } catch (error: Throwable) {
                            if (continuation.isActive) continuation.resumeWith(Result.failure(error))
                        }
                    }
                    // Also close a response if cancellation wins before the consumer
                    // coroutine gets its first dispatch and its body never starts.
                    consumerJob.invokeOnCompletion { response.close() }
                }
            })
        } catch (error: Throwable) {
            if (continuation.isActive) continuation.resumeWith(Result.failure(error))
        }
    }

    suspend fun generateJson(
        prompt: String,
        audio: ByteArray? = null,
        model: String = TEXT_MODEL,
        temperature: Double = 0.35
    ): String = withContext(Dispatchers.IO) {
        require(prompt.isNotBlank()) { "Gemini prompt cannot be blank." }
        require(audio == null || audio.size <= 10 * 1024 * 1024) { "Audio input exceeds the 10 MB limit." }

        val parts = JSONArray()
        if (audio != null) {
            parts.put(
                JSONObject()
                    .put("inlineData", JSONObject()
                        .put("mimeType", "audio/wav")
                        .put("data", android.util.Base64.encodeToString(audio, android.util.Base64.NO_WRAP)))
            )
        }
        parts.put(
            JSONObject().put(
                "text",
                "$prompt\n\nReturn exactly one valid JSON object. Include every requested field and no markdown or surrounding text."
            )
        )
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject()
                .put("role", "user")
                .put("parts", parts)))
            .put("generationConfig", JSONObject()
                .put("responseMimeType", "application/json")
                .put("temperature", temperature))

        if (model == TEXT_MODEL) {
            withTextFallback { m -> postGenerateJson(m, body) }
        } else {
            postGenerateJson(model, body)
        }
    }

    private fun fallbackChain(): List<String> = listOf(TEXT_MODEL, TEXT_MODEL_FALLBACK, TEXT_MODEL_LITE)

    /**
     * D-20 (29 Nov 2026): statuses worth retrying on the fallback model —
     * rate limits and transient server failures (500/502/503/504). Anything
     * else (400/401/403/404/…) is a client/request problem the fallback model
     * would hit too, so it fails fast.
     */
    private fun isFallbackEligible(e: GeminiApiException): Boolean =
        e.statusCode == 429 || e.statusCode == 500 || e.statusCode == 502 ||
            e.statusCode == 503 || e.statusCode == 504

    /**
     * D-20: transport failures worth retrying on the fallback model (timeouts,
     * refused/reset connections, DNS). Other IOExceptions fail fast.
     */
    private fun isTransientTransportError(e: IOException): Boolean =
        e is java.net.SocketTimeoutException || e is java.net.ConnectException ||
            e is java.net.SocketException || e is java.net.UnknownHostException

    /** TTS model chain: primary TTS model first, then fallback. */
    private fun ttsFallbackChain(): List<String> = listOf(TTS_MODEL, TTS_MODEL_FALLBACK)

    suspend fun <T> withTextFallback(call: suspend (String) -> T): T {
        var lastError: IOException? = null
        for (model in fallbackChain()) {
            try {
                return call(model)
            } catch (e: GeminiApiException) {
                // Unknown lite model id: keep the real earlier failure rather than a misleading 404.
                val earlier = lastError
                if (model == TEXT_MODEL_LITE && e.statusCode == 404 && earlier != null) throw earlier
                if (!isFallbackEligible(e)) throw e
                lastError = e
            } catch (e: IOException) {
                // D-20: a transport failure (timeout, refused/reset connection,
                // DNS) is worth one try on the fallback model, like a 5xx.
                if (!isTransientTransportError(e)) throw e
                lastError = e
            }
        }
        throw lastError ?: IOException("Gemini request failed.")
    }

    private suspend fun postGenerateJson(model: String, payload: JSONObject): String =
        withContext(Dispatchers.IO) {
            val url = HttpUrl.Builder()
                .scheme("https")
                .host("generativelanguage.googleapis.com")
                .addPathSegments("v1beta/models")
                .addPathSegment("$model:generateContent")
                .build()
            val request = Request.Builder()
                .url(url)
                .header("x-goog-api-key", GeminiApiKeyStore.requireApiKey())
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            executeCancellable(request) { response ->
                val responseBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw apiError(response.code, responseBody)
                extractText(JSONObject(responseBody))
                    .takeIf(String::isNotBlank)
                    ?: throw IOException("Gemini returned an empty response.")
            }
        }

    suspend fun generateText(prompt: String): String = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
        withTextFallback { model -> postGenerateJson(model, body) }
    }

    fun streamText(prompt: String, systemInstruction: String): Flow<String> = flow {
        val contents = JSONArray().put(JSONObject()
            .put("role", "user")
            .put("parts", JSONArray().put(JSONObject().put("text", prompt))))
        val body = JSONObject()
            .put("systemInstruction", JSONObject()
                .put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))))
            .put("contents", contents)
        var lastError: IOException? = null
        var emittedAny = false
        for (model in fallbackChain()) {
            try {
                emitSseFrom(model, body) { emittedAny = true }
                return@flow
            } catch (e: GeminiApiException) {
                // D-19 x D-20: once any chunk reached the collector, falling back
                // would re-emit the whole response and duplicate text — fail fast.
                if (emittedAny || !isFallbackEligible(e)) throw e
                lastError = e
            } catch (e: IOException) {
                if (emittedAny || !isTransientTransportError(e)) throw e
                lastError = e
            }
        }
        throw lastError ?: IOException("Gemini streaming request failed.")
    }.flowOn(Dispatchers.IO)

    private suspend fun kotlinx.coroutines.flow.FlowCollector<String>.emitSseFrom(
        model: String, body: JSONObject, onChunk: () -> Unit = {}
    ) {
        val url = modelUrl(model, "streamGenerateContent")
            .newBuilder()
            .addQueryParameter("alt", "sse")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("x-goog-api-key", GeminiApiKeyStore.requireApiKey())
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        executeCancellable(request) { response ->
            val responseBody = response.body
                ?: throw IOException("Gemini returned an empty streaming response.")
            if (!response.isSuccessful) {
                throw apiError(response.code, responseBody.string())
            }
            emitSseText(responseBody.source()) { chunk -> onChunk(); emit(chunk) }
        }
    }

    suspend fun generateSpeech(
        turns: List<GeminiSpeechTurn>,
        voices: Map<String, String>
    ): GeminiGeneratedAudio = withContext(Dispatchers.IO) {
        require(turns.isNotEmpty() && turns.all { it.text.isNotBlank() }) {
            "Speech generation requires at least one non-empty text turn."
        }
        var lastError: IOException? = null
        for (model in ttsFallbackChain()) {
            try {
                return@withContext generateSpeechWithModel(model, turns, voices)
            } catch (e: GeminiApiException) {
                if (!isFallbackEligible(e)) throw e
                lastError = e
            } catch (e: IOException) {
                if (!isTransientTransportError(e)) throw e
                lastError = e
            }
        }
        throw lastError ?: IOException("Gemini TTS request failed.")
    }

    private suspend fun generateSpeechWithModel(
        model: String,
        turns: List<GeminiSpeechTurn>,
        voices: Map<String, String>
    ): GeminiGeneratedAudio = withContext(Dispatchers.IO) {
        val content = JSONArray()
        turns.forEach { turn ->
            val part = JSONObject().put("type", "text").put("text", turn.text)
            if (turn.speaker != null || !turn.style.isNullOrBlank()) {
                val annotation = JSONObject().put("type", "speech_metadata")
                if (turn.speaker != null) annotation.put("speaker", turn.speaker)
                if (!turn.style.isNullOrBlank()) annotation.put("style", turn.style)
                part.put(
                    "annotations",
                    JSONArray().put(annotation)
                )
            }
            content.put(part)
        }
        val speechConfig = if (voices.size > 1) {
            JSONObject().put(
                "speakers",
                JSONArray().apply {
                    voices.forEach { (speaker, voice) ->
                        put(JSONObject().put("speaker", speaker).put("voice", voice))
                    }
                }
            )
        } else {
            JSONArray().put(JSONObject().put("voice", voices.values.firstOrNull() ?: "Kore"))
        }
        val requestBody = JSONObject()
            .put("model", model)
            .put("input", JSONArray().put(JSONObject()
                .put("type", "user_input")
                .put("content", content)))
            .put("response_format", JSONObject().put("type", "audio"))
            .put("generation_config", JSONObject().put("speech_config", speechConfig))

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/interactions")
            .header("x-goog-api-key", GeminiApiKeyStore.requireApiKey())
            .post(requestBody.toString().toRequestBody(jsonMediaType))
            .build()
        // The consume lambda is not inline, so a non-local return@withContext is
        // illegal. Return the value from the lambda instead and let executeCancellable
        // propagate it.
        val generated = executeCancellable(request) { response ->
            val responseText = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw apiError(response.code, responseText)
            val root = JSONObject(responseText)
            val audio = root.optJSONObject("output_audio")
            val audioData = audio?.optString("data").orEmpty().takeIf(String::isNotBlank)
            if (audioData != null) {
                GeminiGeneratedAudio(
                    bytes = android.util.Base64.decode(audioData, android.util.Base64.DEFAULT),
                    mimeType = audio?.optString("mime_type", "audio/pcm;rate=24000")
                        ?: "audio/pcm;rate=24000"
                )
            } else {
                val steps = root.optJSONArray("steps")
                var found: GeminiGeneratedAudio? = null
                if (steps != null) {
                    loop@ for (i in 0 until steps.length()) {
                        val parts = steps.optJSONObject(i)
                            ?.optJSONArray("content")
                            ?: continue@loop
                        for (j in 0 until parts.length()) {
                            val part = parts.optJSONObject(j) ?: continue
                            if (part.optString("type") == "audio") {
                                val data = part.optString("data").takeIf(String::isNotBlank) ?: continue
                                found = GeminiGeneratedAudio(
                                    bytes = android.util.Base64.decode(data, android.util.Base64.DEFAULT),
                                    mimeType = part.optString("mime_type", "audio/pcm;rate=24000")
                                )
                                break@loop
                            }
                        }
                    }
                }
                found ?: throw IOException("Gemini TTS response did not contain audio.")
            }
        }
        return@withContext generated
    }

    suspend fun testConnection(): String = generateText("Reply with only: OK")

    suspend fun connectLive(
        systemInstruction: String,
        voiceName: String
    ): GeminiLiveSession {
        val url = HttpUrl.Builder()
            .scheme("https")
            .host("generativelanguage.googleapis.com")
            .addPathSegments("ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent")
            .build()
        val session = GeminiLiveSession()
        val setupComplete = CompletableDeferred<Unit>()
        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                session.attach(webSocket)
                val setup = JSONObject().put("setup", JSONObject()
                    .put("model", "models/$LIVE_MODEL")
                    .put("responseModalities", JSONArray().put("AUDIO"))
                    .put("generationConfig", JSONObject()
                        .put("speechConfig", JSONObject()
                            .put("voiceConfig", JSONObject()
                                .put("prebuiltVoiceConfig", JSONObject().put("voiceName", voiceName)))))
                    .put("systemInstruction", JSONObject()
                        .put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))))
                    .put("inputAudioTranscription", JSONObject())
                    .put("outputAudioTranscription", JSONObject()))
                if (!webSocket.send(setup.toString())) {
                    setupComplete.completeExceptionally(IOException("Could not send Gemini Live setup."))
                    webSocket.cancel()
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val message = try {
                    JSONObject(text)
                } catch (error: Exception) {
                    session.fail(error)
                    setupComplete.completeExceptionally(error)
                    return
                }
                when {
                    message.has("setupComplete") -> setupComplete.complete(Unit)
                    message.has("error") -> {
                        val error = apiError(400, message.optJSONObject("error")?.toString().orEmpty())
                        setupComplete.completeExceptionally(error)
                        session.fail(error)
                    }
                    else -> session.emit(message)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val error = IOException(
                    response?.let { "Gemini Live connection failed (HTTP ${it.code})." }
                        ?: "Gemini Live connection failed.",
                    t
                )
                setupComplete.completeExceptionally(error)
                session.fail(error)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                session.finish()
            }
        }
        // D-21: the API key travels in the `x-goog-api-key` header (as the REST
        // calls already do), not in a `?key=` query parameter — a key in the URL
        // lands in logs and request lines.
        val request = Request.Builder().url(url)
            .header("x-goog-api-key", GeminiApiKeyStore.requireApiKey())
            .build()
        httpClient.newWebSocket(request, listener)
        return try {
            withTimeout(25_000L) { setupComplete.await() }
            session
        } catch (error: Exception) {
            session.close()
            throw error
        }
    }

    private fun modelUrl(model: String, method: String) = HttpUrl.Builder()
        .scheme("https")
        .host("generativelanguage.googleapis.com")
        .addPathSegments("v1beta/models")
        .addPathSegment("$model:$method")
        .build()

    private fun extractText(response: JSONObject): String {
        val candidates = response.optJSONArray("candidates") ?: return ""
        val chunks = mutableListOf<String>()
        for (i in 0 until candidates.length()) {
            val parts = candidates.optJSONObject(i)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?: continue
            for (j in 0 until parts.length()) {
                parts.optJSONObject(j)?.optString("text")?.takeIf(String::isNotBlank)?.let(chunks::add)
            }
        }
        return chunks.joinToString("")
    }

    private suspend fun emitSseText(source: BufferedSource, emitChunk: suspend (String) -> Unit) {
        while (!source.exhausted()) {
            val line = source.readUtf8Line() ?: break
            if (!line.startsWith("data:")) continue
            val data = line.removePrefix("data:").trim()
            if (data.isEmpty() || data == "[DONE]") continue
            val json = JSONObject(data)
            // D-19: a mid-stream error payload used to be swallowed — extractText
            // returned "" and the stream just ended, silently truncated. Surface it
            // as a GeminiApiException so the caller (and the fallback loop) sees it.
            val error = json.optJSONObject("error")
            if (error != null) {
                throw GeminiApiException(
                    error.optInt("code", 500),
                    error.optString("message").takeIf { it.isNotBlank() }
                        ?: "Gemini streaming failed."
                )
            }
            val chunk = extractText(json)
            if (chunk.isNotEmpty()) emitChunk(chunk)
        }
    }

    private fun apiError(statusCode: Int, responseBody: String): GeminiApiException {
        val message = runCatching {
            JSONObject(responseBody).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf(String::isNotBlank)
        return GeminiApiException(statusCode, message ?: "Gemini request failed (HTTP $statusCode).")
    }
}

class GeminiApiException(val statusCode: Int, message: String) : IOException(message)

class GeminiLiveSession(queueCapacity: Int = 64) {
    private val incoming = Channel<JSONObject>(capacity = queueCapacity)

    @Volatile
    private var socket: WebSocket? = null

    fun attach(webSocket: WebSocket) {
        socket = webSocket
    }

    fun emit(message: JSONObject) {
        if (!incoming.trySend(message).isSuccess) {
            val error = IOException("Gemini Live response queue is full; session closed to bound memory use.")
            socket?.cancel()
            incoming.close(error)
        }
    }

    fun fail(error: Throwable) {
        incoming.close(error)
    }

    fun finish() {
        incoming.close()
    }

    fun receive(): Flow<JSONObject> = incoming.consumeAsFlow()

    fun send(text: String, turnComplete: Boolean = true) {
        val message = JSONObject().put("clientContent", JSONObject()
            .put("turns", JSONArray().put(JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", text)))))
            .put("turnComplete", turnComplete))
        sendMessage(message)
    }

    fun sendAudioRealtime(pcm: ByteArray, mimeType: String) {
        val message = JSONObject().put("realtimeInput", JSONObject()
            .put("audio", JSONObject()
                .put("data", android.util.Base64.encodeToString(pcm, android.util.Base64.NO_WRAP))
                .put("mimeType", mimeType)))
        sendMessage(message)
    }

    fun close() {
        socket?.close(1000, "Session closed")
        socket = null
        incoming.close()
    }

    private fun sendMessage(message: JSONObject) {
        val activeSocket = socket ?: throw IllegalStateException("Gemini Live session is not connected.")
        if (!activeSocket.send(message.toString())) {
            throw IOException("Gemini Live could not queue a message.")
        }
    }
}
