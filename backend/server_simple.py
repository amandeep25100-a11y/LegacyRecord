"""
Legacy Record - Simple Backend Server
Saves images/videos AS IS, transcribes audio with Whisper
"""

import os
import logging
import sys
from datetime import datetime
from pathlib import Path
from typing import Optional
import json
import whisper

from fastapi import FastAPI, File, UploadFile, HTTPException, Form
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse, JSONResponse
import uvicorn

# Configure logging
LOGS_DIR = Path("logs")
LOGS_DIR.mkdir(exist_ok=True)

logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
    handlers=[
        logging.FileHandler(LOGS_DIR / 'server.log'),
        logging.StreamHandler(sys.stdout)
    ]
)
logger = logging.getLogger(__name__)

# Initialize FastAPI
app = FastAPI(
    title="Legacy Record",
    description="Audio transcription with Whisper, images/videos saved as is",
    version="1.0.0"
)

# CORS for Android app
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Load Whisper model
whisper_model = None

# Storage paths
MEMORIES_DIR = Path("memories")
AUDIO_DIR = MEMORIES_DIR / "audio"
IMAGE_DIR = MEMORIES_DIR / "images"
VIDEO_DIR = MEMORIES_DIR / "videos"
METADATA_FILE = MEMORIES_DIR / "metadata.json"

for dir_path in [AUDIO_DIR, IMAGE_DIR, VIDEO_DIR]:
    dir_path.mkdir(parents=True, exist_ok=True)

# Metadata storage
metadata_db = []

def load_metadata():
    """Load metadata from file"""
    global metadata_db
    if METADATA_FILE.exists():
        with open(METADATA_FILE, 'r') as f:
            metadata_db = json.load(f)
    else:
        metadata_db = []

def save_metadata():
    """Save metadata to file"""
    with open(METADATA_FILE, 'w') as f:
        json.dump(metadata_db, f, indent=2)

@app.on_event("startup")
async def startup_event():
    global whisper_model
    logger.info("="*80)
    logger.info("LEGACY RECORD - Starting Up")
    logger.info("Audio: Whisper transcription enabled")
    logger.info("Images/Videos: Saved AS IS (no processing)")
    logger.info("="*80)
    
    # Load Whisper model
    logger.info("Loading Whisper model (base)...")
    whisper_model = whisper.load_model("base")
    logger.info("Whisper model loaded successfully")
    
    load_metadata()
    logger.info(f"Loaded {len(metadata_db)} memories from storage")

@app.get("/")
async def root():
    return {
        "service": "Legacy Record",
        "version": "1.0.0",
        "status": "running",
        "mode": "audio transcription enabled, images/videos saved as is"
    }

@app.post("/upload_audio")
async def upload_audio(
    file: UploadFile = File(...),
    latitude: Optional[float] = Form(None),
    longitude: Optional[float] = Form(None),
    ar_data: Optional[str] = Form(None),
    description: Optional[str] = Form(None)
):
    """Upload audio file and transcribe with Whisper"""
    request_id = datetime.now().strftime("%Y%m%d_%H%M%S_%f")
    logger.info(f"[{request_id}] Audio upload request")
    
    try:
        # Save audio file
        timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
        ext = Path(file.filename).suffix or ".m4a"
        filename = f"audio_{timestamp}{ext}"
        filepath = AUDIO_DIR / filename
        
        content = await file.read()
        with open(filepath, "wb") as f:
            f.write(content)
        logger.info(f"[{request_id}] Audio saved: {filepath} ({len(content)} bytes)")
        
        # Transcribe audio with Whisper
        logger.info(f"[{request_id}] Transcribing audio...")
        result = whisper_model.transcribe(str(filepath))
        transcription = result["text"].strip()
        logger.info(f"[{request_id}] Transcription: {transcription[:100]}...")
        
        # Store metadata
        metadata = {
            "id": request_id,
            "type": "audio",
            "filename": filename,
            "filepath": str(filepath),
            "timestamp": datetime.now().isoformat(),
            "size": len(content),
            "transcription": transcription,
            "description": description or transcription
        }
        
        if latitude and longitude:
            metadata["latitude"] = latitude
            metadata["longitude"] = longitude
        
        if ar_data:
            metadata["ar_data"] = ar_data
        
        metadata_db.append(metadata)
        save_metadata()
        
        logger.info(f"[{request_id}] Audio transcribed and saved successfully")
        
        return {
            "status": "success",
            "transcription": transcription,
            "memory_id": request_id,
            "file_saved": filename
        }
        
    except Exception as e:
        logger.error(f"[{request_id}] Error: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))

@app.post("/upload_image")
async def upload_image(
    file: UploadFile = File(...),
    latitude: Optional[float] = Form(None),
    longitude: Optional[float] = Form(None),
    ar_data: Optional[str] = Form(None),
    description: Optional[str] = Form(None)
):
    """Upload image file - saved as is (no OCR)"""
    request_id = datetime.now().strftime("%Y%m%d_%H%M%S_%f")
    logger.info(f"[{request_id}] Image upload request")
    
    try:
        # Save image file AS IS
        timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
        ext = Path(file.filename).suffix or ".jpg"
        filename = f"image_{timestamp}{ext}"
        filepath = IMAGE_DIR / filename
        
        content = await file.read()
        with open(filepath, "wb") as f:
            f.write(content)
        logger.info(f"[{request_id}] Image saved: {filepath} ({len(content)} bytes)")
        
        # Store metadata
        metadata = {
            "id": request_id,
            "type": "image",
            "filename": filename,
            "filepath": str(filepath),
            "timestamp": datetime.now().isoformat(),
            "size": len(content),
            "description": description or f"Image captured at {timestamp}"
        }
        
        if latitude and longitude:
            metadata["latitude"] = latitude
            metadata["longitude"] = longitude
        
        if ar_data:
            metadata["ar_data"] = ar_data
        
        metadata_db.append(metadata)
        save_metadata()
        
        logger.info(f"[{request_id}] ✓ Image saved successfully")
        
        return {
            "status": "success",
            "transcription": metadata["description"],
            "memory_id": request_id,
            "file_saved": filename
        }
        
    except Exception as e:
        logger.error(f"[{request_id}] ❌ Error: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))

@app.post("/upload_video")
async def upload_video(
    file: UploadFile = File(...),
    latitude: Optional[float] = Form(None),
    longitude: Optional[float] = Form(None),
    ar_data: Optional[str] = Form(None),
    description: Optional[str] = Form(None)
):
    """Upload video file - saved as is (no transcription)"""
    request_id = datetime.now().strftime("%Y%m%d_%H%M%S_%f")
    logger.info(f"[{request_id}] Video upload request")
    
    try:
        # Save video file AS IS
        timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
        ext = Path(file.filename).suffix or ".mp4"
        filename = f"video_{timestamp}{ext}"
        filepath = VIDEO_DIR / filename
        
        content = await file.read()
        with open(filepath, "wb") as f:
            f.write(content)
        logger.info(f"[{request_id}] Video saved: {filepath} ({len(content)} bytes)")
        
        # Store metadata
        metadata = {
            "id": request_id,
            "type": "video",
            "filename": filename,
            "filepath": str(filepath),
            "timestamp": datetime.now().isoformat(),
            "size": len(content),
            "description": description or f"Video recorded at {timestamp}"
        }
        
        if latitude and longitude:
            metadata["latitude"] = latitude
            metadata["longitude"] = longitude
        
        if ar_data:
            metadata["ar_data"] = ar_data
        
        metadata_db.append(metadata)
        save_metadata()
        
        logger.info(f"[{request_id}] ✓ Video saved successfully")
        
        return {
            "status": "success",
            "transcription": metadata["description"],
            "memory_id": request_id,
            "file_saved": filename
        }
        
    except Exception as e:
        logger.error(f"[{request_id}] ❌ Error: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))

@app.get("/memories/timeline")
async def get_timeline():
    """Get all memories sorted by timestamp"""
    try:
        sorted_memories = sorted(metadata_db, key=lambda x: x['timestamp'], reverse=True)
        
        # Format for Android app compatibility
        timeline = []
        for memory in sorted_memories:
            timeline.append({
                "id": memory["id"],
                "metadata": {
                    "type": memory["type"],
                    "filename": memory["filename"],
                    "timestamp": memory["timestamp"],
                    "size": memory.get("size", 0),
                    "latitude": memory.get("latitude"),
                    "longitude": memory.get("longitude"),
                    "ar_data": memory.get("ar_data")
                },
                "content": memory.get("description", "")
            })
        
        return {
            "success": True,
            "total": len(timeline),
            "timeline": timeline
        }
    except Exception as e:
        logger.error(f"Error fetching timeline: {e}")
        raise HTTPException(status_code=500, detail=str(e))

@app.get("/memories/{memory_id}")
async def get_memory(memory_id: str):
    """Get specific memory metadata"""
    try:
        memory = next((m for m in metadata_db if m['id'] == memory_id), None)
        if not memory:
            raise HTTPException(status_code=404, detail="Memory not found")
        return memory
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"Error fetching memory: {e}")
        raise HTTPException(status_code=500, detail=str(e))

@app.get("/media/images/{filename}")
async def get_image(filename: str):
    """Serve image file"""
    filepath = IMAGE_DIR / filename
    if not filepath.exists():
        raise HTTPException(status_code=404, detail="Image not found")
    return FileResponse(filepath)

@app.get("/media/audio/{filename}")
async def get_audio(filename: str):
    """Serve audio file"""
    filepath = AUDIO_DIR / filename
    if not filepath.exists():
        raise HTTPException(status_code=404, detail="Audio not found")
    return FileResponse(filepath)

@app.get("/media/videos/{filename}")
async def get_video(filename: str):
    """Serve video file"""
    filepath = VIDEO_DIR / filename
    if not filepath.exists():
        raise HTTPException(status_code=404, detail="Video not found")
    return FileResponse(filepath)

if __name__ == "__main__":
    import sys
    port = 8000
    if len(sys.argv) > 1:
        port = int(sys.argv[1])
    
    logger.info(f"Starting server on http://0.0.0.0:{port}")
    logger.info("Android app should connect to: http://<your-pc-ip>:8000")
    logger.info("Files saved AS IS - no OCR, no transcription")
    
    uvicorn.run(app, host="0.0.0.0", port=port, log_level="info")
