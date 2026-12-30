param(
    [switch]$SetupWifi,
    [switch]$ReverseOnly,
    [int]$Port = 3000
)

$ErrorActionPreference = "Continue"

function Find-Adb {
    $cmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $sdkAdb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
    if (Test-Path $sdkAdb) { return $sdkAdb }
    return $null
}

function Get-LanIpv4 {
    $ipOutput = ipconfig
    $candidates = @()
    foreach ($line in $ipOutput) {
        if ($line -match 'IPv4 Address[.\s]*:\s*(\d+\.\d+\.\d+\.\d+)') {
            $ip = $matches[1]
            if ($ip -notlike '127.*' -and $ip -notlike '169.254.*' -and $ip -notlike '172.*') {
                $candidates += $ip
            }
        }
    }
    if ($candidates.Count -eq 0) {
        foreach ($line in $ipOutput) {
            if ($line -match 'IPv4 Address[.\s]*:\s*(\d+\.\d+\.\d+\.\d+)') {
                $ip = $matches[1]
                if ($ip -notlike '127.*' -and $ip -notlike '169.254.*') {
                    $candidates += $ip
                }
            }
        }
    }
    return $candidates
}

Write-Host "=== Screna: Koneksi HP & Server Portal Dokter ===" -ForegroundColor Cyan

# 1. Deteksi & aktifkan adb reverse untuk koneksi kabel USB
$adbPath = Find-Adb
if ($adbPath) {
    $devices = & $adbPath devices | Select-String '\tdevice$'
    if ($devices) {
        foreach ($dev in $devices) {
            $serial = ($dev -split '\s+')[0]
            & $adbPath -s $serial reverse "tcp:$Port" "tcp:$Port" | Out-Null
            Write-Host "[OK] Kabel USB aktif ($serial): adb reverse tcp:$Port tcp:$Port" -ForegroundColor Green
            Write-Host "     Alamat server di HP (mode Kabel USB): http://127.0.0.1:$Port/" -ForegroundColor White
        }
    } else {
        Write-Host "[INFO] Belum ada HP USB yang terdeteksi. Sambungkan kabel USB dan aktifkan USB Debugging jika ingin mode kabel." -ForegroundColor Yellow
    }
} else {
    Write-Host "[WARN] adb.exe tidak ditemukan. Pastikan Android SDK Platform-Tools sudah terpasang." -ForegroundColor Yellow
}

# 2. Tampilkan alamat IP LAN untuk mode Wi-Fi tanpa kabel
$lanIps = Get-LanIpv4
if ($lanIps.Count -gt 0) {
    Write-Host "[INFO] Alamat Wi-Fi Laptop (mode tanpa kabel):" -ForegroundColor Cyan
    foreach ($ip in $lanIps) {
        Write-Host "       http://${ip}:$Port/" -ForegroundColor White
    }
}

# 3. Pengaturan opsional sekali jalan untuk meneruskan port Wi-Fi Windows -> WSL2 (butuh Administrator)
if ($SetupWifi) {
    Write-Host ""
    Write-Host "Menyiapkan portproxy Wi-Fi Windows -> WSL2 & Firewall port $Port..." -ForegroundColor Cyan
    $wslIpRaw = wsl -d Ubuntu -- hostname -I
    $wslIp = ($wslIpRaw -split '\s+' | Where-Object { $_ -match '^\d+\.\d+\.\d+\.\d+$' } | Select-Object -First 1)
    if (-not $wslIp) {
        Write-Host "[GAGAL] Tidak bisa membaca IP WSL Ubuntu. Pastikan Ubuntu aktif." -ForegroundColor Red
        exit 1
    }
    Write-Host "IP WSL2 terdeteksi: $wslIp" -ForegroundColor Green
    netsh interface portproxy delete v4tov4 listenport=$Port listenaddress=0.0.0.0 | Out-Null
    netsh interface portproxy add v4tov4 listenport=$Port listenaddress=0.0.0.0 connectport=$Port connectaddress=$wslIp
    $ruleName = "Screna API Port $Port"
    netsh advfirewall firewall delete rule name="$ruleName" | Out-Null
    netsh advfirewall firewall add rule name="$ruleName" dir=in action=allow protocol=TCP localport=$Port
    Write-Host "[OK] Mode Wi-Fi siap! Pastikan HP dan laptop berada di jaringan Wi-Fi yang sama." -ForegroundColor Green
}

if ($ReverseOnly) {
    exit 0
}

Write-Host ""
Write-Host "Menjalankan build produksi ringan + server Screna (Web Dokter & API HP) di http://localhost:$Port ..." -ForegroundColor Cyan
Write-Host "Tekan Ctrl+C untuk menghentikan server." -ForegroundColor DarkGray
Write-Host ""

wsl -d Ubuntu -- bash -ic "cd /mnt/c/Users/Farrel/AndroidStudioProjects/screna-pwa && npm run build && npm run start:node"
