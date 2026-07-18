package com.example.ui.viewmodel

import android.app.Application
import android.media.MediaPlayer
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.TtsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class VoiceOption(
    val id: String,
    val name: String,
    val gender: String,
    val description: String
)

data class StylePreset(
    val id: String,
    val name: String,
    val description: String,
    val systemPrompt: String
)

class TtsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TtsRepository(application)

    // Preset options
    val voices = listOf(
        VoiceOption("Puck", "Puck", "Male (Default)", "Crisp, masculine tone with balanced delivery"),
        VoiceOption("Charon", "Charon", "Male", "Deep, resonant, authoritative documentary style"),
        VoiceOption("Kore", "Kore", "Female", "Warm, crystal-clear, approachable presentation presence"),
        VoiceOption("Fenrir", "Fenrir", "Male", "Enigmatic, expressive voice with dramatic nuance"),
        VoiceOption("Aoede", "Aoede", "Female", "Elegant, melodious, highly articulate storytelling quality")
    )

    val styles = listOf(
        StylePreset(
            "Conversational",
            "Conversational",
            "Casual, relaxed, like talking to a friend",
            "You are a real Sri Lankan person speaking in a casual, relaxed, and natural tone, as if talking directly to a friend. Maintain standard speaking speed with natural pauses after punctuation. Do not sound robotic."
        ),
        StylePreset(
            "Friendly",
            "Friendly & Warm",
            "Approachable, welcoming, great for explainer intros",
            "Speak in an approachable, warm, welcoming, and comforting Sinhala voice. Excellent for explainer videos, intro greetings, and comforting guides. Keep the pitch friendly and inviting."
        ),
        StylePreset(
            "Energetic",
            "Energetic & Fun",
            "Upbeat, higher energy, perfect for social hooks",
            "Speak in an upbeat, high-energy, fun, and highly engaging Sinhala tone. Use expressive pitch variation, higher energy, and playful delivery. Great for attention-grabbing hooks."
        ),
        StylePreset(
            "Storytelling",
            "Storytelling",
            "Dramatic pacing, natural suspense in pauses",
            "You are a traditional Sri Lankan storyteller narrating a story. Use dramatic pacing, natural pauses for suspense, and rich emotional expression. Vary the delivery speed to build wonder."
        ),
        StylePreset(
            "Professional",
            "Professional & Clear",
            "Neutral, informative, documentary narration",
            "Speak in a formal, highly informative, clear, and neutral documentary-style Sinhala voice. Maintain a steady, confident pace and clear pronunciation of all syllables. Excellent for tutorials and presentations."
        ),
        StylePreset(
            "Excited",
            "Excited / Hype",
            "Fast-paced, enthusiastic, great for CTA promos",
            "Speak in an extremely enthusiastic, fast-paced, high-hype Sinhala tone. High energy, dramatic emphasis on key words, and high pitch variation. Best for exciting reveals and call-to-actions."
        )
    )

    // --- UI State Variables ---
    private val _textInput = MutableStateFlow("")
    val textInput: StateFlow<String> = _textInput.asStateFlow()

    private val _selectedVoice = MutableStateFlow(voices[0])
    val selectedVoice: StateFlow<VoiceOption> = _selectedVoice.asStateFlow()

    private val _selectedStyle = MutableStateFlow(styles[0])
    val selectedStyle: StateFlow<StylePreset> = _selectedStyle.asStateFlow()

    // Generation State
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _generationProgress = MutableStateFlow(0f)
    val generationProgress: StateFlow<Float> = _generationProgress.asStateFlow()

    private val _progressMessage = MutableStateFlow("")
    val progressMessage: StateFlow<String> = _progressMessage.asStateFlow()

    private val _estimatedDurationSec = MutableStateFlow(0)
    val estimatedDurationSec: StateFlow<Int> = _estimatedDurationSec.asStateFlow()

    // Playback State
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playbackProgress = MutableStateFlow(0f)
    val playbackProgress: StateFlow<Float> = _playbackProgress.asStateFlow()

    private val _playbackTimeElapsed = MutableStateFlow("00:00")
    val playbackTimeElapsed: StateFlow<String> = _playbackTimeElapsed.asStateFlow()

    private val _playbackTimeRemaining = MutableStateFlow("00:00")
    val playbackTimeRemaining: StateFlow<String> = _playbackTimeRemaining.asStateFlow()

    private val _finalAudioFile = MutableStateFlow<File?>(null)
    val finalAudioFile: StateFlow<File?> = _finalAudioFile.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Internal Media playback tracker
    private var mediaPlayer: MediaPlayer? = null
    private var playbackJob: Job? = null

    init {
        // Default text content for quick onboarding
        _textInput.value = "ආයුබෝවන්! සිංහල වොයිස් ඒ.අයි. වෙත ඔබව සාදරයෙන් පිළිගනිමු. ඔබගේ ඕනෑම ලිඛිත සටහනක් ඉතාමත් පැහැදිලි, ස්වභාවික සිංහල කටහඬක් බවට පත් කිරීමට අපට පුළුවන්."
        recalculateEstimatedDuration()
    }

    fun setTextInput(text: String) {
        _textInput.value = text
        recalculateEstimatedDuration()
    }

    fun selectVoice(voice: VoiceOption) {
        _selectedVoice.value = voice
    }

    fun selectStyle(style: StylePreset) {
        _selectedStyle.value = style
    }

    fun clearError() {
        _errorMessage.value = null
    }

    private fun recalculateEstimatedDuration() {
        val text = _textInput.value
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) {
            _estimatedDurationSec.value = 0
            return
        }
        // Average speech rate is around 2 words per second in Sinhala
        val estimatedSec = (words.size / 1.8).toInt().coerceAtLeast(2)
        _estimatedDurationSec.value = estimatedSec
    }

    /**
     * Synthesize only the first chunk of the script as a quick styling test.
     */
    fun generatePreview() {
        val text = _textInput.value.trim()
        if (text.isEmpty()) {
            _errorMessage.value = "කරුණාකර ප්‍රකාශය ඇතුළත් කරන්න (Please enter a script to generate)."
            return
        }

        stopAudio()
        _isGenerating.value = true
        _generationProgress.value = 0f
        _progressMessage.value = "පෙරදසුන සූදානම් කරමින් (Preparing Style Preview)..."
        _finalAudioFile.value = null
        _errorMessage.value = null

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val chunks = repository.splitIntoChunks(text)
                if (chunks.isEmpty()) {
                    throw IllegalStateException("No text chunks generated.")
                }

                val previewChunk = chunks.first()
                _progressMessage.value = "පළමු කොටස උත්පාදනය වෙමින් පවතී (Generating first style block)..."
                _generationProgress.value = 0.5f

                val chunkFile = repository.getAudioForChunk(
                    text = previewChunk,
                    voiceName = _selectedVoice.value.id,
                    stylePrompt = _selectedStyle.value.systemPrompt,
                    stylePresetName = _selectedStyle.value.id
                )

                // The output file is a single preview chunk file
                val previewFile = File(getApplication<Application>().cacheDir, "preview_stitch.wav")
                chunkFile.copyTo(previewFile, overwrite = true)

                withContext(Dispatchers.Main) {
                    _finalAudioFile.value = previewFile
                    _isGenerating.value = false
                    _generationProgress.value = 1f
                    _progressMessage.value = "පෙරදසුන සූදානම්! (Preview Ready)"
                    // Auto play preview for a highly responsive UX
                    playAudio(previewFile)
                }

            } catch (e: Exception) {
                Log.e("TtsViewModel", "Preview generation failed", e)
                withContext(Dispatchers.Main) {
                    _errorMessage.value = "Preview Failed: ${e.localizedMessage ?: e.message}"
                    _isGenerating.value = false
                }
            }
        }
    }

    /**
     * Synthesizes the entire script. Splits, fetches chunks, caches them, and auto-stitches.
     */
    fun generateFullScript() {
        val text = _textInput.value.trim()
        if (text.isEmpty()) {
            _errorMessage.value = "කරුණාකර ප්‍රකාශය ඇතුළත් කරන්න (Please enter a script to generate)."
            return
        }

        stopAudio()
        _isGenerating.value = true
        _generationProgress.value = 0f
        _progressMessage.value = "පිටපත විශ්ලේෂණය කරමින් (Analyzing script boundaries)..."
        _finalAudioFile.value = null
        _errorMessage.value = null

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val chunks = repository.splitIntoChunks(text)
                if (chunks.isEmpty()) {
                    throw IllegalStateException("The script could not be partitioned into voice-renderable blocks.")
                }

                val totalChunks = chunks.size
                Log.d("TtsViewModel", "Total chunks to process: $totalChunks")

                val chunkFiles = mutableListOf<File>()

                for ((index, chunkText) in chunks.withIndex()) {
                    val chunkNum = index + 1
                    _progressMessage.value = "වොයිස් බ්ලොක්ස් සැකසෙමින්: $chunkNum / $totalChunks (Chunk $chunkNum of $totalChunks)..."
                    _generationProgress.value = (index.toFloat() / totalChunks)

                    // Fetch individual chunk audio (repository leverages disk caching)
                    val chunkFile = repository.getAudioForChunk(
                        text = chunkText,
                        voiceName = _selectedVoice.value.id,
                        stylePrompt = _selectedStyle.value.systemPrompt,
                        stylePresetName = _selectedStyle.value.id
                    )
                    chunkFiles.add(chunkFile)
                }

                _progressMessage.value = "ශබ්ද දත්ත ඒකාබද්ධ කරමින් (Merging vocal samples)..."
                _generationProgress.value = 0.95f

                // Stitch all audio files together
                val finalStitchedFile = File(getApplication<Application>().cacheDir, "sinhala_voice_synthesized.wav")
                repository.stitchAudioFiles(chunkFiles, finalStitchedFile)

                withContext(Dispatchers.Main) {
                    _finalAudioFile.value = finalStitchedFile
                    _isGenerating.value = false
                    _generationProgress.value = 1f
                    _progressMessage.value = "උත්පාදනය සාර්ථකයි! (Synthesis Successful)"
                    // Auto play on successful full script generation
                    playAudio(finalStitchedFile)
                }

            } catch (e: Exception) {
                Log.e("TtsViewModel", "Full script generation failed", e)
                withContext(Dispatchers.Main) {
                    _errorMessage.value = "Synthesis Failed: ${e.localizedMessage ?: e.message}"
                    _isGenerating.value = false
                }
            }
        }
    }

    // --- Audio Control Functions ---

    fun playAudio(file: File) {
        stopAudio()
        try {
            _isPlaying.value = true
            _playbackProgress.value = 0f

            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                start()

                setOnCompletionListener {
                    _isPlaying.value = false
                    _playbackProgress.value = 1f
                    _playbackTimeElapsed.value = formatTime(duration)
                    _playbackTimeRemaining.value = "00:00"
                    playbackJob?.cancel()
                }
            }

            playbackJob = viewModelScope.launch(Dispatchers.Main) {
                while (mediaPlayer?.isPlaying == true) {
                    val current = mediaPlayer?.currentPosition ?: 0
                    val total = mediaPlayer?.duration ?: 1
                    _playbackProgress.value = current.toFloat() / total
                    _playbackTimeElapsed.value = formatTime(current)
                    _playbackTimeRemaining.value = formatTime((total - current).coerceAtLeast(0))
                    delay(100)
                }
            }
        } catch (e: Exception) {
            Log.e("TtsViewModel", "Playback error", e)
            _errorMessage.value = "Playback Error: ${e.message}"
            _isPlaying.value = false
        }
    }

    fun togglePlayPause() {
        val file = _finalAudioFile.value ?: return
        if (_isPlaying.value) {
            pauseAudio()
        } else {
            resumeAudio(file)
        }
    }

    private fun pauseAudio() {
        mediaPlayer?.let {
            if (it.isPlaying) {
                it.pause()
                _isPlaying.value = false
                playbackJob?.cancel()
            }
        }
    }

    private fun resumeAudio(file: File) {
        mediaPlayer?.let {
            it.start()
            _isPlaying.value = true
            
            playbackJob?.cancel()
            playbackJob = viewModelScope.launch(Dispatchers.Main) {
                while (mediaPlayer?.isPlaying == true) {
                    val current = mediaPlayer?.currentPosition ?: 0
                    val total = mediaPlayer?.duration ?: 1
                    _playbackProgress.value = current.toFloat() / total
                    _playbackTimeElapsed.value = formatTime(current)
                    _playbackTimeRemaining.value = formatTime((total - current).coerceAtLeast(0))
                    delay(100)
                }
            }
            return
        }
        // If player was released, start a fresh play
        playAudio(file)
    }

    fun stopAudio() {
        playbackJob?.cancel()
        playbackJob = null
        mediaPlayer?.let {
            try {
                if (it.isPlaying) {
                    it.stop()
                }
            } catch (e: Exception) {}
            it.release()
        }
        mediaPlayer = null
        _isPlaying.value = false
    }

    private fun formatTime(ms: Int): String {
        val totalSecs = ms / 1000
        val mins = totalSecs / 60
        val secs = totalSecs % 60
        return "%02d:%02d".format(mins, secs)
    }

    override fun onCleared() {
        super.onCleared()
        stopAudio()
    }
}
