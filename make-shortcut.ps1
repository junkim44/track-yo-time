# Creates a "Track Yo Time" shortcut on the Desktop.
# Run this once after a successful rebuild.bat (and again if you move the project).
#   powershell -ExecutionPolicy Bypass -File make-shortcut.ps1

$ErrorActionPreference = 'Stop'
$proj = $PSScriptRoot
$jar  = Join-Path $proj 'dist\TrackYoTime.jar'
$ico  = Join-Path $proj 'dist\TrackYoTime.ico'

if (-not (Test-Path $jar)) {
    Write-Host "ERROR: $jar not found. Run rebuild.bat first." -ForegroundColor Red
    exit 1
}

# find javaw.exe (windowed launcher - no console window).
# same search order as rebuild.bat, since PATH is often stale in a shell that
# was already open when the JDK was installed.
$candidates = @()
if ($env:JAVA_HOME) { $candidates += (Join-Path $env:JAVA_HOME 'bin\javaw.exe') }
$onPath = Get-Command javaw -ErrorAction SilentlyContinue
if ($onPath) { $candidates += $onPath.Source }
foreach ($root in @(
    "$env:USERPROFILE\.jdks",
    'C:\Program Files\Java',
    'C:\Program Files\Eclipse Adoptium',
    'C:\Program Files\Microsoft',
    'C:\Program Files\Amazon Corretto',
    'C:\Program Files\Zulu'
)) {
    if (Test-Path $root) {
        $candidates += Get-ChildItem $root -Directory -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending |
            ForEach-Object { Join-Path $_.FullName 'bin\javaw.exe' }
    }
}

$javaw = $candidates | Where-Object { $_ -and (Test-Path $_) } | Select-Object -First 1
if (-not $javaw) {
    Write-Host "ERROR: javaw.exe not found. Install a JDK (see rebuild.bat)." -ForegroundColor Red
    exit 1
}

$lnk = Join-Path ([Environment]::GetFolderPath('Desktop')) 'Track Yo Time.lnk'
$s = (New-Object -ComObject WScript.Shell).CreateShortcut($lnk)
$s.TargetPath       = $javaw
$s.Arguments        = "-jar `"$jar`""
$s.WorkingDirectory = (Join-Path $proj 'dist')   # so audio\ resolves at runtime
$s.Description      = 'Track Yo Time'
if (Test-Path $ico) {
    $s.IconLocation = "$ico,0"
} else {
    Write-Host "WARNING: no dist\TrackYoTime.ico - using default Java icon." -ForegroundColor Yellow
}
$s.Save()

Write-Host "Created: $lnk" -ForegroundColor Green
Write-Host "  target: $javaw -jar $jar"
