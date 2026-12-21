package io.github.pr0zak.zuspen.ai

import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import kotlin.coroutines.cancellation.CancellationException

/**
 * Gemini Nano through ML Kit's Prompt API: Google's model built into Android on
 * phones that have it (AICore). Android downloads and updates the model; the app
 * only asks whether it is there.
 */
object Nano {
    enum class State { READY, DOWNLOADABLE, DOWNLOADING, UNAVAILABLE }

    @Volatile private var client: GenerativeModel? = null

    private fun model(): GenerativeModel = client ?: Generation.getClient().also { client = it }

    /** Whether this phone has Gemini Nano. Any failure (no AICore, an old system) counts as unavailable. */
    suspend fun state(): State = try {
        when (model().checkStatus()) {
            FeatureStatus.AVAILABLE -> State.READY
            FeatureStatus.DOWNLOADABLE -> State.DOWNLOADABLE
            FeatureStatus.DOWNLOADING -> State.DOWNLOADING
            else -> State.UNAVAILABLE
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        State.UNAVAILABLE
    }

    /** Asks Android to download the model; returns whether it finished. */
    suspend fun download(): Boolean {
        var ok = false
        try {
            model().download().collect { s ->
                when (s) {
                    is DownloadStatus.DownloadCompleted -> ok = true
                    is DownloadStatus.DownloadFailed -> ok = false
                    else -> Unit
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return false
        }
        return ok
    }

    /** The model's reply to [prompt]. */
    suspend fun generate(prompt: String): String {
        val r = try {
            model().generateContent(prompt)
        } catch (e: GenAiException) {
            throw AskAi.Failure(
                when (e.errorCode) {
                    GenAiException.ErrorCode.BUSY -> "Gemini Nano is busy."
                    GenAiException.ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED -> "Android's battery limit for Gemini Nano in this app is reached."
                    GenAiException.ErrorCode.BACKGROUND_USE_BLOCKED -> "Gemini Nano answers only while Zuspen is open."
                    GenAiException.ErrorCode.REQUEST_TOO_LARGE -> "The question is too long for Gemini Nano."
                    GenAiException.ErrorCode.NOT_AVAILABLE, GenAiException.ErrorCode.FEATURE_NOT_FOUND -> "Gemini Nano is not ready on this phone."
                    else -> "Gemini Nano error ${e.errorCode}."
                },
            )
        }
        return r.candidates.firstOrNull()?.text ?: throw AskAi.Failure("No usable answer.")
    }
}
