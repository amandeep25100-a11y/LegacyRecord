# Legacy Record - Privacy-First Neural Memory System

A futuristic Client-Server application for capturing and transcribing audio memories using AI, with a cyberpunk-inspired Android interface.

## 🚀 Project Architecture

### Backend ("The Brain")
- **Python Server** running locally on PC via Hotspot
- **FastAPI** for REST API endpoints
- **faster-whisper** for GPU-accelerated transcription (NVIDIA RTX 4050 optimized)
- **ChromaDB** for vector storage of transcriptions
- **sentence-transformers** for semantic embeddings

### Frontend ("The Ear")
- **Android App** (Kotlin + Jetpack Compose)
- **Material 3** with custom cyberpunk/glassmorphism UI
- **MediaRecorder** for audio capture
- **Retrofit2** for server communication

---

## 📋 Prerequisites

### Backend
- **Python 3.10+**
- **NVIDIA GPU** with CUDA 12.1+ support (or CPU fallback)
- **6GB+ RAM** (for AI models)

### Frontend
- **Android Studio Hedgehog (2023.1.1) or newer**
- **Android Device/Emulator** with:
  - Min SDK 26 (Android 8.0)
  - Target SDK 34 (Android 14)
  - Microphone access

---

## 🛠️ Installation & Setup

### 1. Backend Setup

Navigate to the backend directory:
```powershell
cd backend
```

Create a Python virtual environment:
```powershell
python -m venv venv
```

Activate the environment:
```powershell
.\venv\Scripts\Activate.ps1
```

Install dependencies:
```powershell
pip install -r requirements.txt
```

**For CUDA Support (GPU):**
```powershell
pip install torch torchvision torchaudio --index-url https://download.pytorch.org/whl/cu121
```

### 2. Run the Backend Server

```powershell
python server.py
```

The server will:
- Download AI models on first run (~500MB)
- Listen on `http://0.0.0.0:8000`
- Display your local IP address

**Important:** Note your PC's IP address (e.g., `192.168.137.1`) - you'll need this for the Android app.

To find your IP:
```powershell
ipconfig
```
Look for the "Wireless LAN adapter" IPv4 Address.

---

### 3. Android App Setup

#### Update Server IP Address

Open `android/app/src/main/java/com/legacyrecord/app/network/NetworkModule.kt`

Replace the BASE_URL with your PC's IP:
```kotlin
private const val BASE_URL = "http://YOUR_PC_IP:8000/"
// Example: "http://192.168.137.1:8000/"
```

#### Build the App

Open the `android` folder in Android Studio:
```powershell
cd android
```

Sync Gradle files and build the project.

#### Deploy to Device

1. Enable USB Debugging on your Android device
2. Connect via USB or use Wireless Debugging
3. Click "Run" in Android Studio

**OR** connect via Hotspot:
1. Enable Mobile Hotspot on your PC
2. Connect your Android device to the PC's hotspot
3. Deploy the app

---

## 🎨 UI Design Features

### Cyberpunk Aesthetic
- **Dark Background:** `#050505`
- **Neon Accents:**
  - Cyan: `#00F0FF`
  - Magenta: `#FF0055`
- **Glassmorphism:** Semi-transparent panels with blur
- **Monospace Typography:** Terminal-style text (Roboto Mono)

### Animated Components
- **Pulsing Neon Rings:** Orbital animations around record button
- **Particle Effects:** Rotating dots when recording
- **Glowing Record Button:** HAL 9000/Cortana-inspired eye
- **Live Transcription Panel:** Real-time text display

---

## 📡 API Endpoints

### `GET /`
Health check and status

**Response:**
```json
{
  "status": "online",
  "service": "Legacy Record API",
  "version": "1.0.0",
  "memories_stored": 42
}
```

### `POST /upload-memory/`
Upload audio for transcription

**Request:** Multipart form-data with `audio` file (.m4a, .wav, .mp3)

**Response:**
```json
{
  "status": "success",
  "transcription": "Your transcribed text here...",
  "memory_id": "memory_20231201_143022",
  "metadata": {
    "duration": 15.3,
    "language": "en",
    "confidence": 0.98,
    "stored_at": "20231201_143022"
  }
}
```

### `GET /search-memories/?query=<text>&limit=5`
Semantic search through stored memories

### `GET /stats/`
Server statistics and model info

---

## 🔧 Configuration

### Backend Configuration

Edit `server.py` to adjust:
- **Whisper Model Size:** `base.en`, `small.en`, `medium.en`
- **Compute Type:** `int8` (memory-efficient), `float16` (faster)
- **Language:** `"en"` or `None` for auto-detect

Example:
```python
whisper_model = WhisperModel(
    "small.en",  # Change model size
    device="cuda",
    compute_type="int8"
)
```

### Android Configuration

**Network Timeout:**
Edit `NetworkModule.kt`:
```kotlin
.connectTimeout(30, TimeUnit.SECONDS)
.readTimeout(60, TimeUnit.SECONDS)
```

**Audio Quality:**
Edit `AudioRecorder.kt`:
```kotlin
private const val BIT_RATE = 128000  // 128 kbps
private const val SAMPLE_RATE = 44100  // 44.1 kHz
```

---

## 🐛 Troubleshooting

### "Connection refused" error
- Verify server is running: `http://YOUR_PC_IP:8000/` in browser
- Check firewall settings (allow port 8000)
- Ensure phone is on same network/hotspot

### "Import errors" in Python
- Activate virtual environment
- Reinstall dependencies: `pip install -r requirements.txt --force-reinstall`

### CUDA out of memory
- Reduce model size: use `tiny.en` or `base.en`
- Increase quantization: use `int8_float16`

### No audio recorded
- Grant microphone permission in Android settings
- Check if another app is using the microphone

### Gradle sync issues
- Use Java 17: File → Project Structure → SDK Location
- Invalidate caches: File → Invalidate Caches / Restart

---

## 📂 Project Structure

```
IT_APP_DEV/
├── backend/
│   ├── server.py              # FastAPI server
│   ├── requirements.txt       # Python dependencies
│   ├── memories/              # Audio file storage (auto-created)
│   ├── chromadb_storage/      # Vector database (auto-created)
│   └── models/                # Whisper models (auto-downloaded)
│
└── android/
    ├── app/
    │   ├── src/main/
    │   │   ├── AndroidManifest.xml
    │   │   ├── java/com/legacyrecord/app/
    │   │   │   ├── MainActivity.kt
    │   │   │   ├── network/
    │   │   │   │   ├── NetworkModule.kt
    │   │   │   │   └── LegacyRecordApi.kt
    │   │   │   ├── audio/
    │   │   │   │   └── AudioRecorder.kt
    │   │   │   ├── ui/
    │   │   │   │   └── FuturisticUI.kt
    │   │   │   └── viewmodel/
    │   │   │       └── LegacyViewModel.kt
    │   │   └── res/
    │   │       ├── values/
    │   │       └── xml/
    │   └── build.gradle.kts
    ├── build.gradle.kts
    └── settings.gradle.kts
```

---

## 🚀 Quick Start Guide

### Windows PowerShell Commands

**Start Backend:**
```powershell
cd backend
.\venv\Scripts\Activate.ps1
python server.py
```

**Find Your IP:**
```powershell
ipconfig | Select-String "IPv4"
```

**Open Android Studio:**
```powershell
cd android
# Open in Android Studio and update NetworkModule.kt with your IP
```

---

## 🎯 Features Checklist

- ✅ Audio recording with MediaRecorder
- ✅ Real-time UI with Jetpack Compose
- ✅ Cyberpunk/Glassmorphism design
- ✅ GPU-accelerated transcription
- ✅ Vector database storage
- ✅ Semantic search capability
- ✅ Local network communication
- ✅ Privacy-first (no cloud dependency)

---

## 📝 License

This project is for educational purposes. Ensure compliance with:
- OpenAI's Whisper model license (MIT)
- ChromaDB license (Apache 2.0)
- Android/Jetpack Compose licenses

---

## 🤝 Contributing

This is a learning project. Feel free to fork and experiment!

---

## 🔮 Future Enhancements

- [ ] Real-time transcription streaming
- [ ] Multi-language support
- [ ] Voice activity detection improvements
- [ ] Export transcriptions to text files
- [ ] Dark/Light theme toggle
- [ ] Audio waveform visualization
- [ ] Speaker diarization

---

**Built with ❤️ using Python, Kotlin, and AI**
