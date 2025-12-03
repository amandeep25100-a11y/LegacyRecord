# Dependency Compatibility Verification
# Legacy Record - Backend Dependencies Check

Write-Host "========================================"  -ForegroundColor Cyan
Write-Host "   DEPENDENCY COMPATIBILITY CHECK"  -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Activate venv if exists
if (Test-Path "venv\Scripts\Activate.ps1") {
    & ".\venv\Scripts\Activate.ps1"
}

Write-Host "=== PYTHON VERSION ===" -ForegroundColor Cyan
python --version
Write-Host ""

Write-Host "=== INSTALLED PACKAGES ===" -ForegroundColor Cyan
$packages = @("fastapi", "uvicorn", "faster-whisper", "torch", "chromadb", "sentence-transformers")

foreach ($pkg in $packages) {
    Write-Host "Checking $pkg..." -NoNewline
    $version = python -c "try:`n    import $($pkg.Replace('-', '_')) as m; print(m.__version__)`nexcept: print('NOT FOUND')" 2>$null
    if ($version -ne "NOT FOUND") {
        Write-Host " OK - v$version" -ForegroundColor Green
    } else {
        Write-Host " MISSING" -ForegroundColor Red
    }
}

Write-Host ""
Write-Host "=== CUDA CHECK ===" -ForegroundColor Cyan
python -c "import torch; print('CUDA Available:', torch.cuda.is_available()); print('Device:', torch.cuda.get_device_name(0) if torch.cuda.is_available() else 'CPU')"

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "[OK] Dependency check complete!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan
