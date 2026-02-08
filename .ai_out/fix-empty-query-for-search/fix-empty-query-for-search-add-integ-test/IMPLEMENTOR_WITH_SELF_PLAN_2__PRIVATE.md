## Plan

**Goal**: Add `@JsonInclude(JsonInclude.Include.ALWAYS)` to `NoteCreationEligibilityApiReply` so empty-string fields are always serialized in JSON responses.

**Steps**:
1. [DONE] Read `NoteCreationEligibilityApiReply.kt` to understand current state
2. [DONE] Check existing `@JsonInclude` patterns in codebase (found field-level usage in thorgServer reply classes)
3. [DONE] Verify `jackson-databind` is available in thorgCore's jvmMain dependencies (YES - implementation dependency)
4. [DONE] Add `@JsonInclude(JsonInclude.Include.ALWAYS)` at class level on `NoteCreationEligibilityApiReply`
5. [BLOCKED] Build verification - shell environment broken (env_setup.sh references missing file)
6. [BLOCKED] Test verification - same shell environment issue

**Testing**: Existing `NoteCreationEligibilityApiReplyTest` covers the `from()` conversion logic. The annotation change does not affect unit test behavior (it only affects Micronaut Serde serialization at runtime).

**Files touched**:
- `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityApiReply.kt`

## Current State

The annotation has been added. Build/test verification is blocked by broken shell environment. The change is analytically correct:
- `jackson-databind` (which transitively provides `jackson-annotations` containing `@JsonInclude`) is already an `implementation` dependency in thorgCore's `jvmMain`
- The exact same annotation pattern is used across thorgServer's API reply classes
- Micronaut Serde respects `@JsonInclude` annotations on classes imported via `@SerdeImport`

## Shell Environment Issue

All bash commands fail with:
```
/Users/nkondrat/vintrin-env/home_dir/nkondrat_sh/common/env_setup.sh: line 11:
/Users/nkondrat/vintrin-env/glassthought-bash-env2/modules/0_0/gt__where_are_we_env_checks.sh: No such file or directory
Required file does not exist gt__where_are_we_env_checks.sh
```

The initial `buildLibs` call did execute Gradle but failed on an unrelated `asgardGit` SSH key test before reaching thorgCore compilation. Subsequent calls fail entirely.

## Next Steps (if incomplete)
- Run `./gradlew thorgCore:compileKotlinJvm thorgCore:compileTestKotlinJvm` to verify compilation
- Run `export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityApiReplyTest"` to verify tests
