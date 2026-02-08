# PLANNER__PUBLIC.md - Sanity Check Self-Heal

## Summary

Implementation plan created for making the sanity check self-heal missing dependencies.

## Key Design Decisions

1. **All copy tasks in kotlin-mp**: DevCli copy task follows same pattern as existing tasks
2. **Self-healing via "ensure" tasks**: Check first, build if missing, re-validate
3. **Exec-based cross-project calls**: Simpler than GradleBuild, matches existing patterns
4. **DevCliCacher.ts unchanged**: Remains as fallback, non-breaking change

## Phase Summary

| Phase | Description | Files Modified |
|-------|-------------|----------------|
| 1 | Create copyDevCliJarToVsc in kotlin-mp | vscTasks.gradle.kts |
| 2 | Transform validate to ensure tasks | sanityCheck.gradle.kts |
| 3 | Create integtestCore gradle task | build.gradle.kts |
| 4 | Update documentation | CLAUDE.md, error messages |

## Implementation Patterns

### DevCli Copy Task (Phase 1)
Location: `/source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts`
- Depends on `:kotlin-jvm:thorgDevCli:shadowJar`
- Source: `kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar`
- Dest: `${THORG_ROOT}/source/app/thorg-vscode/.dev_out/thorgDevCli-uberJar.jar`

### Ensure Task Pattern (Phase 2)
```kotlin
tasks.register("ensureDevCliJar") {
    doLast {
        val jarFile = File(projectDir, ".dev_out/thorgDevCli-uberJar.jar")
        if (!jarFile.exists()) {
            println("DevCli JAR missing, building...")
            exec {
                workingDir = file("../../libraries/kotlin-mp")
                commandLine(gradleWrapperCmd(), "copyDevCliJarToVsc")
            }
            // Re-validate after build
            if (!jarFile.exists()) {
                throw GradleException("Failed to build DevCli JAR")
            }
        }
        println("DevCli JAR present")
    }
}
```

## File References

| File | Role |
|------|------|
| `/source/libraries/kotlin-mp/gradle-includes/vscTasks.gradle.kts` | Add copyDevCliJarToVsc |
| `/source/app/thorg-vscode/gradle-includes/sanityCheck.gradle.kts` | Add ensure tasks |
| `/source/app/thorg-vscode/build.gradle.kts` | Add integtestCore task |

## Estimated Time

- Phase 1: ~15 min
- Phase 2: ~30 min
- Phase 3: ~10 min
- Phase 4: ~10 min
- **Total**: ~1 hour
