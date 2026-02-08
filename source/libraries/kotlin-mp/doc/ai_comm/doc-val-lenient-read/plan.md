# Implementation Plan: Lenient Doc Field Validation During Read

## Problem Understanding

### Goal
Make `WorkspaceConfigJson.read()` lenient with respect to missing doc fields (`*__thorg_doc_do_not_edit`). Doc fields are auto-generated documentation, not user data. When missing, they should be silently ignored during read (and regenerated on write).

### Key Constraints
1. **Data fields** (like `vaults`) must STILL be validated as required
2. **Doc fields** should be optional during read
3. **Write behavior** should remain unchanged (always regenerate all doc fields)

### Assumptions
- This is a simple fix affecting only the read path
- No changes needed to `DocValUtil` (extraction logic stays inline in WorkspaceConfigJson)

## High-Level Architecture

**No architectural changes required.** This is a focused modification to the validation logic in `WorkspaceConfigJson`.

### Current Flow (Problem)
```
read() -> parseAndValidate() -> validateRootDoc() [FAILS if doc missing]
                             -> extractVaults()   [FAILS if doc missing via DocValUtil.extract()]
```

### Target Flow
```
read() -> parseAndValidate() -> [skip doc validation, delete validateRootDoc()]
                             -> extractVaults() [inline extraction, ignore doc field]
```

## Implementation Phases

### Phase 1: Modify WorkspaceConfigJson Read Logic

**Goal:** Remove doc field validation during read operations.

**File:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJson.kt`

**Key Steps:**

1. **Remove `validateRootDoc()` call** from `parseAndValidate()`
   - Delete the call to `validateRootDoc(objMap)` (line ~162)

2. **Delete the `validateRootDoc()` method entirely**
   - Dead code should be removed, not kept

3. **Modify `extractVaults()` to use inline extraction**
   - Replace `DocValUtil.extract<Map<String, Any?>>(obj, "vaults")` with inline extraction logic
   - The extraction is simple: check key exists, cast to expected type, return

   **Signature Change:**
   - Old: `private fun extractVaults(obj: Map<String, Any?>): DocVal<Vaults>`
   - New: `private fun extractVaults(obj: Map<String, Any?>): Vaults`

   **Inline Extraction Logic (pseudocode):**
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

4. **Update `parseAndValidate()` to handle new return type**
   - Old: `return WorkspaceConfigData(vaults = vaultsDocVal.value)`
   - New: `return WorkspaceConfigData(vaults = extractVaults(objMap))`

**Dependencies:** None

**Verification:**
- `./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJsonTest"` passes
- Existing tests that expect failures on missing doc fields need to be updated

### Phase 2: Update Tests

**Goal:** Update tests to reflect new lenient behavior.

**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJsonTest.kt`

**Key Steps:**

1. **Modify test:** "should throw exception when top-level doc field is missing"
   - Change to: "should successfully read config when top-level doc field is missing"

2. **Modify test:** "should throw exception when vaults doc field is missing"
   - Change to: "should successfully read config when vaults doc field is missing"

3. **Add test:** "should successfully read config when doc format field is missing"
   - Test missing `_doc_format__thorg_doc_do_not_edit` for completeness

4. **Add positive test:** "should read config with only data fields (no doc fields)"
   - Test that a minimal config with just `{"vaults": {...}}` reads successfully

5. **Keep test:** "should throw exception when vaults field is missing"
   - Data fields are still required

**Dependencies:** Phase 1

**Verification:**
- All tests pass
- Coverage of lenient read scenarios

## Technical Considerations

### Design Decision: Inline Extraction (Not DocValUtil)

**Chosen approach:** Keep extraction logic inline in `WorkspaceConfigJson.extractVaults()`

**Rationale:**
- `DocValUtil` is specifically for the DocVal pattern (value + doc pairs). Adding a method that ignores docs violates its single responsibility.
- The extraction logic is ~10 lines, self-contained, and simple
- YAGNI: no other consumer needs lenient extraction today
- Keeps changes contained to `thorgCore` only (zero changes to `asgardCore`)
- Aligns with Pareto's principle: simpler solution

### Error Handling
- Missing **data field** (e.g., `vaults`) -> throw `WorkspaceConfigException` (unchanged)
- Missing **doc field** (e.g., `vaults__thorg_doc_do_not_edit`) -> silently ignore (new)
- Invalid JSON -> throw `WorkspaceConfigException` (unchanged)

## Testing Strategy

### Scenarios to Test
1. **Happy path:** Full config with all fields reads successfully
2. **Missing top-level doc:** Config without `_top_level__thorg_doc_do_not_edit` reads successfully
3. **Missing vaults doc:** Config without `vaults__thorg_doc_do_not_edit` reads successfully
4. **Missing doc format:** Config without `_doc_format__thorg_doc_do_not_edit` reads successfully
5. **Minimal config:** `{"vaults": {"notes": {}}}` reads successfully
6. **Missing data field:** Config without `vaults` still throws exception
7. **Round-trip regeneration:** Read config without docs, write, verify docs are added

### Edge Cases
- Empty JSON object `{}` -> should fail (missing vaults)
- Null vaults value -> should fail (invalid type)

## Summary of Changes

| File | Change Type | Description |
|------|-------------|-------------|
| `WorkspaceConfigJson.kt` | Modify | Remove doc validation, inline extraction in `extractVaults()`, delete `validateRootDoc()` |
| `WorkspaceConfigJsonTest.kt` | Modify | Update tests for new lenient behavior |

**Note:** No changes to `DocValUtil.kt` or `asgardCore` module.

## Estimated Complexity
- **Low** - Focused change to validation logic
- **LOC impact:** ~15-20 lines added, ~15-20 lines removed
- **Risk:** Low - behavior change is additive (more permissive)
