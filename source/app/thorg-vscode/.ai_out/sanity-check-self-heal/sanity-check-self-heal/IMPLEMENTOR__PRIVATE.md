# IMPLEMENTOR__PRIVATE.md - Sanity Check Self-Heal

## Implementation State

- Phase 1: COMPLETED - copyDevCliJarToVsc task added
- Phase 2: COMPLETED - ensure tasks created with configuration cache compatibility
- Phase 3: COMPLETED - testCoreInteg depends on ensureDevCliJar
- Phase 4: COMPLETED - Documentation updated (this file)

## Deviations from Plan

### 1. Configuration Cache Fix Required
**Plan**: Use helper function `invokeKotlinMpTask()` for DRY
**Actual**: Inlined ProcessBuilder logic in each task

**Reason**: Configuration cache does not support capturing Gradle script object references. Both `project.exec` and top-level functions that call `exec` cause issues. Using `ProcessBuilder` directly and inlining the logic was necessary for proper caching.

### 2. Path Handling for Configuration Cache
**Plan**: Use `File` objects captured at configuration time
**Actual**: Capture paths as `String` using `.absolutePath`, create new `File` objects in `doLast`

**Reason**: Gradle's configuration cache serializes task state. Capturing `File` objects directly can still indirectly capture project state. Using strings ensures clean serialization.

### 3. No DRY Helper Function
**Plan**: Extract helper function for invoking kotlin-mp tasks
**Actual**: ProcessBuilder code duplicated across 3 ensure tasks

**Reason**: Any helper function that is callable from multiple tasks would need to be a top-level function, which captures script references. The duplication is minimal (5-6 lines per task) and the trade-off for correct configuration cache behavior is worth it.

## Technical Decisions

### Why ProcessBuilder instead of GradleBuild
- GradleBuild task type is more complex to configure
- ProcessBuilder is simpler and matches how other Gradle tasks handle external processes
- Better error messages and output streaming

### Why Keep Legacy Validate Tasks
- Some scripts or CI pipelines may depend on the original task names
- Non-breaking change - existing workflows continue to work
- Can be removed in future if no longer needed

## Future Considerations

1. **DevCliCacher.ts**: The TypeScript runtime caching remains as fallback. Could be removed if gradle-based approach proves reliable.

2. **DRY Improvement**: If Gradle improves configuration cache to support helper functions, the inlined ProcessBuilder code could be extracted.

3. **Additional Ensure Tasks**: Pattern can be extended for other artifacts if needed (e.g., Storybook build).
