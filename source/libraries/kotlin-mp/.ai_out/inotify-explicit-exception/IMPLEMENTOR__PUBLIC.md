# IMPLEMENTOR Public Context - inotify-explicit-exception

## Summary
Implemented a specific exception type for Linux inotify user instance limits instead of allowing a generic IOException to propagate.

## Key Design Decisions

### 1. Exception Type Choice
- **Chose**: `AsgardUserCausedException` as the base class
- **Rationale**: This is a user/system configuration issue (inotify limits), not an application bug. Users need to increase system limits.

### 2. Exception Location
- **File**: `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/file/watcher/InotifyUserLimitExceededException.kt`
- **Rationale**: Placed in the file watcher package since it's specific to file watching functionality

### 3. ThorgDocNoteId Usage
- **Used**: `ThorgDocNoteId.IncreaseInotifyLimitOnLinux` (already existed in the enum)
- **Pattern**: Used the `toVal()` extension function with a descriptive message
- **Purpose**: Provides users with a direct link to documentation on how to fix the issue

### 4. Exception Matching Strategy
- **Approach**: String matching on IOException message
- **Pattern**: `e.message?.contains("User limit of inotify instances reached or too many open files")`
- **Rationale**: The underlying DirectoryWatcher library throws IOException, and we need to detect the specific inotify limit error

## Implementation Output

### Files Modified
1. **New file**: `asgardCore/src/commonMain/kotlin/com/asgard/core/file/watcher/InotifyUserLimitExceededException.kt`
   - Exception class definition

2. **Modified**: `asgardCore/src/jvmMain/kotlin/com/asgard/core/file/watcher/impl/DirectoryWatcherFileWatcherImpl.kt`
   - Added import for new exception
   - Wrapped `DirectoryWatcher.builder().build()` in try-catch
   - Catches IOException and rethrows as InotifyUserLimitExceededException when message matches

## Testing
- Compilation verified: `./gradlew "asgardCore:compileKotlinJvm" "asgardCore:compileTestKotlinJvm"` succeeded
- No new unit tests added (simple exception wrapping with string matching)

## Commit
- Committed as: `699ca25bd295c3aba985e90de50fa979458fcdc5`
- Message: "Add InotifyUserLimitExceededException for Linux inotify limits"
