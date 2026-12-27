$ErrorActionPreference = 'Stop'

$projectRoot = 'C:\Users\david\git\StamfordFeeds'
$sourceDir = Join-Path $projectRoot 'src\main\resources\feedcosts'
$outDir = Join-Path $projectRoot 'icons'
$outFile = Join-Path $outDir 'corn-dollar.ico'

$sizes = @(16, 32, 64, 128, 256)
$pngFiles = @()

foreach ($size in $sizes) {
    $path = Join-Path $sourceDir ("corn-dollar-icon-$size.png")
    if (-not (Test-Path $path)) {
        throw "Missing source PNG: $path"
    }
    $pngFiles += $path
}

New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$entries = @()
$pngDataList = @()
foreach ($path in $pngFiles) {
    $bytes = [System.IO.File]::ReadAllBytes($path)
    $pngDataList += ,$bytes

    Add-Type -AssemblyName System.Drawing
    $img = [System.Drawing.Image]::FromFile($path)
    try {
        $entries += [pscustomobject]@{
            Width  = [int]$img.Width
            Height = [int]$img.Height
            Size   = [int]$bytes.Length
        }
    }
    finally {
        $img.Dispose()
    }
}

$headerSize = 6
$dirEntrySize = 16
$imageOffset = $headerSize + ($entries.Count * $dirEntrySize)

$fs = [System.IO.File]::Open($outFile, [System.IO.FileMode]::Create, [System.IO.FileAccess]::Write)
$bw = New-Object System.IO.BinaryWriter($fs)
try {
    # ICONDIR header
    $bw.Write([UInt16]0) # reserved
    $bw.Write([UInt16]1) # type = icon
    $bw.Write([UInt16]$entries.Count)

    $currentOffset = $imageOffset
    for ($i = 0; $i -lt $entries.Count; $i++) {
        $entry = $entries[$i]

        $widthByte = if ($entry.Width -ge 256) { 0 } else { [byte]$entry.Width }
        $heightByte = if ($entry.Height -ge 256) { 0 } else { [byte]$entry.Height }

        $bw.Write($widthByte)
        $bw.Write($heightByte)
        $bw.Write([byte]0)       # color count
        $bw.Write([byte]0)       # reserved
        $bw.Write([UInt16]1)     # color planes
        $bw.Write([UInt16]32)    # bits per pixel
        $bw.Write([UInt32]$entry.Size)
        $bw.Write([UInt32]$currentOffset)

        $currentOffset += $entry.Size
    }

    for ($i = 0; $i -lt $pngDataList.Count; $i++) {
        $bw.Write($pngDataList[$i])
    }
}
finally {
    $bw.Dispose()
    $fs.Dispose()
}

Write-Output "Created $outFile"