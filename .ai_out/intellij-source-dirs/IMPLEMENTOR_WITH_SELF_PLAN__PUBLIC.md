# IntelliJ IDEA Source Directory Configuration

## Summary
Added `sourceDirs` and `testSourceDirs` configuration to the IntelliJ IDEA plugin in `build.gradle.kts` at the root level.

## Changes Made

### File Modified
- `/usr/local/workplace/mirror/thorg-root-mirror-4/build.gradle.kts`

### Configuration Added
1. **Source directories** (`sourceDirs`):
   - Kotlin MultiPlatform: 23 directories across 14 modules (commonMain, jvmMain, jsMain, appleMain)
   - Kotlin JVM: 4 directories (main/kotlin)
   - TypeScript: 6 directories (src folders)

2. **Test directories** (`testSourceDirs`):
   - Kotlin MultiPlatform: 18 directories (commonTest, jvmTest, jsTest)
   - Kotlin JVM: 3 directories (test/kotlin)
   - TypeScript: 1 directory (src/vscode/test)

### Organization
- Directories are organized by category with comments for clarity
- Uses local `val` variables for each category (kotlinMpSourceDirs, kotlinJvmSourceDirs, etc.)
- Concatenates all lists using `+` operator following existing style
- Only includes directories that actually exist

## Verification
- Could not run `./gradlew idea` due to Gradle daemon lock contention (another process holds the lock)
- Syntax is valid Kotlin DSL
- Follows existing file patterns and style

## Excluded
- Template directories (`_templates/`) - not active source code
- Generated directories (`build/generated/`) - handled by Gradle automatically
- node_modules directories - already in excludeDirs
