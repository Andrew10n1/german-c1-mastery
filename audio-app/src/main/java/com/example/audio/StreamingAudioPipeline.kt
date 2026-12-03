package com.example.audio

suspend fun processStreamingAudio(
    queue: StreamingAudioQueue,
    transcribe: suspend (FloatArray, Boolean) -> TranscriptionResult,
    onResult: (TranscriptionResult) -> Unit,
    onError: (String) -> Unit
) {
    while (true) {
        val chunk = queue.take()
        if (chunk.isEmpty()) break
        val result = transcribe(chunk, false)
        if (!result.isSuccess) {
            onError(result.error ?: "Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
        } else if (result.text.isNotBlank()) {
            onResult(result)
        }
    }

    val finalResult = transcribe(floatArrayOf(), true)
    if (!finalResult.isSuccess) {
        onError(finalResult.error ?: "Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
    } else if (finalResult.text.isNotBlank()) {
        onResult(finalResult)
    }
}
