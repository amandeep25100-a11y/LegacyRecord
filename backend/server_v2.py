"""
Legacy Record V2 - Enhanced Backend Server
Privacy-first local server with:
- Audio transcription (Whisper AI)
- Image OCR (EasyOCR)
- Video transcription (extract audio + Whisper)
- Vector storage for semantic search
- AR/VR metadata support

Hardware: NVIDIA RTX 4050 6GB VRAM
"""

import os
import sys
import logging
import tempfile
from datetime import datetime
from pathlib import Path
from typing import Optional, List
import json
import base64

from fastapi import FastAPI, File, UploadFile, HTTPException, Form
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse
from fastapi.responses import JSONResponse
import uvicorn

from faster_whisper import WhisperModel
import chromadb
from chromadb.config import Settings
from sentence_transformers import SentenceTransformer
import easyocr
from PIL import Image
import cv2
import numpy as np
try:
    from moviepy import VideoFileClip
    VIDEO_SUPPORT = True
except ImportError:
    try:
        from moviepy.editor import VideoFileClip
        VIDEO_SUPPORT = True
    except ImportError:
        VIDEO_SUPPORT = False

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
    title="Legacy Record V2",
    description="AI-powered memory storage with AR/VR support",
    version="2.0.0"
)

# CORS for Android app
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Storage paths
MEMORIES_DIR = Path("memories")
AUDIO_DIR = MEMORIES_DIR / "audio"
IMAGE_DIR = MEMORIES_DIR / "images"
VIDEO_DIR = MEMORIES_DIR / "videos"
DB_DIR = Path("chromadb_storage")

for dir_path in [AUDIO_DIR, IMAGE_DIR, VIDEO_DIR, DB_DIR]:
    dir_path.mkdir(parents=True, exist_ok=True)

# Global AI models (loaded on startup)
whisper_model = None
ocr_reader = None
embedding_model = None
chroma_client = None
collection = None

@app.on_event("startup")
async def startup_event():
    """Initialize AI models on startup"""
    global whisper_model, ocr_reader, embedding_model, chroma_client, collection
    
    logger.info("="*80)
    logger.info("🚀 LEGACY RECORD V2 - Starting Up")
    logger.info("="*80)
    
    try:
        # Check CUDA availability
        import torch
        if torch.cuda.is_available():
            device_name = torch.cuda.get_device_name(0)
            logger.info(f"✓ GPU: {device_name}")
            logger.info(f"✓ CUDA Version: {torch.version.cuda}")
            logger.info(f"✓ VRAM: {torch.cuda.get_device_properties(0).total_memory / 1024**3:.2f} GB")
            device = "cuda"
        else:
            logger.warning("⚠ CUDA not available, using CPU (slower)")
            device = "cpu"
        
        # Load Whisper model for audio/video transcription
        logger.info("Loading Whisper model (base.en, int8)...")
        whisper_model = WhisperModel(
            "base.en",
            device=device,
            compute_type="int8" if device == "cuda" else "int8",
            download_root="models"
        )
        logger.info("✓ Whisper model loaded")
        
        # Load OCR model for image text extraction
        logger.info("Loading EasyOCR model...")
        ocr_reader = easyocr.Reader(['en'], gpu=(device == "cuda"))
        logger.info("✓ OCR model loaded")
        
        # Load embedding model for vector search
        logger.info("Loading sentence transformer...")
        embedding_model = SentenceTransformer('all-MiniLM-L6-v2')
        if device == "cuda":
            embedding_model = embedding_model.to('cuda')
        logger.info("✓ Embedding model loaded")
        
        # Initialize ChromaDB
        logger.info("Initializing ChromaDB...")
        chroma_client = chromadb.PersistentClient(path=str(DB_DIR))
        collection = chroma_client.get_or_create_collection(
            name="legacy_memories",
            metadata={"description": "All memories (audio, images, videos)"}
        )
        logger.info(f"✓ ChromaDB initialized ({collection.count()} memories)")
        
        logger.info("="*80)
        logger.info("🎉 Server ready! All AI models loaded successfully")
        logger.info(f"API Docs: http://0.0.0.0:8000/docs")
        logger.info("="*80)
        
    except Exception as e:
        logger.error(f"❌ Startup failed: {e}", exc_info=True)
        raise


@app.get("/")
async def root():
    """Health check endpoint"""
    return {
        "app": "Legacy Record V2",
        "status": "online",
        "features": ["audio", "images", "videos", "ar_vr_ready"],
        "memories": collection.count() if collection else 0
    }


@app.post("/upload_audio")
async def upload_audio(
    file: UploadFile = File(...),
    latitude: Optional[float] = Form(None),
    longitude: Optional[float] = Form(None),
    ar_data: Optional[str] = Form(None)
):
    """Upload and transcribe audio with optional AR/VR metadata"""
    request_id = datetime.now().strftime("%Y%m%d_%H%M%S_%f")
    logger.info(f"[{request_id}] 🎤 Audio upload request")
    
    try:
        # Save audio file
        timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
        filename = f"audio_{timestamp}.m4a"
        filepath = AUDIO_DIR / filename
        
        content = await file.read()
        with open(filepath, "wb") as f:
            f.write(content)
        logger.info(f"[{request_id}] Audio saved: {filepath}")
        
        # Transcribe audio
        logger.info(f"[{request_id}] Transcribing audio...")
        segments, info = whisper_model.transcribe(str(filepath), language="en")
        transcription = " ".join([segment.text for segment in segments])
        logger.info(f"[{request_id}] Transcription: {transcription[:100]}...")
        
        # Generate embedding
        embedding = embedding_model.encode(transcription).tolist()
        
        # Store in ChromaDB with metadata
        metadata = {
            "type": "audio",
            "filename": filename,
            "timestamp": datetime.now().isoformat(),
            "transcription": transcription,
            "duration": info.duration if hasattr(info, 'duration') else None
        }
        
        if latitude and longitude:
            metadata["latitude"] = latitude
            metadata["longitude"] = longitude
        
        if ar_data:
            metadata["ar_data"] = ar_data
        
        collection.add(
            ids=[request_id],
            embeddings=[embedding],
            documents=[transcription],
            metadatas=[metadata]
        )
        
        logger.info(f"[{request_id}] ✓ Audio processing complete")
        
        return {
            "status": "success",
            "transcription": transcription,
            "memory_id": request_id,
            "file_saved": filename
        }
        
    except Exception as e:
        logger.error(f"[{request_id}] ❌ Error: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))


@app.post("/upload_image")
async def upload_image(
    file: UploadFile = File(...),
    latitude: Optional[float] = Form(None),
    longitude: Optional[float] = Form(None),
    ar_data: Optional[str] = Form(None)
):
    """Upload and extract text from image with OCR"""
    request_id = datetime.now().strftime("%Y%m%d_%H%M%S_%f")
    logger.info(f"[{request_id}] 📸 Image upload request")
    
    try:
        # Save image file
        timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
        ext = Path(file.filename).suffix or ".jpg"
        filename = f"image_{timestamp}{ext}"
        filepath = IMAGE_DIR / filename
        
        content = await file.read()
        with open(filepath, "wb") as f:
            f.write(content)
        logger.info(f"[{request_id}] Image saved: {filepath}")
        
        # Perform OCR
        logger.info(f"[{request_id}] Performing OCR...")
        img = Image.open(filepath)
        img_array = np.array(img)
        results = ocr_reader.readtext(img_array)
        
        # Extract text
        extracted_text = " ".join([text for (_, text, _) in results])
        if not extracted_text:
            extracted_text = f"Image captured at {timestamp} (no text detected)"
        
        logger.info(f"[{request_id}] Extracted: {extracted_text[:100]}...")
        
        # Generate embedding
        embedding = embedding_model.encode(extracted_text).tolist()
        
        # Get image dimensions for AR/VR
        width, height = img.size
        
        # Store in ChromaDB
        metadata = {
            "type": "image",
            "filename": filename,
            "timestamp": datetime.now().isoformat(),
            "extracted_text": extracted_text,
            "width": width,
            "height": height
        }
        
        if latitude and longitude:
            metadata["latitude"] = latitude
            metadata["longitude"] = longitude
        
        if ar_data:
            metadata["ar_data"] = ar_data
        
        collection.add(
            ids=[request_id],
            embeddings=[embedding],
            documents=[extracted_text],
            metadatas=[metadata]
        )
        
        logger.info(f"[{request_id}] ✓ Image processing complete")
        
        return {
            "status": "success",
            "transcription": extracted_text or "Image saved",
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
    ar_data: Optional[str] = Form(None)
):
    """Upload video, extract audio and transcribe"""
    if not VIDEO_SUPPORT:
        raise HTTPException(status_code=501, detail="Video support not available - MoviePy not installed")
    
    request_id = datetime.now().strftime("%Y%m%d_%H%M%S_%f")
    logger.info(f"[{request_id}] 🎬 Video upload request")
    
    try:
        # Save video file
        timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
        ext = Path(file.filename).suffix or ".mp4"
        filename = f"video_{timestamp}{ext}"
        filepath = VIDEO_DIR / filename
        
        content = await file.read()
        with open(filepath, "wb") as f:
            f.write(content)
        logger.info(f"[{request_id}] Video saved: {filepath}")
        
        # Extract audio from video
        logger.info(f"[{request_id}] Extracting audio from video...")
        video = VideoFileClip(str(filepath))
        
        # Save audio temporarily
        audio_temp = tempfile.NamedTemporaryFile(suffix=".wav", delete=False)
        video.audio.write_audiofile(audio_temp.name, logger=None)
        
        # Transcribe audio
        logger.info(f"[{request_id}] Transcribing video audio...")
        segments, info = whisper_model.transcribe(audio_temp.name, language="en")
        transcription = " ".join([segment.text for segment in segments])
        
        # Clean up temp file
        os.unlink(audio_temp.name)
        video.close()
        
        logger.info(f"[{request_id}] Transcription: {transcription[:100]}...")
        
        # Generate embedding
        embedding = embedding_model.encode(transcription).tolist()
        
        # Store in ChromaDB
        metadata = {
            "type": "video",
            "filename": filename,
            "timestamp": datetime.now().isoformat(),
            "transcription": transcription,
            "duration": video.duration,
            "fps": video.fps,
            "resolution": f"{video.w}x{video.h}"
        }
        
        if latitude and longitude:
            metadata["latitude"] = latitude
            metadata["longitude"] = longitude
        
        if ar_data:
            metadata["ar_data"] = ar_data
        
        collection.add(
            ids=[request_id],
            embeddings=[embedding],
            documents=[transcription],
            metadatas=[metadata]
        )
        
        logger.info(f"[{request_id}] ✓ Video processing complete")
        
        return {
            "status": "success",
            "transcription": transcription or "Video saved",
            "memory_id": request_id,
            "file_saved": filename
        }
        
    except Exception as e:
        logger.error(f"[{request_id}] ❌ Error: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))


@app.post("/search")
async def search_memories(query: str, limit: int = 10):
    """Semantic search across all memories"""
    logger.info(f"🔍 Search query: {query}")
    
    try:
        # Generate query embedding
        query_embedding = embedding_model.encode(query).tolist()
        
        # Search in ChromaDB
        results = collection.query(
            query_embeddings=[query_embedding],
            n_results=limit
        )
        
        memories = []
        if results['ids'] and results['ids'][0]:
            for i in range(len(results['ids'][0])):
                memories.append({
                    "id": results['ids'][0][i],
                    "distance": results['distances'][0][i],
                    "metadata": results['metadatas'][0][i],
                    "content": results['documents'][0][i]
                })
        
        logger.info(f"✓ Found {len(memories)} matching memories")
        
        return {
            "success": True,
            "query": query,
            "results": memories
        }
        
    except Exception as e:
        logger.error(f"❌ Search error: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))


@app.get("/memories/timeline")
async def get_timeline():
    """Get all memories sorted by timestamp"""
    try:
        all_memories = collection.get()
        
        timeline = []
        if all_memories['ids']:
            for i in range(len(all_memories['ids'])):
                timeline.append({
                    "id": all_memories['ids'][i],
                    "metadata": all_memories['metadatas'][i],
                    "content": all_memories['documents'][i]
                })
        
        # Sort by timestamp
        timeline.sort(key=lambda x: x['metadata'].get('timestamp', ''), reverse=True)
        
        return {
            "success": True,
            "total": len(timeline),
            "timeline": timeline
        }
        
    except Exception as e:
        logger.error(f"❌ Timeline error: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))


@app.get("/stats")
async def get_stats():
    """Get memory statistics"""
    try:
        all_memories = collection.get()
        
        stats = {
            "total": len(all_memories['ids']) if all_memories['ids'] else 0,
            "by_type": {"audio": 0, "image": 0, "video": 0},
            "with_location": 0,
            "with_ar_data": 0
        }
        
        if all_memories['metadatas']:
            for meta in all_memories['metadatas']:
                mem_type = meta.get('type', 'unknown')
                if mem_type in stats['by_type']:
                    stats['by_type'][mem_type] += 1
                
                if meta.get('latitude') and meta.get('longitude'):
                    stats['with_location'] += 1
                
                if meta.get('ar_data'):
                    stats['with_ar_data'] += 1
        
        return stats
        
    except Exception as e:
        logger.error(f"❌ Stats error: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))


@app.get("/media/{media_type}/{filename}")
async def get_media_file(media_type: str, filename: str):
    """Serve media files (images, videos, audio)"""
    try:
        # Determine the correct directory
        if media_type == "audio":
            file_path = AUDIO_DIR / filename
        elif media_type == "images":
            file_path = IMAGE_DIR / filename
        elif media_type == "videos":
            file_path = VIDEO_DIR / filename
        else:
            raise HTTPException(status_code=400, detail="Invalid media type")
        
        # Check if file exists
        if not file_path.exists():
            raise HTTPException(status_code=404, detail="File not found")
        
        # Determine media type for response
        if media_type == "images":
            media_content_type = "image/jpeg"
        elif media_type == "videos":
            media_content_type = "video/mp4"
        else:  # audio
            media_content_type = "audio/m4a"
        
        return FileResponse(
            path=str(file_path),
            media_type=media_content_type,
            filename=filename
        )
        
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"❌ Media serve error: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))


if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=8000, log_level="info")
