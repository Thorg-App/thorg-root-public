---
spec: "com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish.DocNoteIdParserTest"
status: PASSED
total: 13
passed: 13
failed: 0
skipped: 0
---

- getThorgDocNoteIds
  - [PASS] SHOULD return all note IDs from ThorgDocNoteId enum
  - [PASS] SHOULD return unique note IDs (no duplicates)
- parseAllDocNoteIds
  - [PASS] SHOULD include URL-scanned IDs in results
  - [PASS] SHOULD parse both files and combine results
- parseDocNoteIdTypeScript
  - [PASS] SHOULD extract note IDs from DocNoteIds object and DocNoteId enum
  - [PASS] SHOULD handle duplicate IDs across DocNoteIds and DocNoteId enum
  - [PASS] SHOULD throw exception when file does not exist
- parseDocNoteIdsFromUrls
  - [PASS] SHOULD deduplicate note IDs from multiple occurrences
  - [PASS] SHOULD exclude build directories
  - [PASS] SHOULD extract note IDs from URLs with trailing slash
  - [PASS] SHOULD extract note IDs from URLs without trailing slash
  - [PASS] SHOULD filter by file extensions
  - [PASS] SHOULD handle non-existent directories gracefully
