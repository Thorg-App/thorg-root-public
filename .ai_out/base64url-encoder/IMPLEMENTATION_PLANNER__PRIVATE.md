# Implementation Planner: Private Context

## Feature: base64url-encoder

## Research Findings

### Kotlin/JS Module Structure (Verified)

Examined the actual codebase to understand import patterns:

1. **tsconfig.json** (line 19):
   ```json
   "ThorgKotlinMP-thorgCoreNodeJS": ["kotlin-libs/thorgCoreNodeJS/kotlin/ThorgKotlinMP-thorgCoreNodeJS"]
   ```

2. **webpack.config.js** (line 62):
   ```javascript
   'ThorgKotlinMP-thorgCoreNodeJS': path.resolve(__dirname, 'kotlin-libs/thorgCoreNodeJS')
   ```

3. **Existing usage** in `SandboxCommandGo.ts`:
   ```typescript
   import { asgard, com } from 'ThorgKotlinMP-thorgCoreNodeJS';
   ```

4. **`.d.ts` file structure**: Exports use nested namespaces like:
   ```typescript
   export declare namespace com.thorg.core.shared.sample { ... }
   ```

### Why thorgCoreShared instead of asgardCoreShared

The reviewer mentioned `asgardCoreShared`, but I chose `thorgCoreShared` because:
- `ThorgKotlinMP-thorgCoreNodeJS` is the configured import in TypeScript
- `thorgCoreNodeJS` depends on `thorgCoreShared` which depends on `asgardCoreShared`
- All exports bubble up to `thorgCoreNodeJS`
- Keeping test vectors in `thorgCoreShared` follows the existing namespace pattern (`com.thorg.core.shared.*`)

### Alternative Considered: asgardCoreShared

Could place in `asgardCoreShared` at `com.asgard.core.encoding.AsgardBase64UrlSpec`:
- Pro: Better namespacing (asgard = shared utilities)
- Con: Would need to verify exports still bubble up to `thorgCoreNodeJS`
- Decision: Stick with `thorgCoreShared` for simpler verification

### TestVector Simplification Rationale

Original plan used:
```kotlin
data class TestVector(val input: String, val expectedBase64Url: String)
```

Simplified to:
```kotlin
val testVectors: List<List<String>> = listOf(listOf("", ""), ...)
```

Benefits:
1. JavaScript output: `[["", ""], ["/", "Lw"], ...]` - trivially consumable
2. No extra methods exported (`copy`, `hashCode`, `equals`, `toString`)
3. Simpler type in `.d.ts`: `testVectors: Array<Array<string>>`

Trade-off: Less type-safe in Kotlin (indices instead of named properties)
Mitigation: Test vectors are static data, not runtime-manipulated objects

## Potential Issues to Watch

1. **List<List<String>> JS Export**: Need to verify this exports as `Array<Array<string>>` not some Kotlin-specific type. Verification in Phase 4 will catch this.

2. **thorgCoreShared has JS target**: Need to verify `thorgCoreShared` uses `buildlogic.kotlin-multiplatform-with-js` plugin. If not, will need to add JS target or move to a module that has it.

3. **@OmniExport on object with property**: Verify that `@OmniExport` on an `object` with a `val` property correctly exports both the object and its property to JS.

## Notes for Future Reference

- The copy script uses Gradle task `copyKotlinJsLibsToVsc` which handles both `thorgCoreShared` and `thorgCoreNodeJS`
- Changes to test vectors require: Kotlin build -> copy_kotlin_js_libs_to_vsc.sh -> TypeScript tests
- The `.d.ts` file is auto-generated and serves as the contract between Kotlin/JS and TypeScript
