#Requires -Version 7.4
<#
.SYNOPSIS
Genera los iconos y logos de las tres aplicaciones a partir de scripts/logo/logo.jpeg.
.DESCRIPTION
Uso, desde la raíz del repositorio, solo si cambia el logo: pwsh scripts/logo/convertir.ps1
No instala nada: usa System.Drawing. El recorte está pensado para el logo actual, de 2048 x 2048 píxeles.
La silueta de los iconos temáticos de Android, ic_launcher_monochrome.xml, está dibujada a mano.
#>

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$Root = (Resolve-Path "$PSScriptRoot/../..").Path
# Closer to the key than the whole image, and even more in the small icons: its body could not be seen otherwise.
$KeyArea = [Drawing.Rectangle]::new(1024 - 740, 1018 - 740, 1480, 1480)
$SmallKeyArea = [Drawing.Rectangle]::new(1040 - 600, 1128 - 600, 1200, 1200)
$MaxSmallSize = 24

function Get-Scaled([Drawing.Rectangle] $Area, [int] $Size) {
    $image = [Drawing.Bitmap]::new($Size, $Size)
    $graphics = [Drawing.Graphics]::FromImage($image)
    $attributes = [Drawing.Imaging.ImageAttributes]::new()
    try {
        $graphics.InterpolationMode = 'HighQualityBicubic'
        $graphics.PixelOffsetMode = 'HighQuality'
        # Without it, the borders mix with what is outside of the image, which is transparent.
        $attributes.SetWrapMode('TileFlipXY')
        $graphics.DrawImage($Original, [Drawing.Rectangle]::new(0, 0, $Size, $Size), $Area.X, $Area.Y, $Area.Width, $Area.Height, 'Pixel', $attributes)
    }
    finally { $attributes.Dispose(); $graphics.Dispose() }
    return $image
}

function Get-PngBytes([Drawing.Image] $Image) {
    $stream = [IO.MemoryStream]::new()
    $Image.Save($stream, [Drawing.Imaging.ImageFormat]::Png)
    return , $stream.ToArray()
}

function Save-File([string] $Path, [byte[]] $Content) {
    $place = Join-Path $Root $Path
    $null = New-Item -ItemType Directory -Force (Split-Path $place)
    [IO.File]::WriteAllBytes($place, $Content)
    Write-Host ('{0} ({1:0} KB)' -f $Path, ($Content.Length / 1KB))
}

function Save-Logo([string] $Path, [int] $Size) {
    $image = Get-Scaled $KeyArea $Size
    try { Save-File $Path (Get-PngBytes $image) } finally { $image.Dispose() }
}

# An ICO is a list of sizes and places, followed by one PNG per size.
function Save-Icon([string] $Path, [int[]] $Sizes) {
    $pictures = foreach ($size in $Sizes) {
        $image = Get-Scaled ($size -le $MaxSmallSize ? $SmallKeyArea : $KeyArea) $size
        try { @{ Size = $size; Bytes = Get-PngBytes $image } } finally { $image.Dispose() }
    }
    $stream = [IO.MemoryStream]::new()
    $writer = [IO.BinaryWriter]::new($stream)
    0, 1, $Sizes.Count | ForEach-Object { $writer.Write([uint16]$_) }
    $position = 6 + 16 * $Sizes.Count
    foreach ($picture in $pictures) {
        # 0 means 256.
        $side = [byte]($picture.Size % 256)
        $side, $side, [byte]0, [byte]0 | ForEach-Object { $writer.Write([byte]$_) }
        1, 32 | ForEach-Object { $writer.Write([uint16]$_) }
        $picture.Bytes.Length, $position | ForEach-Object { $writer.Write([uint32]$_) }
        $position += $picture.Bytes.Length
    }
    $pictures | ForEach-Object { $writer.Write([byte[]]$_.Bytes) }
    $writer.Flush()
    Save-File $Path $stream.ToArray()
}

# The whole image at 85 %, centered. Its borders go on as in a mirror, so no cut of the phone reaches the key.
function Save-AndroidForeground([string] $Path, [int] $Size) {
    $inner = [int]($Size * 0.85)
    $margin = ($Size - $inner) / 2
    $scaled = Get-Scaled ([Drawing.Rectangle]::new(0, 0, $Original.Width, $Original.Height)) $inner
    $image = [Drawing.Bitmap]::new($Size, $Size)
    $graphics = [Drawing.Graphics]::FromImage($image)
    $brush = [Drawing.TextureBrush]::new($scaled, [Drawing.Drawing2D.WrapMode]::TileFlipXY)
    try {
        $brush.TranslateTransform([int]$margin, [int]$margin)
        $graphics.FillRectangle($brush, 0, 0, $Size, $Size)
        Save-File $Path (Get-PngBytes $image)
    }
    finally { $brush.Dispose(); $graphics.Dispose(); $image.Dispose(); $scaled.Dispose() }
}

$Original = [Drawing.Bitmap]::new((Join-Path $PSScriptRoot 'logo.jpeg'))
try {
    if ($Original.Width -ne 2048 -or $Original.Height -ne 2048) { throw "El logo mide $($Original.Width) x $($Original.Height): revisa el recorte de este script" }
    Save-Icon 'WhiteLightPassDesktop/App/Assets/AppIcon.ico' 16, 20, 24, 32, 40, 48, 64, 256
    Save-Logo 'WhiteLightPassDesktop/App/Assets/Logo.png' 256
    Save-AndroidForeground 'WhiteLightPassMobile/app/src/main/res/drawable-nodpi/ic_launcher_foreground.png' 432
    Save-Logo 'WhiteLightPassMobile/app/src/main/res/drawable-nodpi/logo.png' 384
    Save-Icon 'WhiteLightPassWeb/public/favicon.ico' 16, 32, 48
    Save-Logo 'WhiteLightPassWeb/public/logo.png' 256
}
finally { $Original.Dispose() }
