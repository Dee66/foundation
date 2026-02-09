#!/usr/bin/env powershell
# Enhanced Progress Bar Updater for Backend Scaffolding Checklist
# Usage: .\update-progress.ps1

$checklistPath = "$PSScriptRoot\checklist.md"

if (-not (Test-Path $checklistPath)) {
    Write-Error "Checklist file not found: $checklistPath"
    exit 1
}

# Read the checklist
$content = Get-Content $checklistPath -Raw

# Count tasks
$totalTasks = ([regex]::Matches($content, '(?m)^- \[[ x]\]')).Count
$completedTasks = ([regex]::Matches($content, '(?m)^- \[x\]')).Count
$incompleteTasks = $totalTasks - $completedTasks

if ($totalTasks -eq 0) {
    Write-Error "No tasks found in checklist"
    exit 1
}

# Calculate percentage
$percentage = [math]::Round(($completedTasks / $totalTasks) * 100, 1)

# Generate WIDE progress bar (100 characters)
$barWidth = 100
$filledWidth = [math]::Floor(($percentage / 100) * $barWidth)
$emptyWidth = $barWidth - $filledWidth

# Color-coded blocks based on progress
$progressColor = if ($percentage -ge 75) { "🟩" }
                 elseif ($percentage -ge 50) { "🟦" }
                 elseif ($percentage -ge 25) { "🟨" }
                 else { "🟧" }

$filled = $progressColor * $filledWidth
$empty = "⬜" * $emptyWidth
$progressBar = "$filled$empty"

# Determine status emoji and message
$statusEmoji = if ($percentage -eq 100) { "🎉" } 
               elseif ($percentage -ge 75) { "🚀" }
               elseif ($percentage -ge 50) { "💪" }
               elseif ($percentage -ge 25) { "🔨" }
               else { "🌱" }

$statusMessage = if ($percentage -eq 100) { "Complete!" } 
                 elseif ($percentage -ge 75) { "Almost There!" }
                 elseif ($percentage -ge 50) { "Halfway Done!" }
                 elseif ($percentage -ge 25) { "Good Progress!" }
                 else { "Getting Started!" }

# Build progress section with enhanced visuals
$progressSection = @"
## 📊 Implementation Progress

### $statusEmoji **$percentage%** - $statusMessage
**$completedTasks** of **$totalTasks** tasks completed

``````
$progressBar
``````

<details>
<summary><b>📈 Progress Breakdown</b></summary>

| Metric | Value | Status |
|--------|-------|--------|
| **Total Tasks** | $totalTasks | 📋 |
| **Completed** | $completedTasks | ✅ |
| **Remaining** | $incompleteTasks | 🔄 |
| **Progress** | $percentage% | $statusEmoji |

</details>

**Last Updated:** $(Get-Date -Format "yyyy-MM-dd HH:mm:ss")

---

"@

# Find where to insert/update progress section
if ($content -match '(?s)## 📊 Implementation Progress.*?(?=## |\z)') {
    # Update existing progress section
    $content = $content -replace '(?s)## 📊 Implementation Progress.*?(?=## |\z)', $progressSection
    Write-Host "`n✓ Updated progress bar: $percentage% ($completedTasks/$totalTasks)" -ForegroundColor Green
} else {
    # Insert new progress section after title
    if ($content -match '(?s)(# Backend Scaffolding Implementation Checklist\n\n)') {
        $content = $content -replace '(?s)(# Backend Scaffolding Implementation Checklist\n\n)', "`$1$progressSection"
        Write-Host "`n✓ Inserted progress bar: $percentage% ($completedTasks/$totalTasks)" -ForegroundColor Green
    } else {
        Write-Error "Could not find insertion point for progress bar"
        exit 1
    }
}

# Write updated content back
$content | Set-Content $checklistPath -NoNewline -Encoding UTF8

Write-Host ""
Write-Host "═══════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host "           PROGRESS SUMMARY" -ForegroundColor Cyan
Write-Host "═══════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host "  📋 Total Tasks:     " -NoNewline; Write-Host "$totalTasks" -ForegroundColor White
Write-Host "  ✅ Completed:       " -NoNewline; Write-Host "$completedTasks" -ForegroundColor Green
Write-Host "  🔄 Remaining:       " -NoNewline; Write-Host "$incompleteTasks" -ForegroundColor Yellow
Write-Host "  📈 Percentage:      " -NoNewline; Write-Host "$percentage%" -ForegroundColor Cyan
Write-Host "═══════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host ""
Write-Host "  🎯 Next Milestone: " -NoNewline
$nextMilestone = if ($percentage -lt 25) { "25% (Foundation)" }
                 elseif ($percentage -lt 50) { "50% (Core Infrastructure)" }
                 elseif ($percentage -lt 75) { "75% (Advanced Features)" }
                 elseif ($percentage -lt 100) { "100% (Production Ready)" }
                 else { "All milestones achieved! 🎉" }
Write-Host $nextMilestone -ForegroundColor Magenta
Write-Host ""
