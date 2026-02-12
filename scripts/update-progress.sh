#!/usr/bin/env bash
# Enhanced Progress Bar Updater for Backend Scaffolding Checklist
# Usage: ./update-progress.sh

CHECKLIST_PATH="$(dirname "$(dirname "$0")")/docs/checklist.md"

if [ ! -f "$CHECKLIST_PATH" ]; then
    echo "❌ Checklist file not found: $CHECKLIST_PATH"
    exit 1
fi

# Count tasks
TOTAL_TASKS=$(grep -c '^- \[[ x]\]' "$CHECKLIST_PATH")
COMPLETED_TASKS=$(grep -c '^- \[x\]' "$CHECKLIST_PATH")
INCOMPLETE_TASKS=$((TOTAL_TASKS - COMPLETED_TASKS))

if [ $TOTAL_TASKS -eq 0 ]; then
    echo "❌ No tasks found in checklist"
    exit 1
fi

# Calculate percentage
PERCENTAGE=$(awk "BEGIN {printf \"%.1f\", ($COMPLETED_TASKS / $TOTAL_TASKS) * 100}")

# Generate WIDE progress bar (100 characters)
BAR_WIDTH=100
FILLED_WIDTH=$(awk "BEGIN {printf \"%.0f\", ($PERCENTAGE / 100) * $BAR_WIDTH}")
EMPTY_WIDTH=$((BAR_WIDTH - FILLED_WIDTH))

# Color-coded blocks based on progress
if awk "BEGIN {exit !($PERCENTAGE >= 75)}"; then
    PROGRESS_COLOR="🟩"
elif awk "BEGIN {exit !($PERCENTAGE >= 50)}"; then
    PROGRESS_COLOR="🟦"
elif awk "BEGIN {exit !($PERCENTAGE >= 25)}"; then
    PROGRESS_COLOR="🟨"
else
    PROGRESS_COLOR="🟧"
fi

FILLED=$(printf "$PROGRESS_COLOR%.0s" $(seq 1 $FILLED_WIDTH))
EMPTY=$(printf "⬜%.0s" $(seq 1 $EMPTY_WIDTH))
PROGRESS_BAR="$FILLED$EMPTY"

# Determine status emoji and message
if awk "BEGIN {exit !($PERCENTAGE == 100)}"; then
    STATUS_EMOJI="🎉"
    STATUS_MESSAGE="Complete!"
elif awk "BEGIN {exit !($PERCENTAGE >= 75)}"; then
    STATUS_EMOJI="🚀"
    STATUS_MESSAGE="Almost There!"
elif awk "BEGIN {exit !($PERCENTAGE >= 50)}"; then
    STATUS_EMOJI="💪"
    STATUS_MESSAGE="Halfway Done!"
elif awk "BEGIN {exit !($PERCENTAGE >= 25)}"; then
    STATUS_EMOJI="🔨"
    STATUS_MESSAGE="Good Progress!"
else
    STATUS_EMOJI="🌱"
    STATUS_MESSAGE="Getting Started!"
fi

# Build progress section with modern HTML/CSS
PROGRESS_SECTION="## 📊 Implementation Progress

<div style=\"background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); padding: 30px; border-radius: 15px; box-shadow: 0 10px 30px rgba(0,0,0,0.3); margin: 20px 0;\">
  <div style=\"text-align: center; color: white; margin-bottom: 20px;\">
    <h2 style=\"margin: 0; font-size: 2.5em; text-shadow: 2px 2px 4px rgba(0,0,0,0.3);\">$STATUS_EMOJI $PERCENTAGE%</h2>
    <p style=\"margin: 10px 0 0 0; font-size: 1.2em; opacity: 0.9;\">$STATUS_MESSAGE</p>
    <p style=\"margin: 5px 0 0 0; font-size: 0.9em; opacity: 0.8;\"><strong>$COMPLETED_TASKS</strong> of <strong>$TOTAL_TASKS</strong> tasks completed</p>
  </div>
  
  <div style=\"background: rgba(255,255,255,0.2); border-radius: 50px; padding: 6px; backdrop-filter: blur(10px);\">
    <div style=\"background: linear-gradient(90deg, #ff6b6b 0%, #feca57 25%, #48dbfb 50%, #1dd1a1 75%, #10ac84 100%); height: 30px; border-radius: 50px; width: $PERCENTAGE%; box-shadow: 0 5px 15px rgba(0,0,0,0.3); transition: width 0.5s ease-in-out;\"></div>
  </div>
  
  <div style=\"margin-top: 20px; display: flex; justify-content: space-between; color: white; font-size: 0.85em; opacity: 0.9;\">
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
| **Total Tasks** | $TOTAL_TASKS | 📋 Complete Roadmap |
| **Completed** | $COMPLETED_TASKS | ✅ Finished |
| **Remaining** | $INCOMPLETE_TASKS | 🔄 To Do |
| **TIER 1 (Certainties)** | ~250 | 🎯 Can Do NOW |
| **TIER 2 (ADR Decisions)** | ~20 | 📋 Document Options |
| **TIER 3 (Post-Req)** | ~900 | ⏳ |
| **Progress** | $PERCENTAGE% | $STATUS_EMOJI $STATUS_MESSAGE |

</details>

**Last Updated:** $(date '+%Y-%m-%d %H:%M:%S')

---

"

# Update checklist
if grep -q "## 📊 Implementation Progress" "$CHECKLIST_PATH"; then
    # Update existing section
    awk -v section="$PROGRESS_SECTION" '
        BEGIN { in_progress=0; printed=0 }
        /## 📊 Implementation Progress/ { 
            if (!printed) {
                print section
                printed=1
            }
            in_progress=1
            next
        }
        /^## [^📊]/ { in_progress=0 }
        !in_progress { print }
    ' "$CHECKLIST_PATH" > "${CHECKLIST_PATH}.tmp" && mv "${CHECKLIST_PATH}.tmp" "$CHECKLIST_PATH"
    echo -e "\n✅ Updated progress bar: $PERCENTAGE% ($COMPLETED_TASKS/$TOTAL_TASKS)"
else
    # Insert after title
    awk -v section="$PROGRESS_SECTION" '
        /# Backend Scaffolding Implementation Checklist/ {
            print
            getline
            print
            print section
            next
        }
        { print }
    ' "$CHECKLIST_PATH" > "${CHECKLIST_PATH}.tmp" && mv "${CHECKLIST_PATH}.tmp" "$CHECKLIST_PATH"
    echo -e "\n✅ Inserted progress bar: $PERCENTAGE% ($COMPLETED_TASKS/$TOTAL_TASKS)"
fi

echo ""
echo "═══════════════════════════════════════════════"
echo "           PROGRESS SUMMARY"
echo "═══════════════════════════════════════════════"
echo "  📋 Total Tasks:     $TOTAL_TASKS"
echo "  ✅ Completed:       $COMPLETED_TASKS"
echo "  🔄 Remaining:       $INCOMPLETE_TASKS"
echo "  📈 Percentage:      $PERCENTAGE%"
echo "═══════════════════════════════════════════════"
echo ""
echo -n "  🎯 Next Milestone: "
if awk "BEGIN {exit !($PERCENTAGE < 25)}"; then
    echo "25% (Foundation)"
elif awk "BEGIN {exit !($PERCENTAGE < 50)}"; then
    echo "50% (Core Infrastructure)"
elif awk "BEGIN {exit !($PERCENTAGE < 75)}"; then
    echo "75% (Advanced Features)"
elif awk "BEGIN {exit !($PERCENTAGE < 100)}"; then
    echo "100% (Production Ready)"
else
    echo "All milestones achieved! 🎉"
fi
echo ""
