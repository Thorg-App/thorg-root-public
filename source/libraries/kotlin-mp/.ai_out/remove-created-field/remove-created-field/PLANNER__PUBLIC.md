# PLANNER Public Output

## Summary

Created comprehensive implementation plan to remove the `createdMillis()` field from the codebase.

## Plan Location

`/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/.ai_out/remove-created-field/remove-created-field/PLAN.md`

## High-Level Overview

The plan covers 9 phases:
1. Remove from Note interface and implementations
2. Remove from ShallowParsedData and shallow parsing
3. Remove from new note creation
4. Remove from search index
5. Update visit history logic
6. Update server/diagnostic code
7. Remove ValType.CREATED_MILLIS
8. Update test files and test code
9. Update documentation

## Key Design Decisions

1. **Visit History**: Remove "close vicinity to create" feature entirely (simplest approach)
2. **Documentation**: Delete the created field doc note (not deprecate)
3. **Test Data**: Update inline YAML to remove `created:` for cleanliness

## Files Count

- **Production code to modify**: 16 files
- **Test code to modify**: ~10+ files
- **Files to delete**: 3 files
- **Test data files to update**: Multiple

## Risks

- Low risk - compile-time checking via interface/enum exhaustiveness ensures all usages are caught
- Backward compatible - existing notes with `created` field will still parse

## Next Steps for Implementer

1. Start with Phase 1 (Note interface) to trigger compile errors
2. Follow phases sequentially - they have dependencies
3. Run `./gradlew buildLibs` after each phase to verify compilation
4. Run `./gradlew jvmTest` after Phase 8 to verify all tests pass
