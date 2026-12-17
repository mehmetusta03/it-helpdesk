<#
.SYNOPSIS
    IT Help Desk - otomatik deployment script'i (Windows PowerShell 5.1 / PowerShell 7).

.DESCRIPTION
    1. Ön kontroller: docker, docker compose, .env ve POSTGRES_PASSWORD
    2. git pull --ff-only (en son kod)
    3. Docker imajını derler
    4. Konteynerleri üretim ayarlarıyla (docker-compose.prod.yml) başlatır
    5. Uygulama sağlıklı (healthy) olana kadar bekler; olmazsa logları gösterip hata koduyla çıkar

.EXAMPLE
    .\scripts\deploy.ps1
.EXAMPLE
    .\scripts\deploy.ps1 -SkipPull -Timeout 300
.EXAMPLE
    .\scripts\deploy.ps1 -Dev

.NOTES
    "running scripts is disabled on this system" hatası alırsanız:
    powershell -ExecutionPolicy Bypass -File .\scripts\deploy.ps1
#>
[CmdletBinding()]
param(
    # git pull yapmadan, mevcut kodla deploy et
    [switch]$SkipPull,
    # Sağlık kontrolü için en fazla bekleme süresi (saniye)
    [ValidateRange(1, 3600)]
    [int]$Timeout = 180,
    # docker-compose.prod.yml olmadan (geliştirme ayarlarıyla) çalıştır
    [switch]$Dev
)

# Native komutların (docker, git) hata durumu $LASTEXITCODE ile kontrol edilir. 'Stop' kullanılmaz:
# Windows PowerShell 5.1, stderr'e yazan komutları (ör. docker build ilerleme çıktısı) hata sayıp durdurabilir.
$ErrorActionPreference = 'Continue'
# Türkçe karakterlerin konsolda doğru görünmesi için
try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8 } catch { }

# Script nereden çağrılırsa çağrılsın repo kökünde çalış.
Set-Location (Split-Path -Parent $PSScriptRoot) -ErrorAction Stop

function Write-Step([string]$Message) { Write-Host "`n==> $Message" -ForegroundColor Cyan }
function Fail([string]$Message) {
    Write-Host "`nHATA: $Message" -ForegroundColor Red
    exit 1
}

$composeArgs = @('compose', '-f', 'docker-compose.yml')
if (-not $Dev) { $composeArgs += @('-f', 'docker-compose.prod.yml') }

# docker compose'u verilen ek argümanlarla çalıştırır ve çıkış kodunu döndürür.
function Invoke-Compose {
    & docker @composeArgs @args | Out-Host
    return $LASTEXITCODE
}

# .env içinden bir değişkenin (son) değerini okur.
function Get-EnvFileValue([string]$Name) {
    if (-not (Test-Path '.env')) { return $null }
    $line = Get-Content '.env' | Where-Object { $_ -match "^\s*$Name=" } | Select-Object -Last 1
    if (-not $line) { return $null }
    return ($line -replace "^\s*$Name=", '').Trim().Trim('"', "'")
}

Write-Step 'Ön kontroller'
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Fail 'docker bulunamadı. Docker Desktop kurun.'
}
& docker compose version *> $null
if ($LASTEXITCODE -ne 0) { Fail "'docker compose' (v2) bulunamadı." }
& docker info *> $null
if ($LASTEXITCODE -ne 0) { Fail "Docker çalışmıyor. Docker Desktop'ı başlatın." }

if (-not $Dev) {
    if (-not (Test-Path '.env')) {
        Fail ".env dosyası yok. 'Copy-Item .env.example .env' ile oluşturup şifreleri değiştirin."
    }
    $pgPass = Get-EnvFileValue 'POSTGRES_PASSWORD'
    if ([string]::IsNullOrWhiteSpace($pgPass)) {
        Fail '.env içinde POSTGRES_PASSWORD boş veya tanımlı değil.'
    }
    if ($pgPass -in @('change-me', 'helpdesk_pass')) {
        Fail ".env içindeki POSTGRES_PASSWORD varsayılan değerde ('$pgPass'). Güçlü bir şifre verin."
    }
}
$mode = if ($Dev) { 'development' } else { 'production' }
Write-Host "Tamam (mod: $mode)"

if ($SkipPull) {
    Write-Step 'git pull atlandı (-SkipPull)'
} elseif (Test-Path '.git') {
    Write-Step 'En son kod çekiliyor (git pull --ff-only)'
    & git pull --ff-only
    if ($LASTEXITCODE -ne 0) {
        Fail "git pull başarısız. Yerel değişiklikleri commit'leyin/stash'leyin ya da -SkipPull kullanın."
    }
    Write-Host "Sürüm: $(& git log -1 --format='%h %s')"
} else {
    Write-Step 'git deposu değil, pull atlandı'
}

Write-Step 'İmaj derleniyor'
if ((Invoke-Compose build) -ne 0) { Fail 'Docker imajı derlenemedi.' }

Write-Step "Konteynerler başlatılıyor ve sağlık kontrolü bekleniyor (en fazla $Timeout sn)"
$rc = Invoke-Compose up -d --remove-orphans --wait --wait-timeout $Timeout
if ($rc -ne 0) {
    Invoke-Compose ps | Out-Null
    Write-Host '--- Uygulama logları (son 100 satır) ---'
    Invoke-Compose logs --tail 100 app | Out-Null
    Fail "Uygulama $Timeout saniye içinde sağlıklı duruma geçmedi. Yukarıdaki loglara bakın."
}

Invoke-Compose ps | Out-Null

# Eski build'lerden kalan etiketsiz imajları temizle (çalışan konteynerlere dokunmaz).
& docker image prune -f *> $null

# Yayınlanan portu compose'dan oku (APP_PORT ile değiştirilmiş olabilir).
$appPort = '8080'
$published = & docker @composeArgs port app 8080 2>$null | Select-Object -Last 1
if ($published -match ':(\d+)\s*$') { $appPort = $Matches[1] }

Write-Step "Deployment başarılı: http://localhost:$appPort"
