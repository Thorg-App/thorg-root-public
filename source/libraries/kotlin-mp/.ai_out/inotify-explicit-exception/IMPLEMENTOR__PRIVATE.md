# IMPLEMENTOR Private Context - inotify-explicit-exception

## Implementation Plan

### Task
Create a specific exception type for Linux inotify user instance limits instead of the generic IOException.

### Steps
1. ✅ Explore existing exception patterns in AsgardBaseException hierarchy
2. ✅ Examine DirectoryWatcherFileWatcherImpl to understand current error handling
3. ✅ Review ThorgDocNoteId usage patterns for embedding note IDs in exceptions
4. Create new exception class
5. Add ThorgDocNoteId entry
6. Update DirectoryWatcherFileWatcherImpl to catch and rethrow
7. Commit changes

## Exploration Notes

### What I Found
- **AsgardBaseException/AsgardUserCausedException hierarchy**: Found in `asgardCore/src/commonMain/kotlin/com/asgard/core/exception/base/`
  - AsgardUserCausedException is the base for user-caused errors
  - Constructors accept message, cause, and varargs of Val objects
- **DirectoryWatcherFileWatcherImpl**: Found at `asgardCore/src/jvmMain/kotlin/com/asgard/core/file/watcher/impl/DirectoryWatcherFileWatcherImpl.kt`
  - Line 178 is in the `buildDirectoryWatcher()` method
  - The IOException would be thrown by `DirectoryWatcher.builder().build()`
- **ThorgDocNoteId patterns**:
  - Enum defined in `asgardCore/src/commonMain/kotlin/com/asgard/core/thorgSpecific/data/ThorgDocNoteId.kt`
  - `IncreaseInotifyLimitOnLinux("t9e0crt9sqcmwd5gprn802d")` already exists at line 71
  - Extension function `toVal()` defined at lines 114-117

## Implementation Details

### 1. Created InotifyUserLimitExceededException
- Location: `asgardCore/src/commonMain/kotlin/com/asgard/core/file/watcher/InotifyUserLimitExceededException.kt`
- Extends: `AsgardUserCausedException`
- Includes: ThorgDocNoteId.IncreaseInotifyLimitOnLinux.toVal() with descriptive text
- Message: "User limit of inotify instances reached or too many open files"

### 2. Updated DirectoryWatcherFileWatcherImpl
- Added import for InotifyUserLimitExceededException
- Wrapped `DirectoryWatcher.builder().build()` in try-catch
- Catches `java.io.IOException` and checks if message contains the inotify error text
- Throws InotifyUserLimitExceededException if matched, re-throws original IOException otherwise

### Testing
- Compiled successfully with `./gradlew "asgardCore:compileKotlinJvm" "asgardCore:compileTestKotlinJvm"`
- No compilation errors
- Since this is simple exception wrapping based on error message matching, no new unit tests were needed

### Commit
- Committed with message explaining the change
- Included Claude Code attribution
