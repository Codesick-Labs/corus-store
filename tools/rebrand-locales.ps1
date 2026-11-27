$root = Join-Path $PSScriptRoot '..\app\src\main\res'

$pairs = @(
    @{ From = 'Aurora Store'; To = 'Corus Store' },
    @{ From = 'Aurora Services'; To = 'Corus Services' },
    @{ From = 'Aurora Support'; To = 'Corus Support' },
    @{ From = 'Aurora OSS'; To = 'Corus project' },
    @{ From = 'Google Play Services'; To = 'device services' },
    @{ From = 'Google Play Store'; To = 'app catalog' },
    @{ From = 'Google Play'; To = 'catalog' },
    @{ From = 'Play Store'; To = 'catalog' },
    @{ From = 'Google account'; To = 'catalog account' },
    @{ From = 'Google'; To = 'catalog' }
)

$files = Get-ChildItem -LiteralPath $root -Directory -Filter 'values-*' |
    ForEach-Object { Join-Path $_.FullName 'strings.xml' } |
    Where-Object { Test-Path -LiteralPath $_ }

foreach ($file in $files) {
    $changed = $false
    $lines = Get-Content -LiteralPath $file -Encoding UTF8
    for ($i = 0; $i -lt $lines.Count; $i++) {
        if ($lines[$i] -notmatch '<string ') { continue }
        $line = $lines[$i]
        foreach ($pair in $pairs) {
            if ($line.Contains($pair.From)) {
                $line = $line.Replace($pair.From, $pair.To)
                $changed = $true
            }
        }
        $lines[$i] = $line
    }
    if ($changed) {
        Set-Content -LiteralPath $file -Value $lines -Encoding UTF8
    }
}

Write-Output 'Localized user-facing strings rebranded.'
