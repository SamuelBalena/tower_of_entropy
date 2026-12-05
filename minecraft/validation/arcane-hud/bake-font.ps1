$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.Drawing
$repo=(Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$assets=Join-Path $repo 'src/main/resources/assets/towerofentropy'
$fontPath=Join-Path $assets 'font/cormorant.ttf'
$atlasPath=Join-Path $assets 'textures/gui/reference/arcane_glyphs.png'
$fontCollection=[Drawing.Text.PrivateFontCollection]::new()
$fontCollection.AddFontFile($fontPath)
$face=$fontCollection.Families[0]
$font=[Drawing.Font]::new($face,25,[Drawing.FontStyle]::Bold,[Drawing.GraphicsUnit]::Pixel)
$letters=([char[]](33..126)) + [char[]]@(193,192,194,195,196,199,201,202,205,211,212,213,214,218,220,225,224,226,227,228,231,233,234,237,243,244,245,246,250,252,186,170,8211,215)
$columns=16
$rows=[int][Math]::Ceiling($letters.Count/$columns)
$canvas=[Drawing.Bitmap]::new($columns*32,$rows*32,[Drawing.Imaging.PixelFormat]::Format32bppArgb)


$format=[Drawing.StringFormat]::GenericTypographic
try {
 for($i=0;$i -lt $letters.Count;$i++){
  $x=32*($i%$columns)
  $y=32*[Math]::Floor($i/$columns)
  $glyph=[Drawing.Bitmap]::new(32,32,[Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $pen=[Drawing.Graphics]::FromImage($glyph)
  try {
   $pen.TextRenderingHint=[Drawing.Text.TextRenderingHint]::AntiAliasGridFit
   $pen.DrawString([string]$letters[$i],$font,[Drawing.Brushes]::White,[single]2,[single]0,$format)
   $left=32
   for($gx=0;$gx -lt 32 -and $left -eq 32;$gx++){
    for($gy=0;$gy -lt 32;$gy++){ if($glyph.GetPixel($gx,$gy).A -ge 12){$left=$gx;break} }
   }
   if($left -lt 32){
    for($gx=$left;$gx -lt 32;$gx++){
     for($gy=0;$gy -lt 32;$gy++){
      $color=$glyph.GetPixel($gx,$gy)
      if($color.A -ge 12){$canvas.SetPixel($x+$gx-$left,$y+$gy,$color)}
     }
    }
   }
  } finally { $pen.Dispose(); $glyph.Dispose() }
 }
 $canvas.Save($atlasPath,[Drawing.Imaging.ImageFormat]::Png)
 & java (Join-Path $PSScriptRoot 'BakeLiningDigits.java') $fontPath $atlasPath
 if ($LASTEXITCODE -ne 0) { throw 'Could not bake the lining digits.' }
 $grid=for($row=0;$row -lt $rows;$row++){
  $line=for($column=0;$column -lt $columns;$column++){
   $i=$row*$columns+$column
   if($i -lt $letters.Count){$letters[$i]}else{[char]0}
  }
  -join $line
 }
 $manifest=@{providers=@(
  @{type='space';advances=@{' '=3.0}},
  @{type='bitmap';file='towerofentropy:gui/reference/arcane_glyphs.png';height=11;ascent=9;chars=@($grid)},
  @{type='ttf';file='towerofentropy:cormorant.ttf';size=10;oversample=3;shift=@(0,0);skip=''}
 )} | ConvertTo-Json -Depth 8
 [IO.File]::WriteAllText((Join-Path $assets 'font/arcane.json'),$manifest+"`n")
} finally {

 $canvas.Dispose()
 $font.Dispose()
 $fontCollection.Dispose()
}
