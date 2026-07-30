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

# Parse the ICO directory ourselves. System.Drawing.Icon cannot read the
# PNG-compressed 256x256 frame that modern exporters write - it silently
# returns a smaller frame, which would make us upscale and blur the result.
$bytes   = [IO.File]::ReadAllBytes($ico)
$count   = [BitConverter]::ToUInt16($bytes, 4)
$entries = @()
for ($i = 0; $i -lt $count; $i++) {
    $o = 6 + ($i * 16)
    $w = $bytes[$o]; if ($w -eq 0) { $w = 256 }
    $len = [BitConverter]::ToUInt32($bytes, $o + 8)
    $off = [BitConverter]::ToUInt32($bytes, $o + 12)
    # PNG-encoded frames start with the 8-byte PNG signature
    $isPng = ($len -gt 8) -and $bytes[$off] -eq 0x89 -and $bytes[$off+1] -eq 0x50 `
             -and $bytes[$off+2] -eq 0x4E -and $bytes[$off+3] -eq 0x47
    $entries += [pscustomobject]@{ Size = $w; Offset = $off; Length = $len; IsPng = $isPng }
}
$entries = $entries | Sort-Object Size
Write-Host ("source .ico: " + (($entries | ForEach-Object {
    "$($_.Size)$(if($_.IsPng){'*'}else{''})" }) -join ', ') + "   (* = png-encoded)")

# returns a Bitmap for one frame, reading png frames straight from the file
function Get-Frame($entry) {
    if ($entry.IsPng) {
        $ms = New-Object IO.MemoryStream (,$bytes[$entry.Offset..($entry.Offset + $entry.Length - 1)])
        return [System.Drawing.Image]::FromStream($ms)
    }
    $ic = New-Object System.Drawing.Icon($ico, $entry.Size, $entry.Size)
    $bm = $ic.ToBitmap(); $ic.Dispose()
    return $bm
}

$largest = $entries[-1]
Write-Host "largest usable frame: $($largest.Size)x$($largest.Size)"

$made = @()
foreach ($size in 16, 32, 48, 64, 128, 256) {
    if ($size -gt $largest.Size) { continue }
    $out = Join-Path $dir "icon-$size.png"

    $exact = $entries | Where-Object { $_.Size -eq $size } | Select-Object -First 1
    if ($exact) {
        # the .ico already has this size drawn properly - use it as-is
        $src = Get-Frame $exact
        $src.Save($out, [System.Drawing.Imaging.ImageFormat]::Png)
        $src.Dispose()
        $made += "$size (exact)"
    } else {
        # downscale from the largest frame, never upscale
        $src = Get-Frame $largest
        $bmp = New-Object System.Drawing.Bitmap $size, $size
        $g   = [System.Drawing.Graphics]::FromImage($bmp)
        $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $g.PixelOffsetMode   = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
        $g.SmoothingMode     = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
        $g.Clear([System.Drawing.Color]::Transparent)
        $g.DrawImage($src, 0, 0, $size, $size)
        $g.Dispose()
        $bmp.Save($out, [System.Drawing.Imaging.ImageFormat]::Png)
        $bmp.Dispose(); $src.Dispose()
        $made += "$size (scaled)"
    }
}

Write-Host ("wrote: " + ($made -join ', ')) -ForegroundColor Green
if ($largest.Size -lt 256) {
    Write-Host ""
    Write-Host "WARNING: largest frame is only $($largest.Size)x$($largest.Size)." -ForegroundColor Yellow
    Write-Host "  Re-export the .ico from a 256x256 original for a crisp desktop icon." -ForegroundColor Yellow
}
