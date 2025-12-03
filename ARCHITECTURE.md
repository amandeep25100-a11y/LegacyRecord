# Legacy Record - System Architecture

## High-Level Overview

```
┌─────────────────────────────────────────────────────────────┐
│                    LEGACY RECORD SYSTEM                      │
│                  Privacy-First Memory Capture                │
└─────────────────────────────────────────────────────────────┘

┌──────────────────────┐         HTTP/REST        ┌──────────────────────┐
│   Android App        │◄──────────────────────────►│   Python Server     │
│   "The Ear"          │    (Local Hotspot/Wi-Fi)   │   "The Brain"       │
│                      │                            │                     │
│  ┌────────────────┐  │                            │  ┌──────────────┐   │
│  │ Futuristic UI  │  │                            │  │  FastAPI     │   │
│  │ (Compose)      │  │                            │  │  REST API    │   │
│  └────────┬───────┘  │                            │  └──────┬───────┘   │
│           │          │                            │         │           │
│  ┌────────▼───────┐  │    ┌──────────────┐       │  ┌──────▼───────┐   │
│  │ViewModel       │  │    │ Audio File   │       │  │ AI Engine    │   │
│  │ (State Mgmt)   │  │    │  (.m4a)      │       │  │              │   │
│  └────────┬───────┘  │    └──────┬───────┘       │  │ ┌──────────┐ │   │
│           │          │           │               │  │ │ faster-  │ │   │
│  ┌────────▼───────┐  │           │               │  │ │ whisper  │ │   │
│  │ AudioRecorder  │──┼───────────┘               │  │ │ (CUDA)   │ │   │
│  │ (MediaRecord)  │  │                            │  │ └────┬─────┘ │   │
│  └────────────────┘  │                            │  │      │       │   │
│                      │                            │  │ ┌────▼─────┐ │   │
│  ┌────────────────┐  │                            │  │ │ Sentence │ │   │
│  │ Retrofit2      │  │                            │  │ │Transform │ │   │
│  │ (HTTP Client)  │  │                            │  │ └────┬─────┘ │   │
│  └────────────────┘  │                            │  └──────┬───────┘   │
│                      │                            │         │           │
│  Jetpack Compose     │                            │  ┌──────▼───────┐   │
│  Material 3          │                            │  │  ChromaDB    │   │
│  Kotlin Coroutines   │                            │  │  (Vectors)   │   │
└──────────────────────┘                            └──────────────────────┘
    Min SDK: 26                                         Python 3.10+
    Target SDK: 34                                      CUDA 12.1+
```

---

## Data Flow Diagram

```
User Action → Audio Capture → Network Upload → AI Processing → Storage

┌─────────────┐
│   User      │
│  (Speaks)   │
└──────┬──────┘
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│  STEP 1: AUDIO RECORDING (Android)                      │
├─────────────────────────────────────────────────────────┤
│  1. Tap futuristic record button                        │
│  2. MediaRecorder captures audio (AAC, 44.1kHz)        │
│  3. Save to cache as .m4a file                          │
│  4. Tap stop button                                     │
└──────┬──────────────────────────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│  STEP 2: NETWORK UPLOAD (Retrofit)                      │
├─────────────────────────────────────────────────────────┤
│  1. Convert File to MultipartBody.Part                  │
│  2. POST to http://PC_IP:8000/upload-memory/           │
│  3. Show "Uploading..." progress indicator              │
└──────┬──────────────────────────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│  STEP 3: SERVER RECEIVES (FastAPI)                      │
├─────────────────────────────────────────────────────────┤
│  1. Validate file type (.m4a, .wav, .mp3, etc.)        │
│  2. Save to memories/ folder with timestamp             │
│  3. Queue for AI processing                             │
└──────┬──────────────────────────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│  STEP 4: AI TRANSCRIPTION (faster-whisper)              │
├─────────────────────────────────────────────────────────┤
│  1. Load audio file from disk                           │
│  2. Run Whisper model on GPU (int8 quantization)       │
│  3. Generate text segments with timestamps              │
│  4. Combine into full transcription                     │
│  Duration: ~1-2 seconds for 10-second audio (RTX 4050) │
└──────┬──────────────────────────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│  STEP 5: VECTOR EMBEDDING (sentence-transformers)       │
├─────────────────────────────────────────────────────────┤
│  1. Input: Transcription text                           │
│  2. Model: all-MiniLM-L6-v2                            │
│  3. Output: 384-dimensional vector                      │
│  4. Used for semantic similarity search                 │
└──────┬──────────────────────────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│  STEP 6: VECTOR STORAGE (ChromaDB)                      │
├─────────────────────────────────────────────────────────┤
│  1. Store document (transcription text)                 │
│  2. Store embedding (vector)                            │
│  3. Store metadata (timestamp, duration, language)      │
│  4. Persist to disk (chromadb_storage/)                │
└──────┬──────────────────────────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│  STEP 7: RESPONSE TO APP                                │
├─────────────────────────────────────────────────────────┤
│  JSON Response:                                         │
│  {                                                       │
│    "status": "success",                                 │
│    "transcription": "User's spoken words...",          │
│    "memory_id": "memory_20231201_143022",              │
│    "metadata": {                                        │
│      "duration": 15.3,                                  │
│      "language": "en",                                  │
│      "confidence": 0.98                                 │
│    }                                                     │
│  }                                                       │
└──────┬──────────────────────────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│  STEP 8: UI UPDATE (Android)                            │
├─────────────────────────────────────────────────────────┤
│  1. ViewModel receives response                         │
│  2. Update UI state (isUploading = false)              │
│  3. Display transcription in glassmorphic panel         │
│  4. Animate transition with neon accent                 │
│  5. Clean up temp audio file                            │
└─────────────────────────────────────────────────────────┘
       │
       ▼
┌─────────────┐
│   User      │
│ (Reads Text)│
└─────────────┘
```

---

## Component Architecture

### Android App Layers

```
┌──────────────────────────────────────────────────┐
│                  UI Layer                         │
│  ┌────────────────────────────────────────────┐  │
│  │  MainActivity.kt                           │  │
│  │  - Activity lifecycle                      │  │
│  │  - Permission handling                     │  │
│  │  - Theme setup                             │  │
│  └────────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────────┐  │
│  │  FuturisticUI.kt (Composables)            │  │
│  │  - HeaderSection()                         │  │
│  │  - RecordingVisualization()               │  │
│  │  - AnimatedNeonRings()                    │  │
│  │  - TranscriptionPanel()                   │  │
│  └────────────────────────────────────────────┘  │
└──────────────────┬───────────────────────────────┘
                   │
┌──────────────────▼───────────────────────────────┐
│              ViewModel Layer                      │
│  ┌────────────────────────────────────────────┐  │
│  │  LegacyViewModel.kt                        │  │
│  │  - State management (StateFlow)            │  │
│  │  - Business logic                          │  │
│  │  - Coroutine scopes                        │  │
│  │                                             │  │
│  │  Methods:                                   │  │
│  │  - startRecording()                        │  │
│  │  - stopRecording()                         │  │
│  │  - uploadToServer()                        │  │
│  │  - checkServerStatus()                     │  │
│  └────────────────────────────────────────────┘  │
└──────────────────┬───────────────────────────────┘
                   │
┌──────────────────▼───────────────────────────────┐
│              Domain Layer                         │
│  ┌────────────────────────────────────────────┐  │
│  │  AudioRecorder.kt                          │  │
│  │  - MediaRecorder wrapper                   │  │
│  │  - File management                         │  │
│  │  - Audio format configuration              │  │
│  └────────────────────────────────────────────┘  │
└──────────────────┬───────────────────────────────┘
                   │
┌──────────────────▼───────────────────────────────┐
│               Data Layer                          │
│  ┌────────────────────────────────────────────┐  │
│  │  Network Module                            │  │
│  │  ┌──────────────────────────────────────┐ │  │
│  │  │  NetworkModule.kt                    │ │  │
│  │  │  - Retrofit instance                 │ │  │
│  │  │  - OkHttp client                     │ │  │
│  │  │  - Base URL config                   │ │  │
│  │  └──────────────────────────────────────┘ │  │
│  │  ┌──────────────────────────────────────┐ │  │
│  │  │  LegacyRecordApi.kt                  │ │  │
│  │  │  - API interface                     │ │  │
│  │  │  - Data classes (DTOs)               │ │  │
│  │  └──────────────────────────────────────┘ │  │
│  └────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────┘
```

### Backend Server Layers

```
┌──────────────────────────────────────────────────┐
│              API Layer (FastAPI)                  │
│  ┌────────────────────────────────────────────┐  │
│  │  Endpoints:                                │  │
│  │  GET  /          → Health check           │  │
│  │  POST /upload-memory/ → Upload audio      │  │
│  │  GET  /search-memories/ → Semantic search │  │
│  │  GET  /stats/    → Server statistics      │  │
│  └────────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────────┐  │
│  │  Middleware:                               │  │
│  │  - CORS (allow all origins)                │  │
│  │  - Error handling                          │  │
│  │  - Request logging                         │  │
│  └────────────────────────────────────────────┘  │
└──────────────────┬───────────────────────────────┘
                   │
┌──────────────────▼───────────────────────────────┐
│            Processing Layer                       │
│  ┌────────────────────────────────────────────┐  │
│  │  File Handler                              │  │
│  │  - Validate file type                      │  │
│  │  - Generate timestamp filename             │  │
│  │  - Save to memories/ directory             │  │
│  └────────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────────┐  │
│  │  AI Transcription (faster-whisper)         │  │
│  │  - Load audio file                         │  │
│  │  - GPU inference (CUDA)                    │  │
│  │  - VAD filtering                           │  │
│  │  - Segment combination                     │  │
│  └────────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────────┐  │
│  │  Embedding Generation                      │  │
│  │  - sentence-transformers                   │  │
│  │  - Model: all-MiniLM-L6-v2                │  │
│  │  - Output: 384-dim vector                  │  │
│  └────────────────────────────────────────────┘  │
└──────────────────┬───────────────────────────────┘
                   │
┌──────────────────▼───────────────────────────────┐
│             Storage Layer                         │
│  ┌────────────────────────────────────────────┐  │
│  │  ChromaDB (Vector Database)                │  │
│  │  - Collection: "legacy_logs"               │  │
│  │  - Persistent storage                      │  │
│  │  - Cosine similarity search                │  │
│  │                                             │  │
│  │  Schema:                                    │  │
│  │  - documents: [transcription_text]         │  │
│  │  - embeddings: [[384-dim vector]]          │  │
│  │  - metadatas: [{timestamp, duration, ...}] │  │
│  │  - ids: ["memory_20231201_143022"]        │  │
│  └────────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────────┐  │
│  │  File System                               │  │
│  │  - memories/       → Audio files           │  │
│  │  - chromadb_storage/ → Vector DB          │  │
│  │  - models/         → AI models cache       │  │
│  └────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────┘
```

---

## Technology Stack Details

### Backend Stack

```
Python 3.10+
├── Web Framework
│   ├── FastAPI 0.115+ (async REST API)
│   ├── Uvicorn (ASGI server)
│   └── python-multipart (file uploads)
│
├── AI/ML
│   ├── faster-whisper 1.0.3+ (transcription)
│   │   └── Uses CTranslate2 (optimized inference)
│   ├── torch 2.1.0+ (CUDA 12.1 support)
│   ├── sentence-transformers (embeddings)
│   └── chromadb 0.5+ (vector storage)
│
└── Utilities
    ├── pydantic (data validation)
    ├── numpy (numerical operations)
    └── python-dotenv (environment config)
```

### Android Stack

```
Kotlin + Jetpack
├── UI Framework
│   ├── Jetpack Compose BOM 2024.10.00
│   ├── Material 3 v1.3.0+
│   └── Compose Animation (neon effects)
│
├── Architecture Components
│   ├── ViewModel (state management)
│   ├── LiveData / StateFlow (reactive data)
│   └── Lifecycle-aware components
│
├── Networking
│   ├── Retrofit 2.11.0 (HTTP client)
│   ├── OkHttp 4.12.0 (connection pooling)
│   ├── Gson (JSON serialization)
│   └── Logging Interceptor (debugging)
│
├── Concurrency
│   └── Kotlin Coroutines 1.8.0
│       ├── Dispatchers.IO (network)
│       ├── Dispatchers.Main (UI updates)
│       └── viewModelScope (lifecycle-aware)
│
└── Media
    └── MediaRecorder API
        ├── AudioSource.MIC
        ├── OutputFormat.MPEG_4
        └── AudioEncoder.AAC
```

---

## Performance Characteristics

### Backend Performance (RTX 4050)

| Model | VRAM Usage | Transcription Speed | WER* |
|-------|------------|---------------------|------|
| tiny.en | ~1GB | 20x real-time | ~5-7% |
| base.en | ~1.5GB | 10x real-time | ~3-5% |
| small.en | ~2.5GB | 5x real-time | ~2-4% |
| medium.en | ~5GB | 3x real-time | ~1-3% |

*WER = Word Error Rate (lower is better)

**Recommended:** `base.en` with `int8` quantization

### Android App Performance

| Metric | Value | Notes |
|--------|-------|-------|
| Min SDK | 26 | Android 8.0+ |
| APK Size | ~15MB | With ProGuard enabled |
| Memory Usage | ~80MB | Including Compose runtime |
| Recording Latency | <100ms | MediaRecorder init time |
| UI Frame Rate | 60fps | Compose animations |

---

## Security Considerations

### Network Security
- ✅ Local network only (no internet exposure)
- ✅ Cleartext traffic allowed (HTTP on local IP)
- ⚠️ No HTTPS (not needed for local LAN)
- ⚠️ No authentication (single-user system)

### Data Privacy
- ✅ All data stored locally on PC
- ✅ No cloud uploads
- ✅ Audio files in user-controlled directory
- ✅ Vector database is local (ChromaDB)

### Permissions (Android)
- `RECORD_AUDIO` - Required for microphone access
- `INTERNET` - Required for server communication
- `ACCESS_NETWORK_STATE` - Check connectivity status

---

## Scalability Considerations

### Current Design Limitations
- Single-user system (no multi-tenancy)
- Local network only (PC hotspot required)
- Synchronous processing (one audio at a time)

### Potential Enhancements
- Add WebSocket for real-time transcription streaming
- Implement job queue (Celery) for async processing
- Add user authentication (JWT tokens)
- Deploy to cloud (AWS/GCP) for remote access
- Multi-language support (use multilingual Whisper)

---

## File Format Specifications

### Audio File (.m4a)
```
Container: MPEG-4
Codec: AAC (Advanced Audio Codec)
Sample Rate: 44,100 Hz
Bit Rate: 128 kbps
Channels: Mono (1 channel)
Bit Depth: 16-bit
```

### API Request Format
```
POST /upload-memory/
Content-Type: multipart/form-data

--boundary
Content-Disposition: form-data; name="audio"; filename="recording.m4a"
Content-Type: audio/m4a

[Binary audio data]
--boundary--
```

### API Response Format
```json
{
  "status": "success",
  "transcription": "This is the transcribed text from the audio.",
  "memory_id": "memory_20231201_143022",
  "metadata": {
    "duration": 15.3,
    "language": "en",
    "confidence": 0.98,
    "stored_at": "20231201_143022"
  }
}
```

---

## Development Workflow

```
Developer → Code Changes → Testing → Deployment

┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   Backend   │     │   Android   │     │  Integration│
│ Development │     │ Development │     │   Testing   │
└──────┬──────┘     └──────┬──────┘     └──────┬──────┘
       │                   │                   │
       │ 1. Edit server.py │                   │
       │                   │ 2. Edit Kotlin    │
       │                   │                   │
       │ 3. Test with      │                   │
       │    Swagger UI     │ 4. Test with      │
       │    (/docs)        │    Preview/       │
       │                   │    Emulator       │
       │                   │                   │
       └───────────────────┴───────────────────┘
                           │
                           │ 5. Full E2E Test
                           │    (Real device)
                           ▼
                    ┌──────────────┐
                    │   Production │
                    │     Ready    │
                    └──────────────┘
```

---

**For implementation details, refer to the source code comments.**
