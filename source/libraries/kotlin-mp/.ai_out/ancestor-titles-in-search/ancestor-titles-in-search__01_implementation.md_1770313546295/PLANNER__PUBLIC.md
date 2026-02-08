# PLANNER: Ancestor Titles in Search - Public Communication

## Plan Summary

The implementation plan is organized into 5 phases with clear dependencies:

1. **Phase 1: NoteNameIndex Extensions** - Foundation work adding `ancestorsAndMe()` and `descendentsOf()` methods
2. **Phase 2: Search Index Fields** - Add TITLE_WITH_ANCESTORS fields with appropriate boost configuration
3. **Phase 3: Descendant Re-indexing** - New `DescendentNotifierToReindex` class for title change detection
4. **Phase 4: Testing** - Unit and integration tests
5. **Phase 5: Documentation** - Thorg-vault note with anchor points

## Key Design Decisions

1. **Multi-vault parent selection**: When building ancestor chain, prefer parent from same vault as the note itself. This provides consistent behavior.

2. **Worklist algorithm for descendants**: Using iterative BFS instead of recursion to avoid stack overflow on deep hierarchies.

3. **Title change detection placement**: BEFORE index updates in `processInternal()` to access previous state from PathToNoteMap.

4. **Stub detection for new notes**: When a real note is created, check if a stub existed at that name to trigger descendant re-indexing.

## Concerns / Risks

### Low Risk
- Performance of `descendentsOf` for notes with many descendants - mitigated by:
  - KDoc warning on method
  - Re-index events deduplicated by staging area
  - Use case is relatively rare (title changes)

### Resolved
- **ManualFileChangesEventEmitter availability**: RESOLVED. Available via `internalObjects.manualFileChangesEventEmitter` in the `setupIndexUpdateListener` method where `FileChangeEventProcessorL0` is created.

## Questions for Human Review

1. **Anchor point generation**: What is the standard process for generating new anchor point IDs?

2. **Anchor point ID generation**: What is the standard process for generating new anchor point IDs?

## Estimated Complexity

| Phase | Complexity | Lines of Code (est.) |
|-------|------------|---------------------|
| 1 | Medium | ~80 lines |
| 2 | Low | ~30 lines |
| 3 | Medium | ~100 lines |
| 4 | Medium | ~200 lines |
| 5 | Low | ~50 lines |

Total: ~460 lines of production code + tests

## Ready for Implementation

The plan is ready for implementation review. Key files and patterns have been analyzed. The implementation follows existing codebase patterns for:
- Mutex-based thread safety in NoteNameIndex
- Event-based re-indexing via ManualFileChangesEventEmitter
- Exhaustive `when` for compile-time field mapping safety
- GIVEN/WHEN/THEN test structure with ThorgKernelDescribeSpec
