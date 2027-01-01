package com.example.tts

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.model.AppSettings
import com.example.data.model.BriefingSection
import com.example.data.model.VoiceInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

/**
 * Wraps Android's native TextToSpeech engine, exposing ONLY actual installed voices on the device.
 * Supports Vietnamese voice discovery, live preview, per-section voice override, rate/pitch/volume,
 * and repeat playback.
 */
class VietnameseTtsManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private var initDeferred: CompletableDeferred<Boolean>? = null
    private var rawVoicesByName: Map<String, Voice> = emptyMap()
    private var playbackJob: Job? = null
    private var currentUtteranceDeferred: CompletableDeferred<Unit>? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _hasVietnameseVoice = MutableStateFlow(false)
    val hasVietnameseVoice: StateFlow<Boolean> = _hasVietnameseVoice.asStateFlow()

    private val _vietnameseVoices = MutableStateFlow<List<VoiceInfo>>(emptyList())
    val vietnameseVoices: StateFlow<List<VoiceInfo>> = _vietnameseVoices.asStateFlow()

    private val _activeEnginePackage = MutableStateFlow("")
    val activeEnginePackage: StateFlow<String> = _activeEnginePackage.asStateFlow()

    private val _installedEngines = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val installedEngines: StateFlow<List<Pair<String, String>>> = _installedEngines.asStateFlow()

    private val _statusMessage = MutableStateFlow("")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    suspend fun ensureInitialized(): Boolean {
        if (_isReady.value && tts != null) return true
        val existing = initDeferred
        if (existing != null) return existing.await()

        val deferred = CompletableDeferred<Boolean>()
        initDeferred = deferred
        try {
            val engine = TextToSpeech(appContext) { status ->
                val ok = status == TextToSpeech.SUCCESS
                if (ok) {
                    configureUtteranceListener()
                    refreshVoicesInternal()
                }
                _isReady.value = ok
                if (!ok) {
                    _statusMessage.value = "Không khởi tạo được bộ đọc giọng nói trên thiết bị."
                }
                deferred.complete(ok)
            }
            tts = engine
        } catch (e: Exception) {
            _statusMessage.value = "Lỗi khởi tạo TTS: ${e.localizedMessage ?: "không rõ"}"
            deferred.complete(false)
        }
        val result = deferred.await()
        initDeferred = null
        return result
    }

    fun refreshVoices() {
        scope.launch {
            if (ensureInitialized()) {
                refreshVoicesInternal()
            }
        }
    }

    private fun refreshVoicesInternal() {
        val engine = tts ?: return
        try {
            _activeEnginePackage.value = engine.defaultEngine.orEmpty()
            _installedEngines.value = engine.engines.orEmpty().map { it.name to it.label }

            val langResult = engine.isLanguageAvailable(Locale("vi", "VN"))
            val langAvailable = langResult >= TextToSpeech.LANG_AVAILABLE

            val allVoices = runCatching { engine.voices }.getOrNull().orEmpty()
            rawVoicesByName = allVoices.associateBy { it.name }

            val viVoices = allVoices
                .filter { v ->
                    val lang = v.locale?.language?.lowercase(Locale.ROOT)
                    lang == "vi" || v.name.lowercase(Locale.ROOT).contains("vi-vn") ||
                        v.name.lowercase(Locale.ROOT).contains("vie")
                }
                .sortedWith(
                    compareByDescending<Voice> { !it.isNetworkConnectionRequired }
                        .thenByDescending { it.quality }
                        .thenBy { it.name }
                )
                .mapIndexed { idx, v -> toVoiceInfo(v, idx) }

            _vietnameseVoices.value = viVoices
            _hasVietnameseVoice.value = langAvailable || viVoices.isNotEmpty()
            if (!_hasVietnameseVoice.value) {
                _statusMessage.value =
                    "Thiết bị chưa có gói giọng tiếng Việt. Hãy nhấn nút hướng dẫn bên dưới để tải."
            } else {
                _statusMessage.value =
                    "Tìm thấy ${viVoices.size} giọng đọc tiếng Việt thực tế trên thiết bị."
            }
        } catch (e: Exception) {
            _statusMessage.value = "Không đọc được danh sách giọng: ${e.localizedMessage ?: "lỗi"}"
        }
    }

    private fun toVoiceInfo(voice: Voice, index: Int): VoiceInfo {
        val lower = voice.name.lowercase(Locale.ROOT)
        val features = runCatching { voice.features.orEmpty() }.getOrDefault(emptySet())
            .joinToString(" ").lowercase(Locale.ROOT)
        val combined = "$lower $features"
        val genderHint = when {
            combined.contains("female") || combined.contains("-vief-") ||
                combined.contains("vie-f") || combined.contains("_f_") ||
                combined.contains("x-vic") || combined.contains("x-vie") && combined.contains("f") && !combined.contains("m") -> "Gợi ý: Nữ"
            combined.contains("male") || combined.contains("-viem-") ||
                combined.contains("vie-m") || combined.contains("_m_") -> "Gợi ý: Nam"
            else -> "Theo gói TTS"
        }
        val modeLabel = if (voice.isNetworkConnectionRequired) "Trực tuyến" else "Ngoại tuyến"
        val qualityLabel = when {
            voice.quality >= Voice.QUALITY_VERY_HIGH -> "Rất rõ"
            voice.quality >= Voice.QUALITY_HIGH -> "Rõ"
            voice.quality >= Voice.QUALITY_NORMAL -> "Chuẩn"
            else -> "Cơ bản"
        }
        val pretty = buildPrettyVoiceName(voice, index, modeLabel, qualityLabel)
        return VoiceInfo(
            name = voice.name,
            displayName = pretty,
            localeTag = voice.locale?.toLanguageTag().orEmpty().ifBlank { "vi-VN" },
            isNetworkConnectionRequired = voice.isNetworkConnectionRequired,
            quality = voice.quality,
            genderHint = genderHint
        )
    }

    private fun buildPrettyVoiceName(
        voice: Voice,
        index: Int,
        modeLabel: String,
        qualityLabel: String
    ): String {
        val cleanCode = voice.name
            .removePrefix("vi-vn-x-")
            .removePrefix("vi-VN-language")
            .replace("local", "cục bộ")
            .replace("network", "mạng")
            .replace("-", " ")
            .trim()
        val suffix = if (cleanCode.isNotBlank() && cleanCode.length <= 20) " ($cleanCode)" else ""
        return "Giọng tiếng Việt ${index + 1}$suffix • $modeLabel • $qualityLabel"
    }

    private fun configureUtteranceListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {
                currentUtteranceDeferred?.complete(Unit)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                currentUtteranceDeferred?.complete(Unit)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                currentUtteranceDeferred?.complete(Unit)
            }
        })
    }

    fun previewVoice(
        voiceName: String,
        sampleText: String,
        rate: Float,
        pitch: Float,
        volume: Float
    ) {
        speakSegments(
            segments = listOf(BriefingSegment(BriefingSection.TIME, sampleText)),
            settingsOverride = null,
            rate = rate,
            pitch = pitch,
            volume = volume,
            forcedVoiceName = voiceName,
            repeatCount = 1,
            repeatDelaySeconds = 0
        )
    }

    fun speakBriefing(
        segments: List<BriefingSegment>,
        settings: AppSettings,
        onComplete: (() -> Unit)? = null
    ) {
        speakSegments(
            segments = segments,
            settingsOverride = settings,
            rate = settings.speechRate,
            pitch = settings.speechPitch,
            volume = settings.speechVolume,
            forcedVoiceName = null,
            repeatCount = settings.repeatMode.count,
            repeatDelaySeconds = settings.repeatDelaySeconds,
            onComplete = onComplete
        )
    }

    fun speakSingle(
        text: String,
        settings: AppSettings,
        section: BriefingSection = BriefingSection.TIME,
        onComplete: (() -> Unit)? = null
    ) {
        speakSegments(
            segments = listOf(BriefingSegment(section, text)),
            settingsOverride = settings,
            rate = settings.speechRate,
            pitch = settings.speechPitch,
            volume = settings.speechVolume,
            forcedVoiceName = null,
            repeatCount = 1,
            repeatDelaySeconds = 0,
            onComplete = onComplete
        )
    }

    suspend fun speakBriefingAndWait(
        segments: List<BriefingSegment>,
        settings: AppSettings
    ) {
        if (!ensureInitialized()) return
        val engine = tts ?: return
        _isSpeaking.value = true
        try {
            val repeats = settings.repeatMode.count.coerceIn(1, 3)
            for (round in 1..repeats) {
                if (round > 1) {
                    delay(settings.repeatDelaySeconds * 1000L)
                }
                for (segment in segments) {
                    val voiceName = settings.effectiveVoiceFor(segment.section)
                    applyVoiceAndParams(engine, voiceName, settings.speechRate, settings.speechPitch)
                    speakChunkedAndWait(engine, segment.text, settings.speechVolume)
                }
            }
        } finally {
            _isSpeaking.value = false
        }
    }

    private fun speakSegments(
        segments: List<BriefingSegment>,
        settingsOverride: AppSettings?,
        rate: Float,
        pitch: Float,
        volume: Float,
        forcedVoiceName: String?,
        repeatCount: Int,
        repeatDelaySeconds: Int,
        onComplete: (() -> Unit)? = null
    ) {
        stop()
        playbackJob = scope.launch {
            if (!ensureInitialized()) {
                onComplete?.invoke()
                return@launch
            }
            val engine = tts ?: run {
                onComplete?.invoke()
                return@launch
            }
            _isSpeaking.value = true
            try {
                val safeRepeats = repeatCount.coerceIn(1, 3)
                for (round in 1..safeRepeats) {
                    if (round > 1 && repeatDelaySeconds > 0) {
                        delay(repeatDelaySeconds * 1000L)
                    }
                    for (segment in segments) {
                        val voiceName = forcedVoiceName
                            ?: settingsOverride?.effectiveVoiceFor(segment.section).orEmpty()
                        applyVoiceAndParams(engine, voiceName, rate, pitch)
                        speakChunkedAndWait(engine, segment.text, volume)
                    }
                }
            } finally {
                _isSpeaking.value = false
                onComplete?.invoke()
            }
        }
    }

    private fun applyVoiceAndParams(
        engine: TextToSpeech,
        voiceName: String,
        rate: Float,
        pitch: Float
    ) {
        val targetVoice = if (voiceName.isNotBlank()) rawVoicesByName[voiceName] else null
        if (targetVoice != null) {
            runCatching { engine.voice = targetVoice }
        } else {
            val firstVi = _vietnameseVoices.value.firstOrNull()?.let { rawVoicesByName[it.name] }
            if (firstVi != null) {
                runCatching { engine.voice = firstVi }
            } else {
                runCatching { engine.language = Locale("vi", "VN") }
            }
        }
        engine.setSpeechRate(rate.coerceIn(0.6f, 1.6f))
        engine.setPitch(pitch.coerceIn(0.6f, 1.5f))
    }

    private suspend fun speakChunkedAndWait(engine: TextToSpeech, fullText: String, volume: Float) {
        val maxLen = TextToSpeech.getMaxSpeechInputLength().coerceAtMost(3000)
        val chunks = splitIntoChunks(fullText, maxLen)
        for (chunk in chunks) {
            val utteranceId = UUID.randomUUID().toString()
            val deferred = CompletableDeferred<Unit>()
            currentUtteranceDeferred = deferred
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.1f, 1.0f))
            }
            val result = engine.speak(chunk, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (result == TextToSpeech.ERROR) {
                deferred.complete(Unit)
            }
            deferred.await()
        }
    }

    private fun splitIntoChunks(text: String, maxLen: Int): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.length <= maxLen) return listOf(trimmed)
        val result = mutableListOf<String>()
        var start = 0
        while (start < trimmed.length) {
            var end = (start + maxLen).coerceAtMost(trimmed.length)
            if (end < trimmed.length) {
                val lastPeriod = trimmed.lastIndexOf('.', end)
                val lastSpace = trimmed.lastIndexOf(' ', end)
                when {
                    lastPeriod > start -> end = lastPeriod + 1
                    lastSpace > start -> end = lastSpace
                }
            }
            result.add(trimmed.substring(start, end).trim())
            start = end
        }
        return result.filter { it.isNotEmpty() }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        currentUtteranceDeferred?.complete(Unit)
        currentUtteranceDeferred = null
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        _isReady.value = false
    }
}
