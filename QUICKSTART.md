# Legacy Record - Quick Start Guide

## 🚀 5-Minute Setup

Follow these steps to get your futuristic memory capture system running.

---

## Step 1: Backend Setup (2 minutes)

### Windows PowerShell:

```powershell
# Navigate to backend
cd backend

# Create virtual environment
python -m venv venv

# Activate it
.\venv\Scripts\Activate.ps1

# Install dependencies (includes faster-whisper, FastAPI, ChromaDB)
pip install -r requirements.txt

# Install PyTorch with CUDA support (for GPU acceleration)
pip install torch torchvision torchaudio --index-url https://download.pytorch.org/whl/cu121

# Start the server
python server.py
```

**Important:** The first run will download AI models (~500MB). Wait for "Backend ready!" message.

### Find Your IP Address:

```powershell
ipconfig
```

Look for **"IPv4 Address"** under your active network adapter.

Example: `192.168.137.1` (if using Hotspot) or `192.168.1.100` (Wi-Fi)

**Keep this terminal open!** The server must stay running.

---

## Step 2: Android App Setup (3 minutes)

### Update Server IP:

Open: `android/app/src/main/java/com/legacyrecord/app/network/NetworkModule.kt`

Line 16 - Replace with YOUR PC's IP:
```kotlin
private const val BASE_URL = "http://192.168.137.1:8000/"  // ← Change this!
```

### Build & Run:

1. Open `android` folder in Android Studio
2. Wait for Gradle sync (2-3 minutes)
3. Connect Android device via USB (or start emulator)
4. Click ▶️ **Run**

---

## Step 3: Test It! (30 seconds)

### On Android App:

1. Grant microphone permission when prompted
2. Check top-right corner shows **"ONLINE"** (cyan dot)
3. Tap the glowing central button
4. Speak something (e.g., "Testing Legacy Record system")
5. Tap again to stop
6. Watch transcription appear in bottom panel! 🎉

---

## Common Issues (and Quick Fixes)

### ❌ Server shows "OFFLINE" on app

**Fix:**
- Ensure backend is running (`python server.py`)
- Phone and PC on same network
- Firewall allows port 8000:
  ```powershell
  New-NetFirewallRule -DisplayName "Legacy Record" -Direction Inbound -LocalPort 8000 -Protocol TCP -Action Allow
  ```

### ❌ "CUDA out of memory" error

**Fix:** Use smaller model in `server.py`:
```python
whisper_model = WhisperModel("tiny.en", device="cuda", compute_type="int8")
```

### ❌ Gradle sync failed

**Fix:**
- File → Invalidate Caches / Restart in Android Studio

### ❌ No transcription appears

**Fix:**
- Check Logcat for errors (View → Tool Windows → Logcat)
- Ensure you spoke clearly during recording
- Verify server received upload (check server terminal logs)

---

## Network Setup Options

### Option A: PC Hotspot (Easiest)

1. **PC:** Settings → Mobile Hotspot → ON
2. **Android:** Connect to PC's hotspot
3. **IP:** Usually `192.168.137.1`

### Option B: Same Wi-Fi Network

1. **Both devices:** Connect to same Wi-Fi
2. **PC:** Run `ipconfig` to get IP
3. **Android:** Update `NetworkModule.kt` with PC's IP

---

## Project Structure Overview

```
IT_APP_DEV/
├── backend/
│   ├── server.py              ← FastAPI server (Python)
│   ├── requirements.txt       ← Dependencies
│   └── SETUP.md              ← Detailed backend guide
│
├── android/
│   ├── app/
│   │   ├── src/main/
│   │   │   ├── AndroidManifest.xml
│   │   │   └── java/com/legacyrecord/app/
│   │   │       ├── MainActivity.kt
│   │   │       ├── network/NetworkModule.kt  ← UPDATE IP HERE!
│   │   │       ├── audio/AudioRecorder.kt
│   │   │       ├── ui/FuturisticUI.kt
│   │   │       └── viewmodel/LegacyViewModel.kt
│   │   └── build.gradle.kts
│   └── SETUP.md              ← Detailed Android guide
│
└── README.md                 ← Full documentation
```

---

## What Each Component Does

### Backend (Python):
- **FastAPI** → REST API server
- **faster-whisper** → AI transcription (uses your RTX 4050 GPU!)
- **ChromaDB** → Vector database for storing transcriptions
- **sentence-transformers** → Text embeddings for search

### Frontend (Android):
- **Jetpack Compose** → Modern UI toolkit
- **Material 3** → Design system (with cyberpunk customization!)
- **Retrofit** → HTTP client for server communication
- **MediaRecorder** → Audio recording

---

## Verification Checklist

Before using, verify:

- ✅ Backend server shows: `✅ Memory stored successfully`
- ✅ Android app shows: `🟢 ONLINE` (top-right)
- ✅ Recording button pulses when tapped
- ✅ Transcription appears in bottom panel after upload

---

## API Testing (Optional)

Test backend without app using browser:

```
http://YOUR_PC_IP:8000/          ← Health check
http://YOUR_PC_IP:8000/docs      ← Interactive API docs
http://YOUR_PC_IP:8000/stats/    ← Server statistics
```

---

## Performance Notes

### For NVIDIA RTX 4050 (6GB VRAM):
- **Best model:** `base.en` with `int8` quantization
- **Transcription speed:** ~5-10x real-time
- **Example:** 10-second audio transcribes in ~1-2 seconds

### Model Accuracy Comparison:
- `tiny.en` → Fast, decent for short clips
- `base.en` → **Recommended** - balanced speed/accuracy
- `small.en` → Slower, better accuracy
- `medium.en` → Requires 8GB+ VRAM

---

## Next Steps

Once working:

1. 📚 Read `README.md` for full features
2. 🎨 Customize UI colors in `FuturisticUI.kt`
3. 🔍 Try semantic search: `GET /search-memories/?query=<text>`
4. 📊 View stats: `GET /stats/`

---

## Help & Resources

- **Backend issues:** See `backend/SETUP.md`
- **Android issues:** See `android/SETUP.md`
- **Full documentation:** See `README.md`

---

## Tech Stack Reference

| Component | Technology | Version |
|-----------|-----------|---------|
| Backend Framework | FastAPI | 0.115+ |
| AI Transcription | faster-whisper | 1.0.3+ |
| Vector Database | ChromaDB | 0.5+ |
| Android UI | Jetpack Compose | BOM 2024.10.00 |
| Networking | Retrofit 2 | 2.11.0 |
| Design | Material 3 | 1.3.0+ |

---

**🎉 You're all set! Start capturing memories with futuristic style! 🎉**

---

## Troubleshooting Flowchart

```
App shows OFFLINE?
├─ Yes → Is server running? → No → Start server
│         └─ Yes → Same network? → No → Connect to same Wi-Fi/Hotspot
│                  └─ Yes → Correct IP in NetworkModule.kt? → Update IP
└─ No → Can you record? → No → Grant microphone permission
         └─ Yes → Transcription appears? → No → Check server logs
                  └─ Yes → ✅ Everything working!
```

---

For detailed troubleshooting, see the respective SETUP.md files.
