#!/usr/bin/env bash
# Enhanced Progress Bar Updater for Backend Scaffolding Checklist
# Usage: ./update-progress.sh

CHECKLIST_PATH="$(dirname "$0")/checklist.md"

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

# Build progress section
PROGRESS_SECTION="## 📊 Implementation Progress

### $STATUS_EMOJI **$PERCENTAGE%** - $STATUS_MESSAGE
**$COMPLETED_TASKS** of **$TOTAL_TASKS** tasks completed

\`\`\`
$PROGRESS_BAR
\`\`\`

<details>
<summary><b>📈 Progress Breakdown</b></summary>

| Metric | Value | Status |
|--------|-------|--------|
| **Total Tasks** | $TOTAL_TASKS | 📋 |
| **Completed** | $COMPLETED_TASKS | ✅ |
| **Remaining** | $INCOMPLETE_TASKS | 🔄 |
| **Progress** | $PERCENTAGE% | $STATUS_EMOJI |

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
