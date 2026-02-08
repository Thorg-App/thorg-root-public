# LLM Notes Context Rollup - Private Implementation Notes

## Analysis Summary

### Decision Rationale: Kernel-Based vs File-Based

**Kernel-Based Approach (CHOSEN):**
- `Note.title` already handles frontmatter parsing + fallback to note name (see `NoteImpl.kt` line 69-81)
- `Note.markdownContentRaw()` provides content without frontmatter
- `Note.isStub` filters out non-real notes
- Consistent with `PrepareExternalHierarchyForPublishMain.kt` pattern
- Uses `ThorgKernelTestSetup` for ad-hoc kernel creation (same as validation kernel)

**File-Based Approach (REJECTED):**
- Would need to reimplement YAML frontmatter parsing
- `FrontMatterProcessor` exists but using kernel is cleaner
- Would miss edge cases that kernel handles (missing title fallback, etc.)

### Key Code References

1. **Note Interface** (`thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/Note.kt`):
   - `noteNameOriginalCase: String` (line 100)
   - `title: String` (line 131)
   - `markdownContentRaw(): String` (line 68)
   - `isStub: Boolean` (line 86)

2. **Title Extraction** (`NoteImpl.kt` line 69-81):
   ```kotlin
   override val title: String
     get() {
       val frontmatterTitle = shallowParsed.fmTitle
       return frontmatterTitle ?: inferTitleFromNoteName()
     }
   
   private fun inferTitleFromNoteName(): String {
     return shallowParsed.fileNameWithoutExtension
   }
   ```

3. **Kernel Creation Pattern** (`SmartNoteDiscoverer.kt` line 99-119):
   - Uses `ThorgKernelTestSetup.startKernelForWorkspaceDir`
   - Waits for `WorkspaceStateMarker.SearchIsReady` (can use `HierarchyIsReady` for simpler needs)

4. **Exception Pattern** (`AsgardUserCausedException` in `asgardCore`):
   - User-caused errors should extend `AsgardUserCausedException`
   - Provides structured logging with `Val` parameters

### Directory Structure Observations

- External vault: `${THORG_ROOT}/dendron_notes_external/thorg-vault-external/`
- External workspace: `${THORG_ROOT}/dendron_notes_external/` (parent of vault)
- Output: `${THORG_ROOT}/.tmp/thorg-public-notes-context-for-llm/context/all.md`

The output directory has a git repo (`.git` present) suggesting it's a separate repo for publishing context.

### Potential Gotchas

1. **Stub Notes**: Must filter out `note.isStub == true` as these are virtual notes without content

2. **Kernel State**: Using `HierarchyIsReady` is sufficient (don't need `SearchIsReady`) since we're just listing notes

3. **Character Escaping**: Note names/titles might contain characters that need XML escaping (`<`, `>`, `&`, `"`)
   - Consider using a proper XML escape function
   - Or document that special characters in titles may cause issues

4. **Empty Content**: Some notes might have empty markdown content - should still be included

5. **Large Files**: If vault is large, the output file could be substantial
   - Consider adding note count logging

### Alternative Approaches Considered

1. **Using `NoteShallowParserL1` directly**: Would work but more complex than kernel
2. **Direct file glob + frontmatter parsing**: Too manual, loses existing abstractions
3. **Streaming output**: Not needed for expected note counts

### Testing Considerations

- Unit tests for `NoteContextFormatter` using mockk
- Integration tests using `ThorgKernelDescribeSpec` if needed
- Manual testing with real external vault

### Open Questions (Resolved)

1. **Q: Should this run as part of full_publish.sh?**
   A: No, it's a separate tool that runs after full_publish.sh

2. **Q: What if external vault is empty?**
   A: Should throw `PrerequisiteNotMetException` with helpful message

3. **Q: Need XML escaping for title/name?**
   A: Consider adding but not strictly required for MVP (note names/titles are typically safe)
