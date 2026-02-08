# Plan Review: Dendron Migrator in Kotlin

## Executive Summary

The plan proposes a reasonable approach to implementing DendronMigrator in Kotlin, creating a separate `DendronVaultConfigReader` interface for lightweight vault entry reading. The design follows SRP and avoids coupling to `VaultProviderL0`. However, there are **critical issues** with DRY violation that need addressing, and some design choices could be simplified.

**Recommendation: NEEDS REVISION** - Address the DRY concerns before proceeding.

---

## Critical Issues (BLOCKERS)

### 1. DRY Violation: Duplicated Vault Parsing Logic

**Issue:** The plan acknowledges duplicating `parseSelfContained` logic from `DendronYamlImpl` but dismisses it as "minor." This is a **DRY violation** that will cause maintenance issues.

**Impact:** When Dendron changes their `selfContained` semantics or we discover edge cases, we must update two places. The current `DendronYamlImpl.isSelfContained()` and proposed `DendronVaultConfigReaderImpl.parseSelfContained()` are nearly identical.

**Recommendation:** Extract shared vault parsing logic into a common utility:

```kotlin
// Option A: Extract to DendronYamlConstants or a new DendronVaultParsingUtil
object DendronVaultParsingUtil {
    fun isSelfContained(yamlVault: InternalYamlMap): Boolean {
        val selfContainedValue = yamlVault.value[InternalYamlLiteral(DendronYamlConstants.Vault.SELF_CONTAINED)]
        return when (selfContainedValue) {
            is InternalYamlLiteral -> selfContainedValue.value.equals("true", ignoreCase = true)
            else -> false
        }
    }

    fun resolveFsPath(baseFsPath: String, isSelfContained: Boolean): String {
        return if (isSelfContained) {
            "$baseFsPath/${DendronYamlConstants.Vault.NOTES}"
        } else {
            baseFsPath
        }
    }
}
```

Both `DendronYamlImpl` and `DendronVaultConfigReaderImpl` should use this shared utility.

### 2. Missing Directory Creation Logic

**Issue:** The TypeScript implementation explicitly creates the `.thorg/data` directory via `workspaceDirectory.thorgDir.dataDir.mkdirs()`. The Kotlin plan does **not** address this.

**Impact:** Migration will fail if the target directory does not exist. The `WorkspaceConfigJson.write()` will throw when the parent directory is missing.

**Recommendation:** Either:
- Add directory creation responsibility to `MigrateParams` (include a `DirectoryWorkspace` or similar)
- Add a precondition check/creation step in `DendronMigratorImpl.migrate()`
- Document that the caller is responsible for ensuring the directory exists

---

## Major Concerns

### 1. MigrateParams Design - Unnecessary Coupling

**Concern:** The `MigrateParams` includes both `DendronVaultConfigReader` and `WorkspaceConfigJson`. This feels like the caller must wire up these dependencies, which is unusual for a params object.

**Rationale:** In TypeScript, `MigrateParams` includes the actual file/directory references, and the migrator creates or uses the readers internally. The Kotlin plan inverts this.

**Suggestion:** Consider one of these alternatives:

**Option A (Simpler):** Make dependencies constructor parameters, not params:
```kotlin
class DendronMigratorImpl(
    private val dendronVaultConfigReader: DendronVaultConfigReader,
    private val workspaceConfigJson: WorkspaceConfigJson,
    private val outFactory: OutFactory
) : DendronMigrator {
    override suspend fun migrate() { ... }
}
```

**Option B (Match TypeScript):** Take file paths/directories in params:
```kotlin
data class MigrateParams(
    val dendronYamlPath: FilePath,
    val workspaceConfigPath: FilePath
)
```

### 2. DendronVaultEntry.name Field - Is It Needed?

**Concern:** The plan includes a `name` field in `DendronVaultEntry`, but looking at the TypeScript migrator, the `name` is **never used** in the migration. Only `fsPath` is used as the key.

**Rationale:** The migration uses `vault.fsPath` as the key, ignoring `vault.name`. Adding unused data to a data class is not KISS.

**Suggestion:** If `name` is not needed for migration, remove it:
```kotlin
data class DendronVaultEntry(
    /** Filesystem path to vault, relative to workspace root. */
    val fsPath: String
)
```

If `name` might be useful in the future, at minimum document why it is included despite not being used.

### 3. Test Strategy - GitDrivenTester Dependency

**Concern:** The test strategy relies heavily on `GitDrivenTester` with specific commits. While this provides realistic test data, it also:
- Requires integration test setup
- Makes tests harder to understand (what is commit 1532e79?)
- Cannot easily test edge cases not in the test repo

**Suggestion:** Add focused unit tests with inline YAML strings for `DendronVaultConfigReaderImpl`:
```kotlin
describe("GIVEN inline YAML") {
    it("parses self-contained vault") {
        val yamlContent = """
            workspace:
              vaults:
                - fsPath: myVault
                  selfContained: true
        """.trimIndent()
        val yamlFile = yamlFileFromString(yamlContent)  // test utility
        val reader = DendronVaultConfigReaderImpl(yamlFile, outFactory)

        val vaults = reader.readVaultEntries()

        vaults[0].fsPath shouldBe "myVault/notes"
    }
}
```

This complements GitDrivenTester tests with faster, more focused unit tests.

---

## Simplification Opportunities (PARETO)

### 1. Single File Instead of Three

**Current:** 3 files planned:
- `DendronVaultEntry.kt`
- `DendronVaultConfigReader.kt`
- `DendronMigrator.kt`

**Simpler:** Given the small size of these classes, consider 2 files:
- `DendronMigrator.kt` (contains `DendronVaultEntry`, `MigrateParams`, `DendronMigrator` interface, `DendronMigratorImpl`)
- `DendronVaultConfigReader.kt` (interface + impl)

This reduces cognitive load when navigating the codebase. The TypeScript version puts everything in one file.

### 2. Remove Intermediate Interface?

**Current:** `DendronVaultConfigReader` interface + `DendronVaultConfigReaderImpl`

**Question:** Is the interface necessary? If there will only ever be one implementation that reads from YAML files, a direct class is simpler:

```kotlin
class DendronVaultConfigReader(
    private val yamlFile: YamlFile,
    private val outFactory: OutFactory
) {
    suspend fun readVaultEntries(): List<DendronVaultEntry> { ... }
}
```

**Counter-argument:** The interface enables mocking in `DendronMigratorImplTest`. If testing is the only reason, consider whether mocking is even needed given the simplicity of the component.

---

## Minor Suggestions

### 1. Exception Type Consistency

The plan uses `require(...)` which throws `IllegalArgumentException`. For consistency with the codebase pattern, consider using a domain exception:

```kotlin
class DendronYamlParseException(
    message: String,
    val filePath: FilePath? = null,
    cause: Throwable? = null
) : AsgardUserCausedException(message, cause)
```

This matches the TypeScript's `DendronYamlError`.

### 2. Logging Consistency

The plan shows:
```kotlin
out.info("starting_dendron_migration")
out.info("found_dendron_vaults", Val(dendronVaults.size, ValType.COUNT, "vault-count"))
```

Ensure the ValType and message keys follow existing conventions. Consider if `ValType.COUNT` is the right type or if a more specific type should be created.

### 3. Path Separator Handling

The plan notes "Use `/` as separator (Unix-style)". This is correct, but the implementation should be explicit about this, especially if `path.join` or similar utilities are used elsewhere. Add a comment clarifying this decision.

---

## Strengths

1. **Clear SRP Separation:** The decision to separate `DendronVaultConfigReader` from `DendronYaml` is well-reasoned. The existing `DendronYaml` returns full `Vault` instances with absolute paths and registry coupling; the new interface is truly lightweight.

2. **Correct Behavioral Match:** The plan correctly handles:
   - Self-contained vaults (appending `/notes`)
   - Name derivation from `fsPath` basename
   - Preserving vault order

3. **Good Test Coverage Strategy:** Test cases cover the key scenarios: single vault, multiple vaults, self-contained vaults, mixed vaults, and error cases.

4. **Appropriate Location:** Placing files under `workspaceJsonConfig/dendronMigrator/` makes sense given the migration is about populating `workspace_config.json`.

5. **Following Existing Patterns:** The plan correctly references `DendronYamlImplTest` patterns and uses `GitDrivenTester` with appropriate commits.

---

## Questions for Clarification

1. **Directory Creation:** Who is responsible for ensuring `.thorg/data` exists before migration? Should this be documented or handled in the migrator?

2. **Error Handling:** Should migration failures be recoverable? If `workspace_config.json` partially writes before failure, what is the expected state?

3. **Idempotency:** Should the migrator check if `workspace_config.json` already exists and has vaults? Should it merge or overwrite?

4. **TypeScript Parity:** Is there a requirement to maintain exact behavioral parity with TypeScript, or is this a re-implementation that can diverge where it makes sense?

---

## Verdict

- [ ] APPROVED
- [ ] APPROVED WITH MINOR REVISIONS
- [x] NEEDS REVISION
- [ ] REJECTED

**Required Changes Before Approval:**
1. Address DRY violation for vault parsing logic - extract shared utility
2. Address missing directory creation logic
3. Reconsider `MigrateParams` design (current approach is awkward)
4. Clarify whether `name` field in `DendronVaultEntry` is actually needed
