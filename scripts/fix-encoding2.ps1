$filePath = "C:\workspace\Acmebank\docs\checklist.md"
$content = Get-Content $filePath -Raw -Encoding UTF8

# Remove common garbled UTF-8 sequences
$patterns = @(
    'ðŸ[^M ]+',  # Emoji sequences starting with ð
    'âœ[^M ]+',  # Check/cross sequences
    'â†[^M ]+',  # Arrow sequences
    'â³[^M ]+',  # Time sequences
    'â"[^M ]+',  # Question sequences
    'âšª'        # Specific characters
)

foreach ($pattern in $patterns) {
    $content = $content -replace $pattern, ''
}

# Save with UTF-8 encoding
$content | Set-Content $filePath -Encoding UTF8 -NoNewline

Write-Host "Encoding fixes applied"
