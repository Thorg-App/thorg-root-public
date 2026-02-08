# Implementation Plan: Sanity Check Self-Healing

## Problem Understanding

### Goal
Transform the existing sanity check from a **fail-fast validator** into a **self-healing system** that automatically builds and copies missing artifacts when they are not present, rather than just failing with an error message.

### Current State
1. `sanityCheck.gradle.kts` validates artifact presence and throws `GradleException` if missing
2. Copy tasks exist in `kotlin-mp/gradle-includes/vscTasks.gradle.kts`:
   - `copyKotlinJsLibsToVsc` - builds and copies Kotlin JS libs
   - `copyUberServerJarToVsc` - builds and copies server JAR
3. DevCli JAR caching currently happens at **runtime in TypeScript** via `DevCliCacher.ts`
4. Integration tests (`integtest:core`) run via npm/vitest without gradle dependency management

### Requirements
1. **Self-healing**: When artifacts are missing, automatically build/copy them
2. **DevCli JAR gradle task**: Create new task to copy DevCli uberJar to `.dev_out/`
3. **Migrate integtest:core to gradle**: Enable proper dependency management

### Constraints
- PARETO: Simple 80% solution
- DRY: No knowledge duplication
- SRP: One responsibility per task
- Robust, maintainable solutions only

---

## High-Level Architecture

### Component Interaction

```
sanityCheck.gradle.kts (thorg-vscode)
    |
    +-- ensureKotlinJsLibs -------> copyKotlinJsLibsToVsc (kotlin-mp)
    |
    +-- ensureServerJar ----------> copyUberServerJarToVsc (kotlin-mp)
    |
    +-- ensureDevCliJar ----------> copyDevCliJarToVsc (kotlin-mp) [NEW]
    |
    +-- runShallowCheckTests -----> npm integtest:sanity
```

### Key Design Decisions

1. **All copy tasks live in kotlin-mp**: This is where the source artifacts are built. The `kotlin-mp` project already has tasks for copying KotlinJS and server JAR. DevCli copy task should follow the same pattern.

2. **Self-healing via "ensure" tasks in thorg-vscode**: These tasks check if artifacts exist, and if not, invoke the appropriate kotlin-mp task. This keeps the self-healing logic in thorg-vscode (where it's needed) while keeping build logic in kotlin-mp.

3. **No changes to DevCliCacher.ts**: The runtime caching in TypeScript becomes a fallback/optimization. Gradle handles the primary dependency management. This is non-breaking and allows gradual migration.

4. **Integration tests via gradle**: Create a gradle task that ensures DevCli JAR is present before running tests. This simplifies test setup.

---

## Implementation Phases

### Phase 1: Create DevCli Copy Task in kotlin-mp

**Goal**: Add a gradle task in kotlin-mp to copy the DevCli uberJar to thorg-vscode's `.dev_out/` directory.

**Components Affected**:
- `/source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts`

**Key Steps**:
1. Add new task `copyDevCliJarToVsc` to `vscTasks.gradle.kts`
2. Task should depend on `shadowJar` task of thorgDevCli module
3. Source: `kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar`
4. Destination: `${THORG_ROOT}/source/app/thorg-vscode/.dev_out/thorgDevCli-uberJar.jar`
5. Follow existing patterns from `copyKotlinJsLibsToVsc` and `copyUberServerJarToVsc`

**Dependencies**: None

**Verification**:
- Run task manually: `./gradlew copyDevCliJarToVsc` from kotlin-mp
- Verify JAR appears at expected destination
- Verify task builds JAR if not already built

**Acceptance Criteria**:
- [ ] Task exists and is runnable
- [ ] Task depends on shadowJar (builds if needed)
- [ ] JAR is copied to correct location
- [ ] Task follows existing code patterns (uses THORG_ROOT, proper error messages)

---

### Phase 2: Create Self-Healing "Ensure" Tasks in thorg-vscode

**Goal**: Transform validation tasks into self-healing tasks that build missing artifacts.

**Components Affected**:
- `/source/app/thorg-vscode/gradle-includes/sanityCheck.gradle.kts`

**Key Steps**:
1. Create helper function to invoke kotlin-mp gradle tasks (DRY - reused by all ensure tasks)
2. Create new "ensure" tasks in sanityCheck.gradle.kts:
   - `ensureKotlinJsLibs` - replaces `validateKotlinJsLibsPresent`
   - `ensureServerJar` - NEW task (original `validateServerJarIsPresent` remains in build.gradle.kts for backward compatibility)
   - `ensureDevCliJar` - replaces `validateDevCliJarPresent`
3. Each "ensure" task:
   - Checks if artifact exists
   - If missing, invokes the appropriate kotlin-mp copy task
   - Re-validates after copy
   - Fails if still missing (indicates build failure)
4. Update `sanityCheck` task to depend on "ensure" tasks instead of "validate" tasks

**Dependencies**: Phase 1 (copyDevCliJarToVsc must exist)

**Verification**:
- Delete an artifact, run sanityCheck, verify it gets rebuilt
- Run sanityCheck when all artifacts exist (should be fast, no rebuilding)
- Run sanityCheck when kotlin-mp build is broken (should fail with clear error)

**Acceptance Criteria**:
- [ ] Each ensure task checks for artifact presence first
- [ ] Missing artifacts trigger kotlin-mp builds
- [ ] Build failures propagate with clear error messages
- [ ] Existing artifacts are not unnecessarily rebuilt
- [ ] sanityCheck passes after self-healing

---

### Phase 3: Add DevCli Dependency to Existing Integration Test Task

**Goal**: Modify existing integration test tasks to depend on `ensureDevCliJar` for proper dependency management.

**Components Affected**:
- `/source/app/thorg-vscode/build.gradle.kts`

**Key Steps**:
1. Locate existing `testCoreInteg` task (created by `registerVitestTask` for testCore)
2. Add dependency on `ensureDevCliJar` task
3. This ensures DevCli JAR is present before `npm run integtest:core` runs

**Note**: We modify the existing task rather than creating a new `integtestCore` task to avoid duplication. The existing `testCore` -> `testCoreInteg` task chain already runs `npm run integtest:core`.

**Dependencies**: Phase 2 (ensureDevCliJar must exist)

**Verification**:
- Delete `.dev_out/thorgDevCli-uberJar.jar`
- Run `./gradlew testCoreInteg`
- Verify JAR is built, then tests run

**Acceptance Criteria**:
- [ ] `testCoreInteg` depends on `ensureDevCliJar`
- [ ] Integration tests run after dependency is satisfied
- [ ] Test failures propagate correctly (non-zero exit code)
- [ ] No new task created (uses existing task infrastructure)

---

### Phase 4: Update Documentation and Scripts

**Goal**: Ensure documentation reflects new self-healing behavior.

**Components Affected**:
- `/source/app/thorg-vscode/CLAUDE.md`
- Sanity check error messages

**Key Steps**:
1. Update error messages to reflect self-healing attempted
2. Update CLAUDE.md if any commands changed
3. Verify sanity_check.sh and sanity_check.ps1 still work

**Dependencies**: Phases 1-3 complete

**Verification**:
- Run through all documented commands
- Verify error messages are clear when self-healing fails

**Acceptance Criteria**:
- [ ] Documentation is accurate
- [ ] Error messages explain what was attempted
- [ ] All scripts work on both Unix and Windows

---

## Technical Considerations

### Cross-Project Gradle Invocation

To invoke kotlin-mp tasks from thorg-vscode, use `GradleBuild` task or `Exec` with gradlew.

**Recommended: Extract DRY helper function** to avoid duplicating exec logic across ensure tasks:

```kotlin
// Option 1: Exec (simpler, recommended for Pareto)
tasks.register<Exec>("buildKotlinJsLibsIfNeeded") {
    workingDir = file("../../libraries/kotlin-mp")
    commandLine(gradleWrapperCmd(), "copyKotlinJsLibsToVsc")
}

// Option 2: GradleBuild (more Gradle-native, but more complex)
tasks.register<GradleBuild>("buildKotlinJsLibsIfNeeded") {
    dir = file("../../libraries/kotlin-mp")
    tasks = listOf("copyKotlinJsLibsToVsc")
}
```

Recommendation: Use `Exec` approach for simplicity (matches existing `copyKotlinArtifacts` pattern in build.gradle.kts).

**DRY Helper Function Pattern:**
```kotlin
// Helper to invoke kotlin-mp gradle tasks
fun invokeKotlinMpTask(project: Project, taskName: String) {
    project.exec {
        workingDir = project.file("../../libraries/kotlin-mp")
        commandLine(gradleWrapperCmd(), taskName)
    }
}
```

### Conditional Execution Pattern

```kotlin
tasks.register("ensureKotlinJsLibs") {
    val requiredFiles = listOf(
        File(projectDir, "kotlin-libs/thorgCoreShared/package.json"),
        File(projectDir, "kotlin-libs/thorgCoreNodeJS/package.json")
    )

    doLast {
        val missingFiles = requiredFiles.filter { !it.exists() }

        if (missingFiles.isNotEmpty()) {
            println("Missing Kotlin JS libs, building...")
            exec {
                workingDir = file("../../libraries/kotlin-mp")
                commandLine(gradleWrapperCmd(), "copyKotlinJsLibsToVsc")
            }

            // Re-validate
            val stillMissing = requiredFiles.filter { !it.exists() }
            if (stillMissing.isNotEmpty()) {
                throw GradleException("Failed to build Kotlin JS libs: ${stillMissing}")
            }
        }
        println("Kotlin JS libs present")
    }
}
```

### Error Handling Strategy

1. **Build Failure**: If kotlin-mp gradle task fails, let that error propagate naturally
2. **Post-Build Missing**: If artifact still missing after build, throw clear error explaining build may have succeeded but output not found
3. **Gradle Not Found**: Should fail fast with clear message (unlikely in normal setup)

---

## Testing Strategy

### Manual Testing Scenarios

| Scenario | Expected Behavior |
|----------|-------------------|
| All artifacts present | Fast pass, no builds |
| KotlinJS missing | Builds KotlinJS, passes |
| Server JAR missing | Builds server JAR, passes |
| DevCli JAR missing | Builds DevCli JAR, passes |
| kotlin-mp broken | Fails with build error |
| Multiple missing | Builds all needed, passes |

### Automated Testing

The sanity check itself serves as the integration test. No additional test code needed.

### Edge Cases

1. **Partial build**: One artifact missing, others present
2. **Network issues**: Build depends on network (e.g., gradle plugin download)
3. **Disk space**: Build fails due to disk space
4. **Permissions**: Cannot write to target directory

---

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Cross-project gradle execution complexity | Build failures hard to debug | Use Exec (simpler), good error messages |
| Build time when artifacts missing | Slow first run | Document expected times, show progress |
| Windows path handling | Failures on Windows | Follow existing patterns, test on Windows |
| Configuration cache compatibility | Gradle warnings/failures | Capture paths at configuration time |

---

## Open Questions / Decisions Needed

1. **Should DevCliCacher.ts be removed?**
   - Recommendation: Keep it as fallback. Non-breaking change.
   - Can be removed in future if gradle-based approach proves reliable.

2. **Should we create a separate gradle-includes file?**
   - Recommendation: No, add to existing sanityCheck.gradle.kts (keeps sanity check logic together)
   - Alternative: Create `ensureArtifacts.gradle.kts` if logic grows complex

3. **Should `copyKotlinArtifacts` in build.gradle.kts use the new ensure pattern?**
   - Recommendation: Keep existing `copyKotlinArtifacts` as-is for full builds
   - `ensureXxx` tasks are for sanity check (build only if missing)

---

## Implementation Order Summary

1. **Phase 1**: Create `copyDevCliJarToVsc` in kotlin-mp (~15 min)
2. **Phase 2**: Create ensure tasks in sanityCheck.gradle.kts (~30 min)
3. **Phase 3**: Add `ensureDevCliJar` dependency to `testCoreInteg` (~10 min)
4. **Phase 4**: Update documentation (~15 min)

**Total estimated time**: ~1 hour 10 min

---

## Appendix: File References

| File | Purpose |
|------|---------|
| `/source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts` | Add copyDevCliJarToVsc task |
| `/source/app/thorg-vscode/gradle-includes/sanityCheck.gradle.kts` | Transform validate to ensure tasks |
| `/source/app/thorg-vscode/build.gradle.kts` | Add integtestCore task |
| `/source/app/thorg-vscode/thorg-core-ts/src/testUtil/thorgDevCli/DevCliCacher.ts` | Reference only (no changes) |
| `/source/app/thorg-vscode/thorg-core-ts/src/testUtil/path/TestPathFinder.ts` | Reference only (no changes) |
