package com.legacyrecord.app.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.legacyrecord.app.audio.AudioRecorder
import com.legacyrecord.app.network.NetworkModule
import com.legacyrecord.app.ui.Memory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

/**
 * ViewModel for Legacy Record
 * Manages recording state and network operations
 */
class LegacyViewModel(application: Application) : AndroidViewModel(application) {
    
    private val audioRecorder = AudioRecorder(application)
    private val apiService = NetworkModule.apiService
    
    // UI State
    private val _uiState = MutableStateFlow(LegacyUiState())
    val uiState: StateFlow<LegacyUiState> = _uiState.asStateFlow()
    
    // Memories list
    private val _memories = MutableStateFlow<List<Memory>>(emptyList())
    val memories: StateFlow<List<Memory>> = _memories.asStateFlow()
    
    private val _isLoadingMemories = MutableStateFlow(false)
    val isLoadingMemories: StateFlow<Boolean> = _isLoadingMemories.asStateFlow()
    
    companion object {
        private const val TAG = "LegacyViewModel"
    }
    
    fun getBaseUrl(): String = NetworkModule.BASE_URL.removeSuffix("/")
    
    /**
     * Start audio recording
     */
    fun startRecording() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isRecording = true,
                transcription = "",
                error = null
            )
            
            audioRecorder.startRecording().onFailure { error ->
                Log.e(TAG, "Failed to start recording", error)
                _uiState.value = _uiState.value.copy(
                    isRecording = false,
                    error = "Failed to start recording: ${error.message}"
                )
            }
        }
    }
    
    /**
     * Stop recording and upload to server
     */
    fun stopRecording() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isUploading = true,
                uploadProgress = "Stopping recording..."
            )
            
            audioRecorder.stopRecording()
                .onSuccess { file ->
                    Log.d(TAG, "Recording saved, uploading to server...")
                    uploadToServer(file)
                }
                .onFailure { error ->
                    Log.e(TAG, "Failed to stop recording", error)
                    _uiState.value = _uiState.value.copy(
                        isRecording = false,
                        isUploading = false,
                        uploadProgress = null,
                        error = "Failed to save recording: ${error.message}"
                    )
                }
        }
    }
    
    /**
     * Upload audio file to backend server
     */
    private suspend fun uploadToServer(file: java.io.File) {
        try {
            _uiState.value = _uiState.value.copy(
                uploadProgress = "Preparing upload..."
            )
            
            Log.d(TAG, "Starting upload for file: ${file.name} (${file.length() / 1024}KB)")
            
            val audioPart = audioRecorder.prepareForUpload(file)
            
            _uiState.value = _uiState.value.copy(
                uploadProgress = "Uploading to neural processor..."
            )
            
            val uploadStart = System.currentTimeMillis()
            val response = apiService.uploadMemory(audioPart)
            val uploadTime = System.currentTimeMillis() - uploadStart
            
            Log.d(TAG, "Upload completed in ${uploadTime}ms, Status: ${response.code()}")
            
            if (response.isSuccessful) {
                val result = response.body()
                Log.i(TAG, "✓ Upload successful")
                Log.d(TAG, "Memory ID: ${result?.memory_id}")
                Log.d(TAG, "Transcription length: ${result?.transcription?.length} chars")
                
                if (result?.warning != null) {
                    Log.w(TAG, "Warning: ${result.warning}")
                }
                
                _uiState.value = _uiState.value.copy(
                    isRecording = false,
                    isUploading = false,
                    uploadProgress = null,
                    transcription = result?.transcription ?: "",
                    lastMemoryId = result?.memory_id,
                    error = null
                )
                
                // Cleanup temp file
                val deleted = file.delete()
                Log.d(TAG, "Temp file cleanup: ${if (deleted) "success" else "failed"}")
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Server error ${response.code()}: ${response.message()}")
                Log.e(TAG, "Error body: $errorBody")
                throw Exception("Server error: ${response.code()} ${response.message()}\n$errorBody")
            }
        } catch (e: java.net.ConnectException) {
            Log.e(TAG, "Connection failed: Cannot reach server", e)
            _uiState.value = _uiState.value.copy(
                isRecording = false,
                isUploading = false,
                uploadProgress = null,
                error = "Cannot connect to server.\n\nCheck:\n1. Server is running\n2. Correct IP in NetworkModule.kt\n3. Same network/hotspot\n4. Firewall allows port 8000"
            )
        } catch (e: java.net.SocketTimeoutException) {
            Log.e(TAG, "Upload timeout", e)
            _uiState.value = _uiState.value.copy(
                isRecording = false,
                isUploading = false,
                uploadProgress = null,
                error = "Upload timeout. File may be too large or server is slow."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Upload failed with exception", e)
            _uiState.value = _uiState.value.copy(
                isRecording = false,
                isUploading = false,
                uploadProgress = null,
                error = "Upload failed: ${e.message}\n\nCheck server logs for details."
            )
        }
    }
    
    /**
     * Clear error message
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    /**
     * Upload image for OCR text extraction
     */
    fun uploadImage(uri: Uri) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(
                    isUploading = true,
                    uploadProgress = "Processing image...",
                    transcription = "",
                    error = null
                )
                
                // Copy URI to temp file
                val inputStream = getApplication<Application>().contentResolver.openInputStream(uri)
                val tempFile = File(getApplication<Application>().cacheDir, "temp_image_${System.currentTimeMillis()}.jpg")
                inputStream?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                }
                
                Log.d(TAG, "Image copied to temp file: ${tempFile.name} (${tempFile.length() / 1024}KB)")
                
                val requestBody = tempFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
                val filePart = MultipartBody.Part.createFormData("file", tempFile.name, requestBody)
                
                _uiState.value = _uiState.value.copy(
                    uploadProgress = "Extracting text with OCR..."
                )
                
                val response = apiService.uploadImage(filePart)
                
                if (response.isSuccessful) {
                    val result = response.body()
                    Log.i(TAG, "✓ Image OCR successful")
                    
                    _uiState.value = _uiState.value.copy(
                        isUploading = false,
                        uploadProgress = null,
                        transcription = result?.transcription ?: "No text found in image",
                        lastMemoryId = result?.memory_id,
                        error = null
                    )
                } else {
                    throw Exception("Server error: ${response.code()} ${response.message()}")
                }
                
                tempFile.delete()
                
            } catch (e: Exception) {
                Log.e(TAG, "Image upload failed", e)
                _uiState.value = _uiState.value.copy(
                    isUploading = false,
                    uploadProgress = null,
                    error = "Image upload failed: ${e.message}"
                )
            }
        }
    }
    
    /**
     * Upload video for transcription
     */
    fun uploadVideo(uri: Uri) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(
                    isUploading = true,
                    uploadProgress = "Processing video...",
                    transcription = "",
                    error = null
                )
                
                // Copy URI to temp file
                val inputStream = getApplication<Application>().contentResolver.openInputStream(uri)
                val tempFile = File(getApplication<Application>().cacheDir, "temp_video_${System.currentTimeMillis()}.mp4")
                inputStream?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                }
                
                Log.d(TAG, "Video copied to temp file: ${tempFile.name} (${tempFile.length() / 1024}KB)")
                
                val requestBody = tempFile.asRequestBody("video/mp4".toMediaTypeOrNull())
                val filePart = MultipartBody.Part.createFormData("file", tempFile.name, requestBody)
                
                _uiState.value = _uiState.value.copy(
                    uploadProgress = "Extracting audio and transcribing..."
                )
                
                val response = apiService.uploadVideo(filePart)
                
                if (response.isSuccessful) {
                    val result = response.body()
                    Log.i(TAG, "✓ Video transcription successful")
                    
                    _uiState.value = _uiState.value.copy(
                        isUploading = false,
                        uploadProgress = null,
                        transcription = result?.transcription ?: "No speech detected in video",
                        lastMemoryId = result?.memory_id,
                        error = null
                    )
                } else {
                    throw Exception("Server error: ${response.code()} ${response.message()}")
                }
                
                tempFile.delete()
                
            } catch (e: Exception) {
                Log.e(TAG, "Video upload failed", e)
                _uiState.value = _uiState.value.copy(
                    isUploading = false,
                    uploadProgress = null,
                    error = "Video upload failed: ${e.message}"
                )
            }
        }
    }
    
    /**
     * Check server connectivity
     */
    fun checkServerStatus() {
        viewModelScope.launch {
            try {
                val response = apiService.getStatus()
                if (response.isSuccessful) {
                    val status = response.body()
                    Log.d(TAG, "Server online: ${status?.service} v${status?.version}")
                    _uiState.value = _uiState.value.copy(
                        serverOnline = true,
                        totalMemories = status?.memories_stored ?: 0
                    )
                } else {
                    _uiState.value = _uiState.value.copy(serverOnline = false)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Server check failed", e)
                _uiState.value = _uiState.value.copy(serverOnline = false)
            }
        }
    }
    
    /**
     * Load all memories from server
     */
    fun loadMemories() {
        viewModelScope.launch {
            try {
                _isLoadingMemories.value = true
                val response = apiService.getTimeline()
                if (response.isSuccessful) {
                    val timelineResponse = response.body()
                    val memoryList = timelineResponse?.timeline?.map { item ->
                        Memory(
                            id = item.id,
                            type = item.metadata["type"] as? String ?: "unknown",
                            filename = item.metadata["filename"] as? String ?: "",
                            timestamp = item.metadata["timestamp"] as? String ?: "",
                            transcription = item.metadata["transcription"] as? String,
                            latitude = (item.metadata["latitude"] as? Number)?.toDouble(),
                            longitude = (item.metadata["longitude"] as? Number)?.toDouble()
                        )
                    } ?: emptyList()
                    
                    _memories.value = memoryList
                    Log.d(TAG, "Loaded ${memoryList.size} memories")
                } else {
                    Log.e(TAG, "Failed to load memories: ${response.code()}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading memories", e)
            } finally {
                _isLoadingMemories.value = false
            }
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        audioRecorder.cleanupTempFiles()
    }
}

/**
 * UI State Data Class
 */
data class LegacyUiState(
    val isRecording: Boolean = false,
    val isUploading: Boolean = false,
    val uploadProgress: String? = null,
    val transcription: String = "",
    val lastMemoryId: String? = null,
    val error: String? = null,
    val serverOnline: Boolean = false,
    val totalMemories: Int = 0
)
