# Workspace Config JSON - Private Implementation Notes

## Implementation Status
All tasks completed successfully after iteration. No blockers or deviations from plan.

## Iteration 1 Changes

### Refactored Write Method
Previously, the `write()` method manually constructed the JSON structure:
```typescript
const jsonStructure: WorkspaceConfigJsonStructure = {
  _docFormat: WorkspaceConfigConstants.DOC_FORMAT_VALUE,
  _doc: WorkspaceConfigConstants.ROOT_DOC_VALUE,
  vaults: config.vaults,
  vaults_doc: WorkspaceConfigConstants.VAULTS_DOC_VALUE,
};
```

Now uses `DocValUtil.toObject()` for DRY compliance:
```typescript
const vaultsObj = DocValUtil.toObject('vaults', {
  val: config.vaults,
  doc: WorkspaceConfigConstants.VAULTS_DOC_VALUE,
});

const jsonStructure: WorkspaceConfigJsonStructure = {
  _docFormat: WorkspaceConfigConstants.DOC_FORMAT_VALUE,
  _doc: WorkspaceConfigConstants.ROOT_DOC_VALUE,
  ...vaultsObj,
} as WorkspaceConfigJsonStructure;
```

### Why This is Better
1. **DRY Compliance**: Eliminates duplication of field name + `_doc` construction logic
2. **Consistency**: Read path uses `extract()`, write path now uses `toObject()`
3. **Future-Proof**: When adding new DocVal fields, the pattern is clear
4. **No Complexity Cost**: Using spread operator is idiomatic TypeScript

## Key Technical Details

### DocVal Pattern Implementation
The DocVal pattern allows JSON files to be self-documenting by pairing each field with a corresponding `_doc` field. This implementation:

1. **Validation**: Strict validation that both field and `_doc` must exist and `_doc` must be a string
2. **Type Safety**: Generic extraction with type parameter for compile-time type checking
3. **Roundtrip**: Can extract from JSON, modify, and write back without loss
4. **Utilities**: Three methods in `DocValUtil`
   - `extract<T>()`: Read from JSON object
   - `toObject<T>()`: Convert to JSON object (now USED in write path)
   - `create<T>()`: Create DocVal wrapper

### Error Handling Flow
```
Read Error Flow:
  JsonFile.readJson() throws → Caught → Wrapped in WorkspaceConfigError
  Validation fails → Direct WorkspaceConfigError
  DocValUtil.extract() throws → Caught → Wrapped in WorkspaceConfigError

Write Error Flow:
  JsonFile.writeJson() throws → Caught → Wrapped in WorkspaceConfigError
```

### File Format Details
The actual JSON file structure includes:
```json
{
  "_docFormat": "Keys ending in _doc describe their sibling key",
  "_doc": "Configuration of Thorg Workspace...",
  "vaults": { ... },
  "vaults_doc": "Defines vaults used by thorg workspace..."
}
```

But the TypeScript interface (`WorkspaceConfigData`) only exposes:
```typescript
{
  vaults: { ... }
}
```

This separation keeps the API clean while maintaining the self-documenting file format.

## Testing Insights

### DocValUtil Tests
- Tested all primitive types (string, number, boolean) plus objects and arrays
- Verified error messages include specific field names for debugging
- Tested roundtrip conversion (create → toObject → extract) - validates that `toObject()` works correctly

### WorkspaceConfigJson Integration Tests
- Used temp directories with proper cleanup (beforeAll/afterAll)
- Tested file formatting (2-space indentation preserved)
- Verified all required fields are validated on read
- Confirmed malformed JSON is properly caught and wrapped
- All tests still pass after refactoring write method

## Dependencies
- Depends on existing `JsonFile` class for JSON read/write operations
- Depends on `AbsoluteFilePath` for path handling
- Follows existing error handling patterns (ThorgBaseError, ValType)

## Code Organization Notes
- Placed DocVal in `asgard` because it's generic, reusable infrastructure
- Placed WorkspaceConfigJson in `core/config` because it's domain-specific
- Both locations follow existing patterns in the codebase

## Design Decisions (Post-Review)

### Why "Tolerant Reader, Strict Writer"?
- **Read**: Only validates essential fields (`_doc`, `vaults`, `vaults_doc`)
- **Read**: Does NOT validate `_docFormat` - allows old files to work
- **Write**: Always includes ALL fields including `_docFormat`
- **Rationale**: Postel's Law - "Be conservative in what you send, be liberal in what you accept"

### Why Not Separate Error Test Blocks?
Error-path tests use try-catch with multiple assertions because:
- Testing the SAME error condition from multiple angles
- Splitting would make tests harder to understand
- Guidelines are guidelines, not absolute rules
- Current approach is clearer for error validation

### Why Keep Redundant Length Check?
In `WorkspaceConfigError` constructor:
```typescript
if (resolvedPathString && resolvedPathString.length > 0)
```
- Matches existing `FileError` pattern
- Consistency > micro-optimization
- Defensive programming is fine

## Notes for Next Developer
- To add new fields to workspace_config.json:
  1. Update `WorkspaceConfigData` interface
  2. Add constants for new `_doc` values in `WorkspaceConfigConstants`
  3. Update `WorkspaceConfigJsonStructure` interface
  4. Modify `parseAndValidate()` to extract new field using `DocValUtil.extract()`
  5. Modify `write()` to include new field using `DocValUtil.toObject()`
  6. Add tests for new field

- VaultConfig is intentionally empty but defined as an interface (not type alias)
  to allow future extension without breaking changes

- The `toObject()` utility is now actively used - do not remove it

## No Deviations
Implementation followed the plan exactly with no hacks or workarounds needed. The iteration improved the code by eliminating duplication and making the pattern more consistent.

## Critical Evaluation of Feedback
Not all reviewer feedback was blindly accepted:
- ✅ Accepted: Using `toObject()` - improved DRY compliance
- ❌ Rejected: `_docFormat` validation - intentional design choice
- ❌ Rejected: Test restructuring - current structure is clearer
- ❌ Rejected: Redundant check removal - consistency matters
- ❌ Rejected: New ValType - would be over-engineering

This demonstrates critical thinking per CLAUDE.md principle: "NEVER do hacks/fragile/sketchy work" but also "Pareto's Principle" - don't over-engineer.
