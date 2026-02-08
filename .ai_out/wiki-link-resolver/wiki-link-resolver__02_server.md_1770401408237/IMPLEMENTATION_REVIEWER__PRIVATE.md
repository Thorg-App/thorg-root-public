# Implementation Reviewer Private Notes

## Review Process
1. Read all context files (plan, task spec, high-level design)
2. Read all 7 new files + 4 modified files + 3 reference pattern files
3. Ran model unit tests: 16/16 PASS
4. Ran controller integ tests: 7/7 PASS
5. Ran sanity_check.sh: PASS
6. Verified git diff is additive only (no removals)
7. Cross-referenced patterns against existing codebase

## Key Analysis Points

### Package Placement (IMPORTANT)
The plan explicitly approved putting interface + impl in the same file for KISS reasons. However, every other model in the `vsc` sub-API follows the interface/impl package split. This is a real consistency issue, not a nitpick -- it affects discoverability and developer expectations. The import in ThorgKernelBuilder.kt already looks anomalous: `import com.thorg.core.kernel.itnernalApi.vsc.WikiLinkResolverModelImpl` vs `import com.thorg.core.kernel.impl.internalApi.vsc.WikiLinkAutoCompleteModelImpl`.

### What I verified was correct
- `noteNameIndex.notesForName(target.lowercase())` correctly passes lowercased target
- `selectedNoteId` filtering uses correct `it.id == selectedNoteId` comparison
- Controller is genuinely thin -- only maps DTOs and delegates
- Domain types are properly separated from API DTOs
- Extension functions `toMetadataApiResponse()` and `toTransclusionApiResponse()` correctly map all fields
- URL constants correctly compose full paths
- No security concerns (no injection vectors, no sensitive data exposure)
- No resource leaks
- Proper suspend function usage throughout

### What I considered but decided not to flag
- The `alias` field on the request DTO is not used by the server -- this is per spec ("alias is passed through in the request but does NOT affect note lookup"). Good.
- The task spec mentions a `WikiLinkResolverOperations` interface for the controller, but the plan and implementation correctly skipped this since VSC controllers do not use Operations interfaces.
- FakeNoteNameIndex duplication: pre-existing issue, noted as suggestion rather than IMPORTANT.
- Integration tests using string containment: matches reference pattern, so consistent.

### Test coverage assessment
- Single match: covered
- Multi-vault match: covered
- No match: covered
- selectedNoteId filtering: covered (for metadata)
- selectedNoteId not matching: covered (for metadata)
- Case-insensitive lookup: covered
- Transclusion with content: covered
- Transclusion with empty/stub: covered
- Missing: selectedNoteId test for getTransclusionContent (but implicitly covered by shared resolveNotes)
