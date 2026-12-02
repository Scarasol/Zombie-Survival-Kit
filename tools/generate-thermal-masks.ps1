param([Parameter(Mandatory)][string]$ClientJar, [string[]]$Sprites)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$dest = Join-Path $PSScriptRoot '../src/main/resources/assets/zombiekit/textures/block/thermal/minecraft/block'
$null = New-Item -ItemType Directory -Path $dest -Force
# Explicit hot texels on the mixed materials. All other palette entries are cold.
$palette = @{
    campfire_log_lit = '974D2D C96C03 DFA21B EFCD56 F9EBAB'
    soul_campfire_log_lit = '0D696B 149194 25A7AC 5BE3E8 7CF2F5 D4FEFF'
    torch = 'FF8F00 FFD800 FFFF97 FFFFFF'
    redstone_torch = 'AF0000 FD0000 FF8F00 FFD800 FFFF97 FFFFFF'
    soul_torch = '01A7AC 32E8EE 7BFAFE FFFFFF'
    lantern = 'BA5C1C BD5F1F C36322 EC8144 ED8144 EF8447 F09149 F3C059 F6C562 F9C966 F8F87F FDFD8B FFFFD5'
    soul_lantern = '03969A 2AC9CF 23C0C6 6DEDF1 74F1F5 7AF5F8 F4FAFF C4FDFF FFFBFB D9FAFB FFFFFF'
}
$flames = 'fire_0','fire_1','soul_fire_0','soul_fire_1','campfire_fire','soul_campfire_fire'
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $ClientJar).Path)
try {
    foreach ($name in @($palette.Keys) + $flames) {
        if ($Sprites -and $name -notin $Sprites) { continue }
        $path = "assets/minecraft/textures/block/$name.png"
        $stream = $zip.GetEntry($path).Open()
        $image = [Drawing.Bitmap]::new($stream)
        $mask = [Drawing.Bitmap]::new($image.Width, $image.Height)
        try {
            $allHot = $name -in $flames
            $colors = $palette[$name] -split ' '
            for ($y = 0; $y -lt $image.Height; $y++) {
                for ($x = 0; $x -lt $image.Width; $x++) {
                    $pixel = $image.GetPixel($x, $y)
                    $rgb = '{0:X2}{1:X2}{2:X2}' -f $pixel.R,$pixel.G,$pixel.B
                    if ($pixel.A -eq 0 -or (!$allHot -and $rgb -notin $colors)) { continue }
                    $luma = (0.299 * $pixel.R + 0.587 * $pixel.G + 0.114 * $pixel.B) / 255
                    $value = if ($allHot) { [int](125 + 130 * $luma) } else { [int](55 + 200 * $luma) }
                    $mask.SetPixel($x, $y, [Drawing.Color]::FromArgb($pixel.A, $value, $value, $value))
                }
            }
            $mask.Save((Join-Path $dest "$name.png"), [Drawing.Imaging.ImageFormat]::Png)
            $meta = $zip.GetEntry("$path.mcmeta")
            if ($meta) {
                [IO.Compression.ZipFileExtensions]::ExtractToFile($meta, (Join-Path $dest "$name.png.mcmeta"), $true)
            }
        } finally {
            $mask.Dispose()
            $image.Dispose()
            $stream.Dispose()
        }
    }
} finally {
    $zip.Dispose()
}
