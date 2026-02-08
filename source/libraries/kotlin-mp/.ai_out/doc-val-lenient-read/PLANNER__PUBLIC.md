# Public Context: doc-val-lenient-read

## Feature Summary
Make `WorkspaceConfigJson.read()` lenient when doc fields are missing. Doc fields (`*__thorg_doc_do_not_edit`) are auto-generated documentation and should not cause read failures.

## Key Design Decisions

### 1. Inline Extraction in WorkspaceConfigJson (NOT DocValUtil)
Keep extraction logic inline in `WorkspaceConfigJson.extractVaults()` rather than adding a new method to `DocValUtil`.

**Rationale:**
- `DocValUtil` is specifically for the DocVal pattern (value + doc pairs). A method ignoring docs violates SRP.
- Extraction logic is ~10 lines - simple and self-contained
- YAGNI: no other consumer needs this today
- Zero changes to `asgardCore` module

### 2. Delete `validateRootDoc()` Method Entirely
Not "optionally" - dead code should be removed.

### 3. Doc Fields Are Write-Only Concerns
Doc fields are regenerated on every write. During read, we only need the actual data values.

## Files to Modify

1. **`thorgCore/.../WorkspaceConfigJson.kt`** - Remove doc validation, inline extraction, delete `validateRootDoc()`
2. **`thorgCore/.../WorkspaceConfigJsonTest.kt`** - Update test expectations

**Note:** No changes to `DocValUtil.kt` or `asgardCore` module.

## Implementation Notes

### WorkspaceConfigJson Changes

**Signature Change:**
- Old: `private fun extractVaults(obj: Map<String, Any?>): DocVal<Vaults>`
- New: `private fun extractVaults(obj: Map<String, Any?>): Vaults`

**Inline Extraction Logic:**
```kotlin
private fun extractVaults(obj: Map<String, Any?>): Vaults {
    if (!obj.containsKey("vaults")) {
        throw WorkspaceConfigException("Missing required field [vaults]...", configFilePath)
    }

    @Suppress("UNCHECKED_CAST")
    val vaultsMap = obj["vaults"] as? Map<String, Any?>
        ?: throw WorkspaceConfigException("Field [vaults] has unexpected type...", configFilePath)

    return vaultsMap.mapValues { VaultConfig() }
}
```

**parseAndValidate() Change:**
- Old: `return WorkspaceConfigData(vaults = vaultsDocVal.value)`
- New: `return WorkspaceConfigData(vaults = extractVaults(objMap))`

### Test Updates
- Flip two tests from "should throw" to "should succeed"
- Add test for missing `_doc_format__thorg_doc_do_not_edit`
- Add test for minimal config without any doc fields

## Review Feedback Incorporated

| Feedback | Decision | Rationale |
|----------|----------|-----------|
| Do NOT add `extractValueOnly()` to DocValUtil | ACCEPTED | SRP violation, YAGNI, keeps change scope smaller |
| Delete `validateRootDoc()` entirely | ACCEPTED | Dead code is technical debt |
| Clarify return type change | ACCEPTED | Makes plan clearer |
| Add test for `_doc_format` field | ACCEPTED | Thoroughness |
| Use `afterTest` hook for cleanup | REJECTED | Out of scope, keep change focused |
| Rename `extractVaults()` to `extractVaultsData()` | REJECTED | Return type is self-documenting |
