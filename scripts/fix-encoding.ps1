$filePath = "C:\workspace\Acmebank\docs\checklist.md"
$content = Get-Content $filePath -Raw -Encoding UTF8

# Fix emoji encoding issues
$content = $content -replace 'ðŸ—ºï¸', ''
$content = $content -replace 'ðŸŽ¯', ''
$content = $content -replace '�', ''
$content = $content -replace 'âœ…', ''
$content = $content -replace 'ðŸ"‹', ''
$content = $content -replace 'ðŸ"´', ''
$content = $content -replace 'ðŸ"…', ''

# Fix bullet characters
$content = $content -replace 'âšª', '-'
$content = $content -replace 'â†'', '→'
$content = $content -replace 'â³', ''
$content = $content -replace 'â"', ''

# Save with UTF-8 encoding
$content | Set-Content $filePath -Encoding UTF8 -NoNewline

Write-Host "Encoding fixes applied successfully"
