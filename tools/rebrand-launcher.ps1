Add-Type -AssemblyName System.Drawing

$root = Join-Path $PSScriptRoot '..\app\src\main\res'
$densities = @(
    @{ Name = 'mdpi'; Size = 48 },
    @{ Name = 'hdpi'; Size = 72 },
    @{ Name = 'xhdpi'; Size = 96 },
    @{ Name = 'xxhdpi'; Size = 144 },
    @{ Name = 'xxxhdpi'; Size = 192 }
)

foreach ($density in $densities) {
    $dir = Join-Path $root ('mipmap-' + $density.Name)
    $size = [int]$density.Size
    $background = [System.Drawing.Color]::FromArgb(255, 26, 115, 232)
    $foreground = [System.Drawing.Color]::White

    foreach ($round in @($false, $true)) {
        $bitmap = [System.Drawing.Bitmap]::new($size, $size)
        $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
        $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
        $graphics.Clear([System.Drawing.Color]::FromArgb(0, 0, 0, 0))

        $brush = [System.Drawing.SolidBrush]::new($background)
        if ($round) {
            $graphics.FillEllipse($brush, 0, 0, $size - 1, $size - 1)
        } else {
            $graphics.FillRectangle($brush, 0, 0, $size, $size)
        }
        $brush.Dispose()

        $fontSize = [single]($size * 0.58)
        $font = [System.Drawing.Font]::new('Arial', $fontSize, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
        $textBrush = [System.Drawing.SolidBrush]::new($foreground)
        $format = [System.Drawing.StringFormat]::new()
        $format.Alignment = [System.Drawing.StringAlignment]::Center
        $format.LineAlignment = [System.Drawing.StringAlignment]::Center
        $rect = [System.Drawing.RectangleF]::new(0, 0, $size, $size)
        $graphics.DrawString('C', $font, $textBrush, $rect, $format)

        $fileName = if ($round) { 'ic_launcher_round.png' } else { 'ic_launcher.png' }
        $bitmap.Save((Join-Path $dir $fileName), [System.Drawing.Imaging.ImageFormat]::Png)

        $format.Dispose()
        $textBrush.Dispose()
        $font.Dispose()
        $graphics.Dispose()
        $bitmap.Dispose()
    }
}

Write-Output 'Corus launcher PNG assets regenerated.'
