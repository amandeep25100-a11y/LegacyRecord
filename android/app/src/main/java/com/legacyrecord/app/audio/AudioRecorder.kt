package com.legacyrecord.app.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

/**
 * AudioRecorder - Manages audio recording functionality
 * Uses MediaRecorder API for simple, reliable recording
 */
class AudioRecorder(private val context: Context) {
    
    private var mediaRecorder: MediaRecorder? = null
    private var currentRecordingFile: File? = null
    private var isRecording = false
    
    companion object {
        private const val TAG = "AudioRecorder"
        private const val AUDIO_FORMAT = ".m4a"
        private const val BIT_RATE = 128000
        private const val SAMPLE_RATE = 44100
    }
    
    /**
     * Initialize and start recording
     */
    @Suppress("DEPRECATION")
    fun startRecording(): Result<String> {
        return try {
            if (isRecording) {
                return Result.failure(IllegalStateException("Already recording"))
            }
            
            // Create timestamped file
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "recording_$timestamp$AUDIO_FORMAT"
            currentRecordingFile = File(context.cacheDir, fileName)
            
            // Initialize MediaRecorder (handling API level differences)
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(BIT_RATE)
                setAudioSamplingRate(SAMPLE_RATE)
                setOutputFile(currentRecordingFile?.absolutePath)
                
                try {
                    prepare()
                    start()
                    isRecording = true
                    Log.d(TAG, "Recording started: ${currentRecordingFile?.name}")
                } catch (e: IOException) {
                    Log.e(TAG, "MediaRecorder prepare failed", e)
                    throw e
                }
            }
            
            Result.success(fileName)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            cleanup()
            Result.failure(e)
        }
    }
    
    /**
     * Stop recording and return the file
     */
    fun stopRecording(): Result<File> {
        return try {
            if (!isRecording) {
                return Result.failure(IllegalStateException("Not recording"))
            }
            
            mediaRecorder?.apply {
                try {
                    stop()
                    Log.d(TAG, "Recording stopped")
                } catch (e: RuntimeException) {
                    Log.e(TAG, "MediaRecorder stop failed", e)
                    // Continue to cleanup even if stop fails
                }
                release()
            }
            mediaRecorder = null
            isRecording = false
            
            val file = currentRecordingFile
            currentRecordingFile = null
            
            if (file?.exists() == true && file.length() > 0) {
                Log.d(TAG, "Recording saved: ${file.name} (${file.length()} bytes)")
                Result.success(file)
            } else {
                Result.failure(IOException("Recording file is invalid or empty"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop recording", e)
            cleanup()
            Result.failure(e)
        }
    }
    
    /**
     * Cancel recording and delete file
     */
    fun cancelRecording() {
        try {
            if (isRecording) {
                mediaRecorder?.apply {
                    try {
                        stop()
                    } catch (e: RuntimeException) {
                        Log.w(TAG, "Stop failed during cancel", e)
                    }
                    release()
                }
            }
            
            currentRecordingFile?.delete()
            cleanup()
            Log.d(TAG, "Recording cancelled")
        } catch (e: Exception) {
            Log.e(TAG, "Error during cancel", e)
            cleanup()
        }
    }
    
    /**
     * Check if currently recording
     */
    fun isRecording(): Boolean = isRecording
    
    /**
     * Convert File to MultipartBody.Part for upload
     */
    suspend fun prepareForUpload(file: File): MultipartBody.Part = withContext(Dispatchers.IO) {
        val requestBody = file.asRequestBody("audio/m4a".toMediaTypeOrNull())
        MultipartBody.Part.createFormData("file", file.name, requestBody)
    }
    
    /**
     * Cleanup resources
     */
    private fun cleanup() {
        mediaRecorder?.release()
        mediaRecorder = null
        isRecording = false
        currentRecordingFile = null
    }
    
    /**
     * Clean up temporary files
     */
    fun cleanupTempFiles() {
        context.cacheDir.listFiles()?.filter { 
            it.name.startsWith("recording_") && it.extension == "m4a"
        }?.forEach { file ->
            if (file != currentRecordingFile) {
                file.delete()
                Log.d(TAG, "Cleaned up: ${file.name}")
            }
        }
    }
}
