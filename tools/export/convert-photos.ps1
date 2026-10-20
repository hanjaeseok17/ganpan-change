# Copies the sign photos and voice files from design/ into the app assets (PRD §6.4, NFR-3).
#   design/photos/ai/<id>.png  ->  app/src/main/assets/photos/ai/<id>.jpg   (JPEG, quality 85, same size)
#   design/photos/<id>[-n].*   ->  app/src/main/assets/photos/<id>[-n].jpg  (real photos, when there are any)
#   design/audio/<id>.mp3      ->  app/src/main/assets/audio/<id>.mp3
# The originals are 896 x 1200 PNG (about 2.3 MB each); JPEG keeps the app small.
# Usage (Windows PowerShell):  powershell -ExecutionPolicy Bypass -File tools/export/convert-photos.ps1
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$root = Resolve-Path (Join-Path $PSScriptRoot '..\..')
$assets = Join-Path $root 'app\src\main\assets'
$quality = 85

$codec = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq 'image/jpeg' }
$params = New-Object System.Drawing.Imaging.EncoderParameters 1
$params.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter([System.Drawing.Imaging.Encoder]::Quality, [long]$quality)

function Convert-Folder($from, $to) {
    if (-not (Test-Path $from)) { return 0 }
    New-Item -ItemType Directory -Force -Path $to | Out-Null
    $count = 0
    Get-ChildItem $from -File | Where-Object { $_.Extension -match '^\.(png|jpe?g|webp)$' } | ForEach-Object {
        $target = Join-Path $to ($_.BaseName + '.jpg')
        $image = [System.Drawing.Image]::FromFile($_.FullName)
        try {
            # Draw on white so PNG transparency does not turn black in JPEG
            $bitmap = New-Object System.Drawing.Bitmap $image.Width, $image.Height
            $g = [System.Drawing.Graphics]::FromImage($bitmap)
            $g.Clear([System.Drawing.Color]::White)
            $g.DrawImage($image, 0, 0, $image.Width, $image.Height)
            $g.Dispose()
            $bitmap.Save($target, $codec, $params)
            $bitmap.Dispose()
        } finally { $image.Dispose() }
        $count++
    }
    return $count
}

$ai = Convert-Folder (Join-Path $root 'design\photos\ai') (Join-Path $assets 'photos\ai')
$real = Convert-Folder (Join-Path $root 'design\photos') (Join-Path $assets 'photos')

$audioFrom = Join-Path $root 'design\audio'
$audioTo = Join-Path $assets 'audio'
New-Item -ItemType Directory -Force -Path $audioTo | Out-Null
$audio = @(Get-ChildItem $audioFrom -Filter *.mp3 -File -ErrorAction SilentlyContinue)
$audio | Copy-Item -Destination $audioTo -Force

Write-Output "AI photos: $ai, real photos: $real, voice files: $($audio.Count)"
