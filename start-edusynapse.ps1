
$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$aiPath = Join-Path $root "ai-service"
$backendPath = Join-Path $root "backend"
$frontendPath = Join-Path $root "frontend"

# Load saved credentials
$keyFile = Join-Path $root "shared-ai-key.tmp"
$dbFile = Join-Path $root "ai-db-password.tmp"

if (!(Test-Path $keyFile) -or !(Test-Path $dbFile)) {
    Write-Host "Credential files missing. Setup needs repair." -ForegroundColor Red
    exit 1
}

$key = (Get-Content $keyFile -Raw).Trim()
$aiDbPassword = (Get-Content $dbFile -Raw).Trim()

if ($key -notmatch '^[A-Za-z0-9+/]{43}=$') {
    Write-Host "Invalid AI key." -ForegroundColor Red
    exit 1
}

# Ask for MySQL root password
$secure = Read-Host "Enter MySQL root password" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $secure).Password

# Optional: automatic absence e-mails to parents (press Enter to skip)
$mailUser = (Read-Host "Gmail address for absence e-mails (press Enter to skip)").Trim()
if ($mailUser -ne "") {
    $mailSecure = Read-Host "Gmail App Password (16 characters)" -AsSecureString
    $env:MAIL_USERNAME = $mailUser
    $env:MAIL_PASSWORD = ([System.Net.NetworkCredential]::new("", $mailSecure).Password) -replace '\s', ''
    $env:EDUSYNAPSE_MAIL_ENABLED = "true"
    Write-Host "Absence e-mails: ENABLED" -ForegroundColor Green
} else {
    $env:EDUSYNAPSE_MAIL_ENABLED = "false"
    Write-Host "Absence e-mails: disabled (absences will be logged as Skipped)" -ForegroundColor Yellow
}

# Configure shared environment
$env:DB_USERNAME = "root"
$env:AI_SERVICE_API_KEY = $key
$env:EDUSYNAPSE_AI_API_KEY = $key
$env:AI_DB_HOST = "localhost"
$env:AI_DB_PORT = "3306"
$env:AI_DB_NAME = "edusynapse_db"
$env:AI_DB_USER = "edusynapse_ai"
$env:AI_DB_PASSWORD = $aiDbPassword
$env:EDUSYNAPSE_AI_URL = "http://localhost:8000"

# Generate a fresh JWT secret
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:EDUSYNAPSE_JWT_SECRET = [Convert]::ToBase64String($bytes)

# Launch all three services
Start-Process powershell.exe -WorkingDirectory $aiPath -ArgumentList '-NoExit','-Command','& .\.venv\Scripts\Activate.ps1; python -m uvicorn app.main:app --port 8000'

Start-Process powershell.exe -WorkingDirectory $backendPath -ArgumentList '-NoExit','-Command','mvn spring-boot:run'

Start-Process powershell.exe -WorkingDirectory $frontendPath -ArgumentList '-NoExit','-Command','npm run dev'

Write-Host "EduSynapse AI startup commands launched!" -ForegroundColor Green
