# Plan Iteration 1: Response to Review Feedback

## Summary of Decisions

| Feedback Point | Decision | Impact |
|----------------|----------|--------|
| BLOCKER: DRY violation | INCORPORATE | Create `DendronVaultParsingUtil` |
| BLOCKER: Missing directory creation | INCORPORATE | Add `DirectoryWorkspace` to `MigrateParams` |
| MAJOR: MigrateParams design | PARTIALLY INCORPORATE | Keep current design + add `DirectoryWorkspace` |
| MAJOR: Unused `name` field | INCORPORATE | Remove `name` from `DendronVaultEntry` |
| MAJOR: Test strategy | INCORPORATE | Add inline YAML unit tests |
| SIMPLIFY: Consolidate files | REJECT | Keep 3 files |
| SIMPLIFY: Remove interface | REJECT | Keep interface for testability |
| MINOR: Exception type | INCORPORATE | Add `DendronYamlParseException` |
| MINOR: Path separator comment | INCORPORATE | Add clarifying comment |

---

## Detailed Decisions

### BLOCKER 1: DRY Violation - INCORPORATE

Extract shared vault parsing logic to `DendronVaultParsingUtil`:

```kotlin
object DendronVaultParsingUtil {
    fun isSelfContained(yamlVault: InternalYamlMap): Boolean
    fun resolveNotesPath(baseFsPath: String, isSelfContained: Boolean): String
}
```

Both `DendronYamlImpl` and `DendronVaultConfigReaderImpl` will use this utility.

### BLOCKER 2: Missing Directory Creation - INCORPORATE

Add `DirectoryWorkspace` to `MigrateParams`:

```kotlin
data class MigrateParams(
    val workspaceDirectory: DirectoryWorkspace,
    val dendronVaultConfigReader: DendronVaultConfigReader,
    val workspaceConfigJson: WorkspaceConfigJson,
)
```

Call `workspaceDirectory.thorg.dataDir.mkdirs()` before writing.

### MAJOR 1: MigrateParams Design - PARTIALLY INCORPORATE

Keep the params-based design as it matches TypeScript and makes migrator reusable.
The reviewer's concern was about coupling, but this is a one-shot operation where
the caller provides all needed objects.

### MAJOR 2: Remove `name` Field - INCORPORATE

The `name` field is never used in migration. Remove it per YAGNI/KISS:

```kotlin
data class DendronVaultEntry(
    val fsPath: String
)
```

### MAJOR 3: Test Strategy - INCORPORATE

Add inline YAML unit tests for faster, more focused testing:
- Unit tests with inline YAML strings (fast, self-documenting)
- Integration tests with GitDrivenTester (real-world scenarios)

### REJECT: Consolidate Files

Keep 3 files for better navigation and Kotlin conventions.

### REJECT: Remove Interface

Keep `DendronVaultConfigReader` interface for testability and documentation.

### MINOR: Exception Type - INCORPORATE

Add `DendronYamlParseException` extending `AsgardUserCausedException`.

### MINOR: Path Separator - INCORPORATE

Add comment clarifying Unix-style "/" separator usage.
