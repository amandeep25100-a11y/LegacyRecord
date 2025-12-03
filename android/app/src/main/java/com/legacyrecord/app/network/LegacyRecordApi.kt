package com.legacyrecord.app.network

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

/**
 * API interface for Legacy Record backend
 */
interface LegacyRecordApi {
    
    /**
     * Health check endpoint
     */
    @GET("/")
    suspend fun getStatus(): Response<StatusResponse>
    
    /**
     * Upload audio file for transcription
     */
    @Multipart
    @POST("/upload_audio")
    suspend fun uploadMemory(
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>
    
    /**
     * Upload image for OCR text extraction
     */
    @Multipart
    @POST("/upload_image")
    suspend fun uploadImage(
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>
    
    /**
     * Upload video for transcription
     */
    @Multipart
    @POST("/upload_video")
    suspend fun uploadVideo(
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>
    
    /**
     * Search stored memories
     */
    @GET("/search-memories/")
    suspend fun searchMemories(
        @Query("query") query: String,
        @Query("limit") limit: Int = 5
    ): Response<SearchResponse>
    
    /**
     * Get server statistics
     */
    @GET("/stats/")
    suspend fun getStats(): Response<StatsResponse>
    
    /**
     * Get memories timeline
     */
    @GET("/memories/timeline")
    suspend fun getTimeline(): Response<TimelineResponse>
}

/**
 * Response data classes
 */
data class StatusResponse(
    val status: String,
    val service: String,
    val version: String,
    val memories_stored: Int
)

data class UploadResponse(
    val status: String,
    val transcription: String,
    val memory_id: String? = null,
    val metadata: UploadMetadata? = null,
    val warning: String? = null,
    val file_saved: String? = null
)

data class UploadMetadata(
    val duration: Double,
    val language: String,
    val confidence: Double,
    val stored_at: String
)

data class SearchResponse(
    val query: String,
    val results_found: Int,
    val memories: List<MemoryResult>
)

data class MemoryResult(
    val id: String,
    val text: String,
    val metadata: Map<String, Any>,
    val similarity: Double
)

data class StatsResponse(
    val total_memories: Int,
    val storage_path: String,
    val database_path: String,
    val models: ModelsInfo
)

data class ModelsInfo(
    val whisper: String,
    val embeddings: String
)

data class TimelineResponse(
    val success: Boolean,
    val total: Int,
    val timeline: List<TimelineMemory>
)

data class TimelineMemory(
    val id: String,
    val metadata: Map<String, Any>,
    val content: String
)
