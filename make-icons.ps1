# Regenerates the in-app taskbar PNGs from icon\TrackYoTime.ico.
# Run this whenever the logo changes, then run rebuild.bat.
#   powershell -ExecutionPolicy Bypass -File make-icons.ps1

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$dir = Join-Path $PSScriptRoot 'icon'
$ico = Join-Path $dir 'TrackYoTime.ico'
if (-not (Test-Path $ico)) {
    Write-Host "ERROR: $ico not found." -ForegroundColor Red
    exit 1
}

# find the largest image stored in the .ico (byte 0 of each entry, 0 means 256)
$bytes  = [IO.File]::ReadAllBytes($ico)
$count  = [BitConverter]::ToUInt16($bytes, 4)
$source = 0
for ($i = 0; $i -lt $count; $i++) {
    $w = $bytes[6 + ($i * 16)]
    if ($w -eq 0) { $w = 256 }
    if ($w -gt $source) { $source = $w }
}
Write-Host "source .ico: $count image(s), largest ${source}x${source}"

# ask for the biggest frame, then downscale - never upscale, it only blurs
$icon = New-Object System.Drawing.Icon($ico, $source, $source)
$src  = $icon.ToBitmap()

$made = @()
foreach ($size in 16, 32, 48, 64, 128, 256) {
    if ($size -gt $source) { continue }
    $bmp = New-Object System.Drawing.Bitmap $size, $size
    $g   = [System.Drawing.Graphics]::FromImage($bmp)
    $g.InterpolationMode  = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode    = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.SmoothingMode      = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $g.Clear([System.Drawing.Color]::Transparent)
    $g.DrawImage($src, 0, 0, $size, $size)
    $g.Dispose()
    $bmp.Save((Join-Path $dir "icon-$size.png"), [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
    $made += $size
}
$src.Dispose(); $icon.Dispose()

Write-Host ("wrote: " + (($made | ForEach-Object { "icon-$_.png" }) -join ', ')) -ForegroundColor Green
if ($source -lt 256) {
    Write-Host ""
    Write-Host "WARNING: source icon is only ${source}x${source}." -ForegroundColor Yellow
    Write-Host "  Re-export TrackYoTime.ico from a 256x256 original, with 16/32/48/256" -ForegroundColor Yellow
    Write-Host "  all packed into the one .ico, for a crisp desktop icon." -ForegroundColor Yellow
}
