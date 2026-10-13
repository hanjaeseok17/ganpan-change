# Saves AI images handed over through the clipboard, without any download dialog.
# The AI image tool page (see gemini-runner.js) copies an image together with the text "ganpan:<card id>";
# this watcher writes it to design/photos/ai/<card id>.png.
#   powershell -STA -ExecutionPolicy Bypass -File tools/ai-photos/clip-saver.ps1
Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing
$out = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..\design\photos\ai'))
$last = ''
Write-Output "watching clipboard -> $out"
while ($true) {
  try {
    $t = [Windows.Forms.Clipboard]::GetText()
    if ($t -match '^ganpan:([a-z0-9-]+)$' -and $t -ne $last) {
      $id = $Matches[1]
      $target = Join-Path $out "$id.png"
      $png = [Windows.Forms.Clipboard]::GetDataObject().GetData('PNG')
      if ($png -is [IO.MemoryStream]) {
        [IO.File]::WriteAllBytes($target, $png.ToArray())
      } else {
        $img = [Windows.Forms.Clipboard]::GetImage()
        if (-not $img) { Start-Sleep -Milliseconds 800; continue }
        $img.Save($target, [Drawing.Imaging.ImageFormat]::Png)
      }
      $last = $t
      Write-Output "saved $id"
      [Windows.Forms.Clipboard]::SetText("ganpan-saved:$id")
    }
  } catch { }
  Start-Sleep -Milliseconds 1200
}
