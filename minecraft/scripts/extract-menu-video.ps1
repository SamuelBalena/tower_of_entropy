<#
.SYNOPSIS
    Extracts crisp nearest-neighbor frames from assets/ui/menu/*.mp4 into the mod's menu frames folder
    and writes manifest.json + menu_bg_static.png.
.EXAMPLE
    winget install Gyan.FFmpeg
    .\minecraft\scripts\extract-menu-video.ps1
#>
param(
    [string]$VideoPath = "",
    [int]$Width = 640,
    [int]$Height = 360,
    [int]$Fps = 12,
    [string]$Format = "png"
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$menuDir = Join-Path $repoRoot 'assets\ui\menu'
$outBase = Join-Path $repoRoot 'minecraft\src\main\resources\assets\towerofentropy\textures\gui\menu'
$framesDir = Join-Path $outBase 'frames'

$ffmpeg = Get-Command ffmpeg -ErrorAction SilentlyContinue
if (-not $ffmpeg) {
    Write-Error "ffmpeg not found in PATH. Install it with: winget install Gyan.FFmpeg (then restart your terminal)."
    exit 1
}

if ([string]::IsNullOrWhiteSpace($VideoPath)) {
    $mp4 = Get-ChildItem -Path $menuDir -Filter '*.mp4' -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $mp4) {
        Write-Error "No .mp4 file found in $menuDir"
        exit 1
    }
    $VideoPath = $mp4.FullName
}

New-Item -ItemType Directory -Path $framesDir -Force | Out-Null
Get-ChildItem -Path $framesDir -Filter "frame_*.*" -ErrorAction SilentlyContinue | Remove-Item -Force

$vf = "fps=$Fps,scale=${Width}:${Height}:flags=neighbor"
$pattern = Join-Path $framesDir ("frame_%03d." + $Format)
Write-Host "Extracting frames from $VideoPath -> $pattern ($Width x $Height @ $Fps FPS, nearest-neighbor)..."
& ffmpeg -y -i $VideoPath -an -vf $vf -start_number 0 $pattern
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$frames = Get-ChildItem -Path $framesDir -Filter ("frame_*." + $Format) | Sort-Object Name
$count = $frames.Count
if ($count -gt 0) {
    # Save first frame as static fallback for secondary screens
    $staticOut = Join-Path $outBase 'menu_bg_static.png'
    & ffmpeg -y -i $frames[0].FullName $staticOut
}

$manifest = @{
    frameCount = $count
    fps = $Fps
    width = $Width
    height = $Height
    extension = $Format
    loopMode = "loop"
    recommendedScrimAlpha = 0.42
} | ConvertTo-Json -Depth 3
Set-Content -Path (Join-Path $framesDir 'manifest.json') -Value $manifest -Encoding UTF8

$totalMb = [math]::Round((($frames | Measure-Object -Property Length -Sum).Sum / 1MB), 2)
Write-Host "Done! Extracted $count frames ($totalMb MB total) and updated manifest.json."
