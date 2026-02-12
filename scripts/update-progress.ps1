#!/usr/bin/env powershell
# Enhanced Progress Bar Updater for Backend Scaffolding Checklist
# Usage: .\update-progress.ps1

$checklistPath = Join-Path (Split-Path $PSScriptRoot -Parent) "docs" "checklist.md"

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

# Build progress section with modern HTML/CSS
$progressSection = @"
## 📊 Implementation Progress

<div style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); padding: 30px; border-radius: 15px; box-shadow: 0 10px 30px rgba(0,0,0,0.3); margin: 20px 0;">
  <div style="text-align: center; color: white; margin-bottom: 20px;">
    <h2 style="margin: 0; font-size: 2.5em; text-shadow: 2px 2px 4px rgba(0,0,0,0.3);">$statusEmoji $percentage%</h2>
    <p style="margin: 10px 0 0 0; font-size: 1.2em; opacity: 0.9;">$statusMessage</p>
    <p style="margin: 5px 0 0 0; font-size: 0.9em; opacity: 0.8;"><strong>$completedTasks</strong> of <strong>$totalTasks</strong> tasks completed</p>
  </div>
  
  <div style="background: rgba(255,255,255,0.2); border-radius: 50px; padding: 6px; backdrop-filter: blur(10px);">
    <div style="background: linear-gradient(90deg, #ff6b6b 0%, #feca57 25%, #48dbfb 50%, #1dd1a1 75%, #10ac84 100%); height: 30px; border-radius: 50px; width: $percentage%; box-shadow: 0 5px 15px rgba(0,0,0,0.3); transition: width 0.5s ease-in-out;"></div>
  </div>
  
  <div style="margin-top: 20px; display: flex; justify-content: space-between; color: white; font-size: 0.85em; opacity: 0.9;">
    <span>🔴 0-25% Foundation</span>
    <span>🟡 25-50% Core Build</span>
    <span>🔵 50-75% Integration</span>
    <span>🟢 75-100% Polish</span>
  </div>
</div>

<details>
<summary><b>📈 Detailed Progress Breakdown</b></summary>

| Metric | Value | Status |
|--------|-------|--------|
| **Total Tasks** | $totalTasks | 📋 Complete Roadmap |
| **Completed** | $completedTasks | ✅ Finished |
| **Remaining** | $incompleteTasks | 🔄 To Do |
| **TIER 1 (Certainties)** | ~250 | 🎯 Can Do NOW |
| **TIER 2 (ADR Decisions)** | ~20 | 📋 Document Options |
| **TIER 3 (Post-Req)** | ~900 | ⏳  |
| **Progress** | $percentage% | $statusEmoji $statusMessage |

</details>

**Last Updated:** $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')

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
