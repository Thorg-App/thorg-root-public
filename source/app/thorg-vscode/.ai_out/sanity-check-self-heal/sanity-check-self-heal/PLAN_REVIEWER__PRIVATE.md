# PLAN_REVIEWER__PRIVATE.md - Sanity Check Self-Heal

## Review Process Notes

### Files Examined
- `/source/app/thorg-vscode/gradle-includes/sanityCheck.gradle.kts` - current validation tasks
- `/source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts` - existing copy task patterns
- `/source/app/thorg-vscode/build.gradle.kts` - main gradle file with test tasks
- `/source/app/thorg-vscode/thorg-core-ts/src/testUtil/thorgDevCli/DevCliCacher.ts` - runtime caching
- `/source/app/thorg-vscode/thorg-core-ts/src/testUtil/path/TestPathFinder.ts` - path resolution

### Key Observations

1. **testCore already exists**: Lines 528-533 of build.gradle.kts create `testCoreUnit` and `testCoreInteg` via `registerVitestTask()`. Creating new `integtestCore` would be duplicative.

2. **validateServerJarIsPresent location**: Defined in build.gradle.kts (268-286), not sanityCheck.gradle.kts. Plan needed clarification.

3. **DevCliCacher.ts behavior**: Runtime fallback that copies from original location to cached. Keeping it is wise for backward compatibility.

4. **Existing copyKotlinArtifacts pattern**: Line 95-101 of build.gradle.kts shows correct Exec-based cross-project invocation.

### Potential Risks Considered

- **Cross-project exec complexity**: Mitigated by following existing patterns
- **Task dependency order**: sanityCheck already has proper mustRunAfter for test execution
- **Windows compatibility**: Existing gradleWrapperCmd() and npmCmd() helpers handle this

### Why No Major Revision Needed

- Plan fundamentally sound
- Follows existing codebase patterns
- PARETO-aligned (simple Exec over complex GradleBuild)
- Adjustments are clarifications, not architectural changes
