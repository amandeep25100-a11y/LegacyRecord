"""
Legacy Record - Backend Server
A privacy-first local server for audio transcription and vector storage.

Hardware Optimized for: NVIDIA RTX 4050 6GB VRAM
Uses faster-whisper with int8 quantization for memory efficiency.
"""

import os
import logging
from datetime import datetime
from pathlib import Path
from typing import Optional

from fastapi import FastAPI, File, UploadFile, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
import uvicorn

from faster_whisper import WhisperModel
import chromadb
from chromadb.config import Settings
from sentence_transformers import SentenceTransformer

# Configure enhanced logging with rotation and detailed formatting
import sys
from pathlib import Path

# Create logs directory
LOGS_DIR = Path("logs")
LOGS_DIR.mkdir(exist_ok=True)

# Configure logging with file handler
logging.basicConfig(
    level=logging.DEBUG,  # Changed to DEBUG for detailed logs
    format='%(asctime)s - %(name)s - %(levelname)s - [%(filename)s:%(lineno)d] - %(message)s',
    handlers=[
        logging.FileHandler(LOGS_DIR / 'server.log'),
        logging.StreamHandler(sys.stdout)
    ]
)
logger = logging.getLogger(__name__)

# Log startup info
logger.info("="*80)
logger.info("LEGACY RECORD SERVER - Starting Up")
logger.info(f"Python Version: {sys.version}")
logger.info(f"Working Directory: {Path.cwd()}")
logger.info("="*80)

# Initialize FastAPI app
app = FastAPI(
    title="Legacy Record API",
    description="Privacy-first audio memory capture system",
    version="1.0.0"
)

# CORS configuration for local network access
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],  # Allow all origins for local hotspot usage
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Directory setup
MEMORIES_DIR = Path("memories")
MEMORIES_DIR.mkdir(exist_ok=True)

DB_DIR = Path("chromadb_storage")
DB_DIR.mkdir(exist_ok=True)

# Global model instances (loaded on startup)
whisper_model: Optional[WhisperModel] = None
embedding_model: Optional[SentenceTransformer] = None
chroma_client: Optional[chromadb.Client] = None
collection = None


@app.on_event("startup")
async def startup_event():
    """Initialize AI models and database on server startup."""
    global whisper_model, embedding_model, chroma_client, collection
    
    logger.info("🚀 Initializing Legacy Record Backend...")
    
    # Check system resources
    try:
        import torch
        cuda_available = torch.cuda.is_available()
        if cuda_available:
            logger.info(f"✓ CUDA Available: {torch.cuda.get_device_name(0)}")
            logger.info(f"✓ CUDA Version: {torch.version.cuda}")
            logger.info(f"✓ Total VRAM: {torch.cuda.get_device_properties(0).total_memory / 1024**3:.2f} GB")
        else:
            logger.warning("⚠ CUDA not available. Using CPU (will be slower)")
    except Exception as e:
        logger.error(f"Error checking CUDA: {e}", exc_info=True)
    
    # Initialize faster-whisper with int8 quantization for 6GB VRAM
    logger.info("Loading faster-whisper model (base.en, int8)...")
    try:
        device = "cuda" if cuda_available else "cpu"
        whisper_model = WhisperModel(
            "base.en",  # Use base.en for English, or "base" for multilingual
            device=device,  # Use GPU if available
            compute_type="int8",  # Memory-efficient quantization
            download_root="./models"  # Cache models locally
        )
        logger.info(f"✓ Whisper model loaded successfully on {device.upper()}")
    except Exception as e:
        logger.error(f"Failed to load Whisper model on GPU: {e}", exc_info=True)
        logger.warning("Falling back to CPU...")
        try:
            whisper_model = WhisperModel(
                "base.en",
                device="cpu",
                compute_type="int8"
            )
            logger.info("✓ Whisper model loaded on CPU")
        except Exception as cpu_error:
            logger.critical(f"Failed to load Whisper model on CPU: {cpu_error}", exc_info=True)
            raise RuntimeError("Cannot initialize Whisper model. Check installation.")
    
    # Initialize sentence transformer for embeddings
    logger.info("Loading sentence transformer for embeddings...")
    try:
        embedding_model = SentenceTransformer('all-MiniLM-L6-v2')
        # Test the model
        test_embedding = embedding_model.encode("test")
        logger.info(f"✓ Embedding model loaded (output dim: {len(test_embedding)})")
    except Exception as e:
        logger.critical(f"Failed to load embedding model: {e}", exc_info=True)
        raise RuntimeError("Cannot initialize embedding model. Check internet connection for first download.")
    
    # Initialize ChromaDB with persistent storage
    logger.info("Initializing ChromaDB...")
    try:
        chroma_client = chromadb.Client(Settings(
            persist_directory=str(DB_DIR),
            anonymized_telemetry=False
        ))
        
        # Get or create collection
        collection = chroma_client.get_or_create_collection(
            name="legacy_logs",
            metadata={"description": "Audio memory transcriptions with embeddings"}
        )
        doc_count = collection.count()
        logger.info(f"✓ ChromaDB initialized (Collection: legacy_logs, Documents: {doc_count})")
        
        # Log database location
        logger.info(f"Database path: {DB_DIR.absolute()}")
        logger.info(f"Memories path: {MEMORIES_DIR.absolute()}")
        
    except Exception as e:
        logger.critical(f"Failed to initialize ChromaDB: {e}", exc_info=True)
        raise RuntimeError("Cannot initialize vector database. Check disk permissions.")
    
    logger.info("="*80)
    logger.info("🎉 Backend ready! Listening for audio memories...")
    logger.info(f"API Docs: http://0.0.0.0:8000/docs")
    logger.info("="*80)


@app.get("/")
async def root():
    """Health check endpoint."""
    return {
        "status": "online",
        "service": "Legacy Record API",
        "version": "1.0.0",
        "memories_stored": collection.count() if collection else 0
    }


@app.post("/upload-memory/")
async def upload_memory(audio: UploadFile = File(...)):
    """
    Upload audio file for transcription and vector storage.
    
    Accepts: .m4a, .wav, .mp3, .ogg
    Returns: Transcription and storage confirmation
    """
    request_id = datetime.now().strftime("%Y%m%d_%H%M%S_%f")
    logger.info(f"[{request_id}] ========== NEW UPLOAD REQUEST ==========")
    
    try:
        # Validate file type
        allowed_extensions = ['.m4a', '.wav', '.mp3', '.ogg', '.flac']
        file_ext = os.path.splitext(audio.filename)[1].lower()
        
        logger.info(f"[{request_id}] Received file: {audio.filename} (type: {file_ext})")
        
        if file_ext not in allowed_extensions:
            logger.warning(f"[{request_id}] Invalid file type: {file_ext}")
            raise HTTPException(
                status_code=400,
                detail=f"Unsupported file type. Allowed: {', '.join(allowed_extensions)}"
            )
        
        # Generate timestamp-based filename
        timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
        safe_filename = f"memory_{timestamp}{file_ext}"
        file_path = MEMORIES_DIR / safe_filename
        
        # Save uploaded file
        logger.info(f"[{request_id}] Saving to: {file_path}")
        file_size = 0
        with open(file_path, "wb") as f:
            content = await audio.read()
            file_size = len(content)
            f.write(content)
        
        logger.info(f"[{request_id}] File saved ({file_size / 1024:.2f} KB)")
        
        # Transcribe audio using faster-whisper
        logger.info(f"[{request_id}] Starting transcription...")
        transcription_start = datetime.now()
        
        segments, info = whisper_model.transcribe(
            str(file_path),
            beam_size=5,
            language="en",  # Set to None for auto-detection
            vad_filter=True,  # Voice Activity Detection
            vad_parameters=dict(min_silence_duration_ms=500)
        )
        
        # Combine all segments into full transcription
        transcription_parts = []
        for segment in segments:
            transcription_parts.append(segment.text)
            logger.debug(f"[{request_id}] Segment: {segment.text}")
        
        full_transcription = " ".join(transcription_parts).strip()
        transcription_time = (datetime.now() - transcription_start).total_seconds()
        
        logger.info(f"[{request_id}] Transcription complete in {transcription_time:.2f}s")
        logger.info(f"[{request_id}] Length: {len(full_transcription)} chars")
        
        if not full_transcription:
            logger.warning(f"[{request_id}] No speech detected in audio")
            return JSONResponse(
                status_code=200,
                content={
                    "status": "success",
                    "transcription": "",
                    "warning": "No speech detected in audio file",
                    "file_saved": str(file_path),
                    "request_id": request_id
                }
            )
        
        # Generate embedding
        logger.info(f"[{request_id}] Generating vector embedding...")
        embedding_start = datetime.now()
        embedding = embedding_model.encode(full_transcription).tolist()
        embedding_time = (datetime.now() - embedding_start).total_seconds()
        logger.info(f"[{request_id}] Embedding generated in {embedding_time:.2f}s")
        
        # Store in ChromaDB
        logger.info(f"[{request_id}] Storing in ChromaDB...")
        doc_id = f"memory_{timestamp}"
        collection.add(
            documents=[full_transcription],
            embeddings=[embedding],
            metadatas=[{
                "timestamp": timestamp,
                "filename": safe_filename,
                "duration_seconds": info.duration,
                "language": info.language,
                "language_probability": info.language_probability,
                "file_size_bytes": file_size,
                "transcription_time_seconds": transcription_time
            }],
            ids=[doc_id]
        )
        
        total_time = transcription_time + embedding_time
        logger.info(f"[{request_id}] ✅ Memory stored successfully (ID: {doc_id})")
        logger.info(f"[{request_id}] Total processing time: {total_time:.2f}s")
        logger.info(f"[{request_id}] ========================================")
        
        return {
            "status": "success",
            "transcription": full_transcription,
            "memory_id": doc_id,
            "metadata": {
                "duration": round(info.duration, 2),
                "language": info.language,
                "confidence": round(info.language_probability, 2),
                "stored_at": timestamp,
                "processing_time_seconds": round(total_time, 2),
                "file_size_kb": round(file_size / 1024, 2)
            },
            "request_id": request_id
        }
    
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[{request_id}] ❌ Error processing memory: {str(e)}", exc_info=True)
        # Clean up file on error
        if 'file_path' in locals() and file_path.exists():
            file_path.unlink()
            logger.info(f"[{request_id}] Cleaned up failed upload file")
        raise HTTPException(status_code=500, detail=f"Processing failed: {str(e)}")


@app.get("/search-memories/")
async def search_memories(query: str, limit: int = 5):
    """
    Search stored memories using semantic similarity.
    
    Args:
        query: Search query text
        limit: Maximum number of results (default: 5)
    """
    try:
        if not query.strip():
            raise HTTPException(status_code=400, detail="Query cannot be empty")
        
        # Generate query embedding
        query_embedding = embedding_model.encode(query).tolist()
        
        # Search ChromaDB
        results = collection.query(
            query_embeddings=[query_embedding],
            n_results=min(limit, collection.count())
        )
        
        # Format results
        memories = []
        if results['documents'][0]:
            for i in range(len(results['documents'][0])):
                memories.append({
                    "id": results['ids'][0][i],
                    "text": results['documents'][0][i],
                    "metadata": results['metadatas'][0][i],
                    "similarity": 1 - results['distances'][0][i]  # Convert distance to similarity
                })
        
        return {
            "query": query,
            "results_found": len(memories),
            "memories": memories
        }
    
    except Exception as e:
        logger.error(f"Search error: {str(e)}")
        raise HTTPException(status_code=500, detail=f"Search failed: {str(e)}")


@app.get("/stats/")
async def get_stats():
    """Get server statistics."""
    return {
        "total_memories": collection.count() if collection else 0,
        "storage_path": str(MEMORIES_DIR.absolute()),
        "database_path": str(DB_DIR.absolute()),
        "models": {
            "whisper": "base.en (int8)",
            "embeddings": "all-MiniLM-L6-v2"
        }
    }


if __name__ == "__main__":
    # Run server on all interfaces (0.0.0.0) to accept hotspot connections
    uvicorn.run(
        app,
        host="0.0.0.0",
        port=8000,
        log_level="info"
    )
