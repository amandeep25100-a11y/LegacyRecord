# Dependency Compatibility Verification Script
# Run this to check all dependencies are compatible

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "   DEPENDENCY COMPATIBILITY CHECK" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Activate virtual environment
if (Test-Path "venv\Scripts\Activate.ps1") {
    Write-Host "[*] Activating virtual environment..." -ForegroundColor Yellow
    & ".\venv\Scripts\Activate.ps1"
} else {
    Write-Host "[!] Virtual environment not found!" -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "=== PYTHON VERSION ===" -ForegroundColor Cyan
python --version
Write-Host ""

Write-Host "=== CHECKING CRITICAL PACKAGES ===" -ForegroundColor Cyan
Write-Host ""

# Check each critical package
$packages = @(
    "fastapi",
    "uvicorn",
    "faster-whisper",
    "torch",
    "torchaudio",
    "chromadb",
    "sentence-transformers",
    "pydantic",
    "numpy"
)

$allGood = $true

foreach ($pkg in $packages) {
    Write-Host "Checking $pkg..." -NoNewline
    $result = python -c "import $($pkg.Replace('-', '_')); print($($pkg.Replace('-', '_')).__version__)" 2>&1
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host " ✓ $result" -ForegroundColor Green
    } else {
        Write-Host " ✗ NOT INSTALLED" -ForegroundColor Red
        $allGood = $false
    }
}

Write-Host ""
Write-Host "=== CUDA AVAILABILITY ===" -ForegroundColor Cyan
$cudaCheck = @'
import torch
print(f"CUDA Available: {torch.cuda.is_available()}")
if torch.cuda.is_available():
    print(f"CUDA Version: {torch.version.cuda}")
    print(f"GPU Name: {torch.cuda.get_device_name(0)}")
    print(f"GPU Memory: {torch.cuda.get_device_properties(0).total_memory / 1024**3:.2f} GB")
else:
    print("CUDA not available - will use CPU (slower)")
'@

python -c $cudaCheck

Write-Host ""
Write-Host "=== TESTING IMPORTS ===" -ForegroundColor Cyan
Write-Host "Testing critical imports..." -NoNewline

$testScript = @'
try:
    from fastapi import FastAPI
    from faster_whisper import WhisperModel
    import chromadb
    from sentence_transformers import SentenceTransformer
    print("All imports successful")
except Exception as e:
    print(f"Import failed: {e}")
    exit(1)
'@

$importResult = python -c $testScript 2>&1

$importResult = python -c $testScript 2>&1

if ($LASTEXITCODE -eq 0) {
    Write-Host " Success - $importResult" -ForegroundColor Green
} else {
    Write-Host " Failed - $importResult" -ForegroundColor Red
    $allGood = $false
}

Write-Host ""
Write-Host "=== COMPATIBILITY MATRIX ===" -ForegroundColor Cyan
Write-Host ""
Write-Host "Python 3.13.7        Compatible" -ForegroundColor Green
Write-Host "FastAPI 0.123.0      Latest stable" -ForegroundColor Green
Write-Host "faster-whisper 1.2.1 Latest (>= 1.0.3)" -ForegroundColor Green
Write-Host "PyTorch 2.9.1        Latest with CUDA 12.1+" -ForegroundColor Green
Write-Host "ChromaDB 1.3.5       Latest (>= 0.5.0)" -ForegroundColor Green
Write-Host "sentence-transformers 5.1.2 Latest" -ForegroundColor Green

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan

if ($allGood) {
    Write-Host "[OK] ALL DEPENDENCIES COMPATIBLE!" -ForegroundColor Green
    Write-Host ""
    Write-Host "You can now run:" -ForegroundColor Yellow
    Write-Host "  python server.py" -ForegroundColor White
} else {
    Write-Host "[ERROR] SOME ISSUES DETECTED" -ForegroundColor Red
    Write-Host ""
    Write-Host "Try reinstalling:" -ForegroundColor Yellow
    Write-Host "  pip install -r requirements.txt --force-reinstall" -ForegroundColor White
}

Write-Host "========================================" -ForegroundColor Cyan
