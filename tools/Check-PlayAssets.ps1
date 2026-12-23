[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot

function Read-StrictUtf8([string]$Path) {
    $bytes = [IO.File]::ReadAllBytes($Path)
    $utf8 = New-Object System.Text.UTF8Encoding($false, $true)
    try { return $utf8.GetString($bytes) }
    catch { throw "'$Path' is not valid UTF-8: $($_.Exception.Message)" }
}

function Assert-Length([string]$Name, [string]$Value, [int]$Maximum) {
    $count = $Value.Trim().Length
    if ($count -gt $Maximum) { throw "$Name is $count characters; maximum is $Maximum." }
    if ($count -eq 0) { throw "$Name is empty." }
    Write-Host "OK: $Name ($count/$Maximum characters)"
}

function Assert-Png([string]$RelativePath, [int]$Width, [int]$Height, [int]$ColorType, [Nullable[long]]$MaxBytes = $null) {
    $path = Join-Path $repoRoot $RelativePath
    if (!(Test-Path -LiteralPath $path -PathType Leaf)) { throw "Missing PNG: $RelativePath" }
    $bytes = [IO.File]::ReadAllBytes($path)
    if ($null -ne $MaxBytes -and $bytes.Length -gt $MaxBytes) {
        throw "$RelativePath exceeds the $MaxBytes byte limit."
    }
    $signature = [byte[]](137,80,78,71,13,10,26,10)
    if ($bytes.Length -lt 26) { throw "$RelativePath is too short to contain a PNG IHDR." }
    for ($i = 0; $i -lt 8; $i++) { if ($bytes[$i] -ne $signature[$i]) { throw "$RelativePath has an invalid PNG signature." } }
    if ([Text.Encoding]::ASCII.GetString($bytes, 12, 4) -ne 'IHDR') { throw "$RelativePath has no PNG IHDR at the expected offset." }
    $actualWidth = ([long]$bytes[16] -shl 24) -bor ([long]$bytes[17] -shl 16) -bor ([long]$bytes[18] -shl 8) -bor [long]$bytes[19]
    $actualHeight = ([long]$bytes[20] -shl 24) -bor ([long]$bytes[21] -shl 16) -bor ([long]$bytes[22] -shl 8) -bor [long]$bytes[23]
    if ($actualWidth -ne $Width -or $actualHeight -ne $Height) { throw "$RelativePath is ${actualWidth}x${actualHeight}; expected ${Width}x${Height}." }
    if ($bytes[25] -ne $ColorType) { throw "$RelativePath has PNG color type $($bytes[25]); expected $ColorType (RGB=2, RGBA=6)." }
    $format = if ($ColorType -eq 6) { 'RGBA' } else { 'RGB' }
    $sizeNote = if ($null -ne $MaxBytes) { ", $($bytes.Length) bytes" } else { '' }
    Write-Host "OK: $RelativePath (${actualWidth}x${actualHeight}, $format$sizeNote)"
}

$listingPath = Join-Path $repoRoot 'play/listing.md'
$listing = Read-StrictUtf8 $listingPath
$titleMatch = [regex]::Match($listing, '(?m)^#\s+(.+?)\s*$')
$shortMatch = [regex]::Match($listing, '(?ms)^## Short description\s*\r?\n(.*?)(?=^##\s|\z)')
$fullMatch = [regex]::Match($listing, '(?ms)^## Full description\s*\r?\n(.*?)(?=^##\s|\z)')
if (!$titleMatch.Success) { throw 'play/listing.md is missing its # title.' }
if (!$shortMatch.Success) { throw 'play/listing.md is missing ## Short description.' }
if (!$fullMatch.Success) { throw 'play/listing.md is missing ## Full description.' }
Assert-Length 'Listing title' $titleMatch.Groups[1].Value 30
Assert-Length 'Short description' $shortMatch.Groups[1].Value 80
Assert-Length 'Full description' $fullMatch.Groups[1].Value 4000
if ($listing -notmatch '(?i)\bindependent\b' -or $listing -notmatch '(?i)(does not|not) represent(?:s)? Bromley Council') {
    throw 'Listing must identify the app as independent and state that it does not represent Bromley Council.'
}
if ($listing -notmatch '(?i)https?://(?:[\w-]+\.)*bromley\.gov\.uk\b|https?://recyclingservices\.bromley\.gov\.uk\b') {
    throw 'Listing must include an official Bromley Council collection source URL.'
}
Write-Host 'OK: council source and independence statements'

$notesPath = Join-Path $repoRoot 'play/release-notes.txt'
$notes = Read-StrictUtf8 $notesPath
$notesMatch = [regex]::Match($notes, '(?s)^\s*<en-GB>\s*(.*?)\s*</en-GB>\s*$')
if (!$notesMatch.Success) { throw 'play/release-notes.txt must contain one complete <en-GB>...</en-GB> block.' }
Assert-Length 'Release notes (en-GB)' $notesMatch.Groups[1].Value 500

Assert-Png 'play/artwork/icon.png' 512 512 6 1MB
Assert-Png 'play/artwork/feature.png' 1024 500 2
$phoneFiles = @(Get-ChildItem -LiteralPath (Join-Path $repoRoot 'play/artwork') -Filter 'phone-*.png' -File)
if ($phoneFiles.Count -lt 2) { throw "Expected at least 2 phone-*.png screenshots; found $($phoneFiles.Count)." }
foreach ($file in $phoneFiles) { Assert-Png (Join-Path 'play/artwork' $file.Name) 1080 1920 2 }
Write-Host "Play listing and assets validated ($($phoneFiles.Count) phone screenshots)."
