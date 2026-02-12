import re

# Read the file
with open('docs/checklist.md', 'r', encoding='utf-8') as f:
    content = f.read()

# Remove problematic UTF-8 sequences
replacements = {
    'ðŸ—ºï¸': '',
    'ðŸŽ¯': '',
    'âœ…': '',
    'ðŸ"‹': '',
    'ðŸ"´': '',
    'ðŸ"…': '',
    'âšª': '-',
    'â†'': '→',
    'â³': '',
    'â"': '',
    '🟡': '',
    '🟢': '',
    '🔴': '',
}

for old, new in replacements.items():
    content = content.replace(old, new)

# Write back
with open('docs/checklist.md', 'w', encoding='utf-8') as f:
    f.write(content)

print("Encoding fixes applied successfully")
print(f"Total file lines: {len(content.splitlines())}")
