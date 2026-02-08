# Implementation Plan for DocNoteIdParser URL Scanning Extension

## Overview
Extend DocNoteIdParser to scan source files for references to doc note URLs in the pattern `https://notes.thorg.app/notes/XXX/`

## Design Decisions

### 1. Configuration Location
Add to `PrepareExternalHierarchyForPublishConfig`:
- `urlScanFileExtensions: List<String>` - default: ["kt", "ts", "json"]
- Keep config immutable - no mutable state

### 2. Implementation Structure
Add new methods to `DocNoteIdParser` object:
- `parseDocNoteIdsFromUrls(thorgRoot: String, fileExtensions: List<String>): Set<String>`
  - Main entry point for URL scanning
  - Calls scanning logic for both directories
- `scanDirectoryForNoteUrls(baseDir: File, fileExtensions: List<String>): Set<String>`
  - Private helper to scan a single directory tree
  - Uses File.walk() with exclusions
- Update `parseAllDocNoteIds()` to combine results from existing + URL scanning

### 3. Directory Scanning Strategy
- Scan two directories:
  - `$THORG_ROOT/source/libraries/kotlin-mp`
  - `$THORG_ROOT/source/app/thorg-vscode`
- Exclude: [build, .git, node_modules, .gradle, .idea]
- Use `File.walk()` with filter for extensions
- Process files in streaming fashion to handle large codebases

### 4. Regex Pattern
Pattern: `https://notes\.thorg\.app/notes/([a-z0-9]+)/?`
- Captures note ID in group 1
- Handles optional trailing slash
- Case-insensitive note IDs (lowercase alphanumeric)

### 5. Error Handling
- Non-existent directories → log warning, continue (not fatal)
- File read errors → log warning, skip file, continue
- Invalid note IDs → ignore (regex already filters)
- Use structured logging with Out

### 6. Testing Strategy
- Unit test for URL pattern matching with various formats
- Unit test for file extension filtering
- Unit test for directory exclusions
- Integration test using temp directory structure
- Test that parseAllDocNoteIds combines all sources

## Implementation Steps
1. Update PrepareExternalHierarchyForPublishConfig with new property
2. Implement URL scanning methods in DocNoteIdParser
3. Update parseAllDocNoteIds to include URL scanning results
4. Write comprehensive unit tests
5. Run existing tests to ensure no regressions

## Notes
- Follow Kotlin standards: explicit, DRY, SRP
- Use structured logging with Out (not println)
- Keep methods focused and small
- No side effects - pure functions where possible
