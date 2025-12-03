# Legacy Record - Backend Startup Script
# Run this script to easily start the server

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "   LEGACY RECORD - BACKEND SERVER" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Check if virtual environment exists
if (-Not (Test-Path "venv")) {
    Write-Host "[!] Virtual environment not found. Creating..." -ForegroundColor Yellow
    python -m venv venv
    Write-Host "[✓] Virtual environment created!" -ForegroundColor Green
}

# Activate virtual environment
Write-Host "[*] Activating virtual environment..." -ForegroundColor Yellow
& ".\venv\Scripts\Activate.ps1"

# Check if dependencies are installed
Write-Host "[*] Checking dependencies..." -ForegroundColor Yellow
$pipList = pip list
if ($pipList -notmatch "fastapi") {
    Write-Host "[!] Dependencies not installed. Installing..." -ForegroundColor Yellow
    pip install -r requirements.txt
    Write-Host ""
    Write-Host "[?] Do you have an NVIDIA GPU? (Y/N)" -ForegroundColor Cyan
    $hasGPU = Read-Host
    
    if ($hasGPU -eq "Y" -or $hasGPU -eq "y") {
        Write-Host "[*] Installing PyTorch with CUDA support..." -ForegroundColor Yellow
        pip install torch torchvision torchaudio --index-url https://download.pytorch.org/whl/cu121
    }
    
    Write-Host "[✓] Dependencies installed!" -ForegroundColor Green
}

# Display network information
Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "   NETWORK INFORMATION" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# Get all IPv4 addresses
$ipAddresses = Get-NetIPAddress -AddressFamily IPv4 | Where-Object {$_.IPAddress -ne "127.0.0.1"}

Write-Host ""
Write-Host "Your PC's IP Addresses:" -ForegroundColor Yellow
foreach ($ip in $ipAddresses) {
    $adapter = Get-NetAdapter | Where-Object {$_.InterfaceIndex -eq $ip.InterfaceIndex}
    Write-Host "  - $($ip.IPAddress) [$($adapter.InterfaceDescription)]" -ForegroundColor Green
}

Write-Host ""
Write-Host "[!] IMPORTANT: Update this IP in your Android app:" -ForegroundColor Yellow
Write-Host "    File: android/app/src/main/java/com/legacyrecord/app/network/NetworkModule.kt" -ForegroundColor White
Write-Host "    Line 16: private const val BASE_URL = ""http://YOUR_IP:8000/""" -ForegroundColor White
Write-Host ""

# Ask if ready to start
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "[?] Ready to start the server? (Y/N)" -ForegroundColor Cyan
$ready = Read-Host

if ($ready -ne "Y" -and $ready -ne "y") {
    Write-Host "[*] Startup cancelled." -ForegroundColor Yellow
    exit
}

# Start the server
Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "   STARTING SERVER..." -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "[*] Loading AI models (first run may take 1-2 minutes)..." -ForegroundColor Yellow
Write-Host "[*] Server will be accessible at: http://0.0.0.0:8000" -ForegroundColor Green
Write-Host "[*] Press Ctrl+C to stop the server" -ForegroundColor Yellow
Write-Host ""

# Run the server
python server.py
