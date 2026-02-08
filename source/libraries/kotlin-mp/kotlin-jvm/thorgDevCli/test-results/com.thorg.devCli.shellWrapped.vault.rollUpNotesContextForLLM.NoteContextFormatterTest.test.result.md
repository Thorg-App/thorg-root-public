---
spec: "com.thorg.devCli.shellWrapped.vault.rollUpNotesContextForLLM.NoteContextFormatterTest"
status: PASSED
total: 16
passed: 16
failed: 0
skipped: 0
---

- NoteContextFormatter
  - formatAll
    - [PASS] SHOULD filter out notes with empty content
    - [PASS] SHOULD filter out notes with only newlines
    - [PASS] SHOULD filter out notes with whitespace-only content
    - [PASS] SHOULD filter out stub notes
    - [PASS] SHOULD format multiple notes with proper structure
    - [PASS] SHOULD handle empty notes list
    - [PASS] SHOULD handle notes with hierarchical names
    - [PASS] SHOULD include header with description
    - [PASS] SHOULD include notes with content that appears after filtering
    - [PASS] SHOULD sort notes alphabetically case-insensitive
  - formatSingle
    - [PASS] SHOULD format note with XML structure
    - [PASS] SHOULD indent each line of content with a tab
    - [PASS] SHOULD indent empty string as a tab
    - [PASS] SHOULD indent single line content
    - [PASS] SHOULD pass through special characters in name and title without escaping
    - [PASS] SHOULD preserve content as-is without any modification except indentation
