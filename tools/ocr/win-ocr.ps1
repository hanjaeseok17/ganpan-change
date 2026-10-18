# Reads Korean text from an image with the OCR engine built into Windows 10/11 (Windows.Media.Ocr).
# Used by tools/ai-photos/server.js (POST /api/ocr) so the prototype's photo-translate screen can read
# real street signs on this PC. The Android app uses ML Kit text recognition instead.
#
#   powershell -NoProfile -ExecutionPolicy Bypass -File tools/ocr/win-ocr.ps1 <image>
# Prints JSON: {"lines":["...", ...]}.
# The photo is read at a few sizes (huge sign letters are often missed at full size, small ones when
# shrunk) and in a few looks (as is / high-contrast grey / grey negative), and all lines are merged.
# On the 60 card photos this reads about half of the signs; decorative or vertical lettering still fails.
param([Parameter(Mandatory = $true)][string]$Path, [string]$Scales = '1,0.5,0.3', [string]$Looks = 'plain,gray,invert')
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
Add-Type -AssemblyName System.Drawing
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$null = [Windows.Media.Ocr.OcrEngine, Windows.Foundation, ContentType = WindowsRuntime]
$null = [Windows.Graphics.Imaging.BitmapDecoder, Windows.Foundation, ContentType = WindowsRuntime]
$null = [Windows.Storage.StorageFile, Windows.Storage, ContentType = WindowsRuntime]
$null = [Windows.Globalization.Language, Windows.Globalization, ContentType = WindowsRuntime]

# WinRT async -> .NET Task
$asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
  $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' } | Select-Object -First 1
function Await($op, [Type]$t) { $task = $asTask.MakeGenericMethod($t).Invoke($null, @($op)); $task.Wait(); $task.Result }

$engine = [Windows.Media.Ocr.OcrEngine]::TryCreateFromLanguage([Windows.Globalization.Language]::new('ko'))
if (-not $engine) { throw 'Korean OCR is not installed (Settings > Time & language > Language > Korean > OCR)' }

function Read-Text([string]$file) {
  $sf = Await ([Windows.Storage.StorageFile]::GetFileFromPathAsync($file)) ([Windows.Storage.StorageFile])
  $stream = Await ($sf.OpenAsync([Windows.Storage.FileAccessMode]::Read)) ([Windows.Storage.Streams.IRandomAccessStream])
  try {
    $decoder = Await ([Windows.Graphics.Imaging.BitmapDecoder]::CreateAsync($stream)) ([Windows.Graphics.Imaging.BitmapDecoder])
    $bitmap = Await ($decoder.GetSoftwareBitmapAsync()) ([Windows.Graphics.Imaging.SoftwareBitmap])
    $result = Await ($engine.RecognizeAsync($bitmap)) ([Windows.Media.Ocr.OcrResult])
    @($result.Lines | ForEach-Object { $_.Text })
  } finally { $stream.Dispose() }
}

$src = (Resolve-Path $Path).Path
$img = [System.Drawing.Image]::FromFile($src)
$lines = New-Object System.Collections.Generic.List[string]
try {
  # plain = as is; gray = high-contrast grey; invert = grey negative (light letters on dark signs)
  $mats = @{
    gray   = @(@(.6, .6, .6, 0, 0), @(1.2, 1.2, 1.2, 0, 0), @(.24, .24, .24, 0, 0), @(0, 0, 0, 1, 0), @(-.5, -.5, -.5, 0, 1))
    invert = @(@(-.6, -.6, -.6, 0, 0), @(-1.2, -1.2, -1.2, 0, 0), @(-.24, -.24, -.24, 0, 0), @(0, 0, 0, 1, 0), @(1.5, 1.5, 1.5, 0, 1))
  }
  foreach ($look in ($Looks -split ',')) {
  foreach ($s in ($Scales -split ',' | ForEach-Object { [double]::Parse($_, [Globalization.CultureInfo]::InvariantCulture) })) {
    $w = [int]($img.Width * $s); $h = [int]($img.Height * $s)
    if ($w -lt 40 -or $h -lt 40) { continue }
    $tmp = [IO.Path]::Combine([IO.Path]::GetTempPath(), 'ganpan-ocr-' + [guid]::NewGuid() + '.png')
    $bmp = New-Object System.Drawing.Bitmap $w, $h
    $g = [System.Drawing.Graphics]::FromImage($bmp); $g.InterpolationMode = 'HighQualityBicubic'
    if ($mats.ContainsKey($look)) {
      $attr = New-Object System.Drawing.Imaging.ImageAttributes
      $attr.SetColorMatrix((New-Object System.Drawing.Imaging.ColorMatrix (, [single[][]]$mats[$look])))
      $g.DrawImage($img, (New-Object System.Drawing.Rectangle 0, 0, $w, $h), 0, 0, $img.Width, $img.Height, [System.Drawing.GraphicsUnit]::Pixel, $attr)
    } else { $g.DrawImage($img, 0, 0, $w, $h) }
    $g.Dispose()
    $bmp.Save($tmp, [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
    try { foreach ($l in (Read-Text $tmp)) { if ($l -and -not $lines.Contains($l)) { $lines.Add($l) } } }
    finally { Remove-Item $tmp -ErrorAction SilentlyContinue }
  }
  }
} finally { $img.Dispose() }
@{ lines = @($lines) } | ConvertTo-Json -Compress
