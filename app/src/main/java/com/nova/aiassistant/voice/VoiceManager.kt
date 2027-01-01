package com.nova.aiassistant.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale
import java.util.UUID

class VoiceManager(
    private val context: Context,
    private val onSpeechResult: (String) -> Unit,
    private val onSpeechPartial: (String) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onSpeakingChanged: (Boolean) -> Unit,
    private val onError: (String) -> Unit
) : TextToSpeech.OnInitListener {

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var ttsReady = false
    private var currentLocale: Locale = Locale("en", "IN")

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            applyBestNaturalVoice(currentLocale)
            // Natural, calm, human-like pacing instead of fast robotic speed
            tts?.setSpeechRate(0.97f)
            tts?.setPitch(1.02f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    onSpeakingChanged(true)
                }

                override fun onDone(utteranceId: String?) {
                    onSpeakingChanged(false)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onSpeakingChanged(false)
                }
            })
        }
    }

    /**
     * Picks the highest-quality natural/neural voice installed or streamable on the device
     * for the requested locale (preferring Google's high-quality Indian voices).
     */
    private fun applyBestNaturalVoice(locale: Locale) {
        val engine = tts ?: return
        runCatching {
            val allVoices = engine.voices.orEmpty()
            val targetLang = locale.language.lowercase(Locale.ROOT)
            val targetCountry = locale.country.lowercase(Locale.ROOT)

            val bestVoice = allVoices
                .filter { v ->
                    v.locale.language.lowercase(Locale.ROOT) == targetLang &&
                        !v.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
                }
                .maxByOrNull { v -> scoreNaturalVoice(v, targetCountry) }

            if (bestVoice != null) {
                engine.voice = bestVoice
            } else {
                engine.language = locale
            }
        }.onFailure {
            runCatching { engine.language = locale }
        }
    }

    private fun scoreNaturalVoice(voice: Voice, preferredCountry: String): Int {
        var score = 0
        val name = voice.name.lowercase(Locale.ROOT)
        val country = voice.locale.country.lowercase(Locale.ROOT)

        // Exact region match (e.g., en-IN or hi-IN)
        if (country == preferredCountry) score += 200
        else if (country == "in") score += 150

        // Prefer highest audio quality (neural / studio voices report QUALITY_VERY_HIGH / HIGH)
        score += voice.quality

        // Prefer natural/network-enhanced Google TTS voices over legacy compact offline voices
        if (name.contains("neural") || name.contains("natural") || name.contains("wavenet")) score += 300
        if (voice.isNetworkConnectionRequired || name.contains("network")) score += 120
        if (name.contains("local") && voice.quality < Voice.QUALITY_HIGH) score -= 80

        // Prefer warmer Google Indian voice variants when present
        if (name.contains("ene") || name.contains("enc") || name.contains("hia") || name.contains("hid")) {
            score += 60
        }

        // Lower latency tie-breaker
        score -= (voice.latency / 100)
        return score
    }

    fun setLocale(localeTag: String) {
        currentLocale = Locale.forLanguageTag(localeTag)
        if (ttsReady) {
            applyBestNaturalVoice(currentLocale)
        }
    }

    private fun ensureRecognizer(): SpeechRecognizer {
        return speechRecognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also { rec ->
            rec.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = onListeningChanged(true)
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() = onListeningChanged(false)

                override fun onError(error: Int) {
                    onListeningChanged(false)
                    if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                        runCatching { rec.cancel() }
                        return
                    }
                    if (error != SpeechRecognizer.ERROR_NO_MATCH &&
                        error != SpeechRecognizer.ERROR_CLIENT
                    ) {
                        onError(mapSpeechError(error))
                    }
                }

                override fun onResults(results: Bundle?) {
                    onListeningChanged(false)
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (text.isNotBlank()) onSpeechResult(text)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) onSpeechPartial(partial)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            speechRecognizer = rec
        }
    }

    fun startListening(localeTag: String) {
        stopSpeaking()
        setLocale(localeTag)

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Is device par Speech Recognition available nahi hai.")
            return
        }

        val rec = ensureRecognizer()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            // Balanced silence thresholds so full sentences are heard accurately
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 800L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
        }
        runCatching {
            rec.cancel()
            rec.startListening(intent)
        }.onFailure {
            onError("Mic start nahi hua, dubara try karo.")
        }
    }

    fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        onListeningChanged(false)
    }

    fun speak(text: String) {
        if (!ttsReady || text.isBlank()) return
        val clean = sanitizeForSpeech(text)
        if (clean.isEmpty()) return

        // Switch smoothly to Hindi neural voice if the reply contains Devanagari script
        val hasHindi = clean.any { it in '\u0900'..'\u097F' }
        if (hasHindi) {
            applyBestNaturalVoice(Locale("hi", "IN"))
        } else {
            applyBestNaturalVoice(currentLocale)
        }

        tts?.setSpeechRate(0.97f)
        tts?.setPitch(1.02f)
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("""\[\[ACTION:\{.*?\}\]\]"""), "")
            .replace(Regex("""https?://\S+"""), "")
            .replace(Regex("""\[(.*?)\]\((.*?)\)"""), "$1")
            .replace(Regex("""[*_`#•|]+"""), " ")
            .replace(Regex("""[\uD83C-\uDBFF\uDC00-\uDFFF]+"""), "")
            .replace(Regex("""[✅❌⚠🔥💡📌🎯📷📎🖼📄🔊]"""), "")
            .replace(Regex("""\n+"""), ". ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
    }

    fun stopSpeaking() {
        tts?.stop()
        onSpeakingChanged(false)
    }

    fun release() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun mapSpeechError(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic permission chahiye."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error voice input ke liye."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Kuch sunai nahi diya, dubara bolo."
        else -> "Voice input fail hua ($code)."
    }
}
