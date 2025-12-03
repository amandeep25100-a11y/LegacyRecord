# Backend Setup Instructions

## System Requirements

- **Python:** 3.10 or newer
- **GPU:** NVIDIA RTX 4050 (6GB VRAM) or compatible CUDA GPU
- **CUDA:** Version 12.1 or newer
- **RAM:** Minimum 8GB (16GB recommended)
- **Storage:** ~2GB for models and dependencies

---

## Installation Steps

### 1. Install Python Dependencies

```powershell
cd backend
python -m venv venv
.\venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

### 2. Install CUDA-Enabled PyTorch

For NVIDIA GPU acceleration:

```powershell
pip install torch torchvision torchaudio --index-url https://download.pytorch.org/whl/cu121
```

Verify installation:
```powershell
python -c "import torch; print(f'CUDA Available: {torch.cuda.is_available()}'); print(f'CUDA Version: {torch.version.cuda}')"
```

Expected output:
```
CUDA Available: True
CUDA Version: 12.1
```

### 3. Test Model Loading

```powershell
python -c "from faster_whisper import WhisperModel; model = WhisperModel('base.en', device='cuda', compute_type='int8'); print('Model loaded successfully!')"
```

This will download the model (~150MB) on first run.

---

## Running the Server

### Basic Start

```powershell
python server.py
```

The server will:
1. Load Whisper model (~30 seconds on first run)
2. Load embedding model (~10 seconds)
3. Initialize ChromaDB
4. Start listening on `http://0.0.0.0:8000`

### Check Server Status

Open browser: `http://localhost:8000/`

Expected response:
```json
{
  "status": "online",
  "service": "Legacy Record API",
  "version": "1.0.0",
  "memories_stored": 0
}
```

### Find Your Local IP

For Android app connection:

```powershell
ipconfig
```

Look for **"Wireless LAN adapter Wi-Fi"** → **"IPv4 Address"**

Example: `192.168.1.100` or `192.168.137.1` (if using Mobile Hotspot)

---

## Configuration Options

### Change Whisper Model

Edit `server.py` (line ~59):

```python
whisper_model = WhisperModel(
    "base.en",  # Options: tiny.en, base.en, small.en, medium.en, large-v2
    device="cuda",  # "cuda" for GPU, "cpu" for CPU
    compute_type="int8"  # Options: int8, int8_float16, float16
)
```

**Model Comparison:**

| Model | Size | VRAM | Speed | Accuracy |
|-------|------|------|-------|----------|
| tiny.en | 39MB | 1GB | Fastest | Good |
| base.en | 74MB | 1.5GB | Fast | Better |
| small.en | 244MB | 2.5GB | Medium | Great |
| medium.en | 769MB | 5GB | Slow | Excellent |

**Recommended for RTX 4050:** `base.en` or `small.en` with `int8`

### Enable CPU Fallback

If GPU not available, the server automatically falls back to CPU. You can force CPU:

```python
whisper_model = WhisperModel(
    "base.en",
    device="cpu",
    compute_type="int8"
)
```

### Change Server Port

Edit `server.py` (last line):

```python
uvicorn.run(app, host="0.0.0.0", port=8000)  # Change 8000 to desired port
```

---

## Firewall Configuration

Allow incoming connections on port 8000:

```powershell
# Run PowerShell as Administrator
New-NetFirewallRule -DisplayName "Legacy Record Server" -Direction Inbound -LocalPort 8000 -Protocol TCP -Action Allow
```

---

## Testing the API

### Using Browser

Navigate to: `http://localhost:8000/docs`

This opens FastAPI's interactive API documentation (Swagger UI).

### Using PowerShell (Test Upload)

```powershell
# Test with a sample audio file
$filePath = "C:\path\to\audio.m4a"
$uri = "http://localhost:8000/upload-memory/"

$body = @{
    audio = Get-Item -Path $filePath
}

Invoke-RestMethod -Uri $uri -Method Post -Form $body
```

---

## Troubleshooting

### Issue: "CUDA out of memory"

**Solution 1:** Use smaller model
```python
whisper_model = WhisperModel("tiny.en", device="cuda", compute_type="int8")
```

**Solution 2:** Close other GPU applications (Chrome with hardware acceleration, games, etc.)

### Issue: "Import faster_whisper failed"

**Solution:**
```powershell
pip uninstall faster-whisper
pip install faster-whisper==1.0.3
```

### Issue: "ChromaDB initialization failed"

**Solution:** Delete and recreate database
```powershell
Remove-Item -Recurse -Force chromadb_storage
python server.py
```

### Issue: "Server not accessible from Android"

**Checklist:**
1. ✅ Firewall allows port 8000
2. ✅ PC and phone on same network
3. ✅ Using correct IP address (not `localhost` or `127.0.0.1`)
4. ✅ Server running with `0.0.0.0` (not `localhost`)

Test connectivity:
```powershell
# On PC
python -m http.server 8000

# On Android browser
# Navigate to http://YOUR_PC_IP:8000
```

### Issue: "Model download is slow"

Models are downloaded from Hugging Face. Use a download manager:

```powershell
# Pre-download model
python -c "from faster_whisper import WhisperModel; WhisperModel('base.en', download_root='./models')"
```

---

## Performance Optimization

### For RTX 4050 (6GB VRAM)

Best configuration:
```python
whisper_model = WhisperModel(
    "base.en",  # Sweet spot for 6GB VRAM
    device="cuda",
    compute_type="int8",  # Memory efficient
    download_root="./models",
    num_workers=2  # Parallel processing
)
```

### For 8GB+ VRAM

```python
whisper_model = WhisperModel(
    "small.en",  # Better accuracy
    device="cuda",
    compute_type="int8_float16",  # Faster inference
    num_workers=4
)
```

---

## Logs and Debugging

Enable detailed logging:

Edit `server.py`:
```python
logging.basicConfig(
    level=logging.DEBUG,  # Change from INFO to DEBUG
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s'
)
```

View logs in console for detailed transcription info.

---

## Database Management

### View Stored Memories

```python
# In Python console
import chromadb
from chromadb.config import Settings

client = chromadb.Client(Settings(persist_directory="chromadb_storage"))
collection = client.get_collection("legacy_logs")

print(f"Total memories: {collection.count()}")
print(collection.peek())  # View first few entries
```

### Backup Database

```powershell
# Backup ChromaDB
Copy-Item -Recurse chromadb_storage chromadb_backup_$(Get-Date -Format 'yyyyMMdd')

# Backup audio files
Copy-Item -Recurse memories memories_backup_$(Get-Date -Format 'yyyyMMdd')
```

---

## Production Deployment (Optional)

For persistent server:

```powershell
# Install additional dependencies
pip install python-dotenv

# Create .env file
@"
SERVER_HOST=0.0.0.0
SERVER_PORT=8000
WHISPER_MODEL=base.en
COMPUTE_TYPE=int8
"@ | Out-File -FilePath .env

# Run with Uvicorn workers
uvicorn server:app --host 0.0.0.0 --port 8000 --workers 1 --log-level info
```

---

## Useful Commands Reference

```powershell
# Activate environment
.\venv\Scripts\Activate.ps1

# Deactivate environment
deactivate

# Update dependencies
pip install -r requirements.txt --upgrade

# Check GPU status
nvidia-smi

# View server logs
python server.py 2>&1 | Tee-Object -FilePath "server.log"

# Stop server
Ctrl+C
```

---

**Server is now ready! Proceed to Android app setup.**
