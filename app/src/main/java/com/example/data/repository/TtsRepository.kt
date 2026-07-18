package com.example.data.repository

import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.api.RetrofitClient
import com.example.data.model.Content
import com.example.data.model.GenerateContentRequest
import com.example.data.model.GenerationConfig
import com.example.data.model.Part
import com.example.data.model.PrebuiltVoiceConfig
import com.example.data.model.SpeechConfig
import com.example.data.model.VoiceConfig
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

class TtsRepository(private val context: Context) {

    private val apiService = RetrofitClient.service
    private val modelName = "gemini-2.5-flash-preview-tts"

    /**
     * Splits long Sinhala text into paragraph and sentence groups without breaking mid-sentence.
     */
    fun splitIntoChunks(text: String, maxCharsPerChunk: Int = 400): List<String> {
        val paragraphs = text.split(Regex("\\n+")).filter { it.trim().isNotEmpty() }
        val chunks = mutableListOf<String>()

        for (paragraph in paragraphs) {
            // Split sentences by standard punctuation boundaries
            val sentences = paragraph.split(Regex("(?<=[.!?\\u0D80-\\u0DFF])\\s+")).filter { it.trim().isNotEmpty() }
            val currentChunk = StringBuilder()

            for (sentence in sentences) {
                val trimmed = sentence.trim()
                if (trimmed.isEmpty()) continue

                if (currentChunk.isNotEmpty() && currentChunk.length + trimmed.length > maxCharsPerChunk) {
                    chunks.add(currentChunk.toString().trim())
                    currentChunk.setLength(0)
                }
                if (currentChunk.isNotEmpty()) {
                    currentChunk.append(" ")
                }
                currentChunk.append(trimmed)
            }

            if (currentChunk.isNotEmpty()) {
                chunks.add(currentChunk.toString().trim())
            }
        }
        return chunks
    }

    /**
     * Hashes string inputs to generate a unique cache filename.
     */
    private fun generateCacheKey(text: String, voice: String, style: String): String {
        val rawString = "$text|$voice|$style"
        val digest = MessageDigest.getInstance("MD5").digest(rawString.toByteArray())
        val hash = digest.joinToString("") { "%02x".format(it) }
        return "tts_chunk_${hash}.wav"
    }

    /**
     * Fetches TTS audio for a single chunk. Looks in the disk cache first.
     */
    suspend fun getAudioForChunk(
        text: String,
        voiceName: String,
        stylePrompt: String,
        stylePresetName: String
    ): File {
        val cacheFileName = generateCacheKey(text, voiceName, stylePresetName)
        val cacheFile = File(context.cacheDir, cacheFileName)

        if (cacheFile.exists() && cacheFile.length() > 0) {
            Log.d("TtsRepository", "Cache HIT for chunk: $cacheFileName")
            return cacheFile
        }

        Log.d("TtsRepository", "Cache MISS. Requesting Gemini TTS for chunk: $cacheFileName")
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("Gemini API Key is not configured. Please add your key to the Secrets panel in AI Studio.")
        }

        // Formulate instructions and content
        val promptText = "Generate natural-sounding Sinhala speech for the following text. Do not include any extra commentary, translation, introduction, or text outside the raw sentence content:\n---\n$text\n---"

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = promptText)))
            ),
            generationConfig = GenerationConfig(
                responseModalities = listOf("AUDIO"),
                speechConfig = SpeechConfig(
                    voiceConfig = VoiceConfig(
                        prebuiltVoiceConfig = PrebuiltVoiceConfig(voiceName = voiceName)
                    )
                ),
                temperature = 0.5f
            ),
            systemInstruction = Content(
                parts = listOf(Part(text = stylePrompt))
            )
        )

        val response = apiService.generateSpeech(modelName, apiKey, request)
        val candidate = response.candidates?.firstOrNull()
            ?: throw IllegalStateException("No speech generation candidates received from Gemini.")

        val part = candidate.content?.parts?.firstOrNull { it.inlineData != null }
            ?: throw IllegalStateException("The response did not contain any valid audio inlineData.")

        val audioBase64 = part.inlineData?.data
            ?: throw IllegalStateException("Audio data is empty in response part.")

        val audioBytes = Base64.decode(audioBase64, Base64.DEFAULT)

        // Cache the file to disk
        cacheFile.writeBytes(audioBytes)
        Log.d("TtsRepository", "Cached TTS chunk to ${cacheFile.absolutePath}")

        return cacheFile
    }

    /**
     * Stitches multiple chunk audio files into a single seamless audio file.
     * Supports both WAV (RIFF headers re-alignment) and direct MP3 byte merging.
     */
    fun stitchAudioFiles(chunkFiles: List<File>, outputFile: File) {
        if (chunkFiles.isEmpty()) return
        if (chunkFiles.size == 1) {
            chunkFiles[0].copyTo(outputFile, overwrite = true)
            return
        }

        val firstFileBytes = chunkFiles[0].readBytes()
        val isWav = firstFileBytes.size >= 4 &&
                firstFileBytes[0] == 'R'.toByte() &&
                firstFileBytes[1] == 'I'.toByte() &&
                firstFileBytes[2] == 'F'.toByte() &&
                firstFileBytes[3] == 'F'.toByte()

        if (isWav) {
            Log.d("TtsRepository", "Stitching WAV files. Auto-calculating WAV subchunk sizes...")
            val outputStream = FileOutputStream(outputFile)
            // Write the first file full header and raw audio
            outputStream.write(firstFileBytes)

            var totalDataSize = firstFileBytes.size - 44

            for (i in 1 until chunkFiles.size) {
                val bytes = chunkFiles[i].readBytes()
                if (bytes.size > 44) {
                    // Skip the 44-byte WAV header for secondary files to concatenate seamlessly
                    outputStream.write(bytes, 44, bytes.size - 44)
                    totalDataSize += (bytes.size - 44)
                }
            }
            outputStream.flush()
            outputStream.close()

            // Update header sizes in the final stitched file
            val fileData = outputFile.readBytes()
            if (fileData.size >= 44) {
                // Subchunk2Size (raw audio data length) at offset 40
                val dataSizeBuffer = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(totalDataSize).array()
                System.arraycopy(dataSizeBuffer, 0, fileData, 40, 4)

                // ChunkSize (overall file size - 8) at offset 4
                val chunkSizeBuffer = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(totalDataSize + 36).array()
                System.arraycopy(chunkSizeBuffer, 0, fileData, 4, 4)

                // Save back stitched bytes
                outputFile.writeBytes(fileData)
                Log.d("TtsRepository", "WAV stitching complete. Total data size: $totalDataSize bytes.")
            }
        } else {
            Log.d("TtsRepository", "Stitching MP3/generic audio files via direct byte concatenation...")
            val outputStream = FileOutputStream(outputFile)
            for (file in chunkFiles) {
                outputStream.write(file.readBytes())
            }
            outputStream.flush()
            outputStream.close()
            Log.d("TtsRepository", "Concatenation complete.")
        }
    }
}
