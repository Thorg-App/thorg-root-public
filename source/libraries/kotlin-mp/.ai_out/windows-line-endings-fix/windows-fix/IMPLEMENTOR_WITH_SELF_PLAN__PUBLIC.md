# Windows Line Ending Fix - FrontMatterProcessorTest

## Completed: Windows Line Ending Test Fix

**What was done:**
- Fixed `cleanFromExtraNewLineAtStart` function in `MarkdownUtil.kt` to handle Windows line endings (`\r\n`) in addition to Unix line endings (`\n`)
- The fix ensures test data files with Windows line endings are processed correctly on all platforms

**Files modified:**
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/impl/MarkdownUtil.kt`
  - Changed `cleanFromExtraNewLineAtStart` from single-line expression to `when` expression
  - Added check for `\r\n` before `\n` (order matters: `\r\n` must be checked first since it contains `\n`)

**Change Details:**

Before:
```kotlin
private fun cleanFromExtraNewLineAtStart(content: String): String =
    if (content.startsWith("\n")) content.substring(1) else content
```

After:
```kotlin
private fun cleanFromExtraNewLineAtStart(content: String): String =
    when {
      content.startsWith("\r\n") -> content.substring(2)
      content.startsWith("\n") -> content.substring(1)
      else -> content
    }
```

**Root Cause Analysis:**
- The `MarkdownUtil.split()` function splits markdown files on `---` separators
- After splitting, the markdown content would start with a newline character that needs to be removed
- The original code only checked for `\n`, but on Windows files with CRLF line endings, the content starts with `\r\n`
- This caused an extra `\r` to remain, which after normalization became an extra `\n` at the start of content
- The fix handles both line ending styles

**Tests:**
- All 5 tests in `FrontMatterProcessorTest` pass:
  - `content-has-few-empty-lines-at-the-end.md: When separated and rejoined should equal`
  - `content-has-few-empty-lines-between-front-matter.md: When separated and rejoined should equal`
  - `content-has-front-matter-in-code-block.md: When separated and rejoined should equal`
  - `content-right-next-to-front-matter.md: When separated and rejoined should equal`
  - `input.md: When separated should equal expected`

**Notes:**
- The test file already had `normalizeLineEndings()` applied during comparisons - the issue was in the production code's parsing logic
- The fix is minimal and focused on the specific issue
- Works on Linux, Mac, AND Windows since it handles both line ending styles
