# Implementation Planner: Public Context

## Feature: base64url-encoder

## Status: Revision 2 Complete

## Summary of Changes (Revision 2)

Addressed all critical feedback from the plan reviewer:

### Critical Issues Resolved

1. **DRY Violation Fixed**: Removed duplicated test vectors from TypeScript tests. TypeScript now imports test vectors directly from the compiled Kotlin/JS module (`ThorgKotlinMP-thorgCoreNodeJS`).

2. **Import Path Clarified**: Verified the import pattern works with existing infrastructure:
   - `tsconfig.json` already has `ThorgKotlinMP-thorgCoreNodeJS` path configured
   - `webpack.config.js` already has the alias configured
   - Import pattern: `import { com } from 'ThorgKotlinMP-thorgCoreNodeJS';`
   - Access: `com.thorg.core.shared.encoding.AsgardBase64UrlSpec.testVectors`

3. **Added Verification Step (Phase 4)**: Explicit step to build Kotlin/JS and verify the export appears in the `.d.ts` file before proceeding to TypeScript tests.

### Simplifications Applied (PARETO)

1. **TestVector Structure**: Changed from `data class TestVector` to `List<List<String>>` for cleaner JavaScript interop. This avoids exporting unnecessary methods (`copy()`, `hashCode()`, `equals()`) to TypeScript.

### Minor Corrections

1. **Build Command**: Fixed `compileKotlinJvm` to `compileKotlinJs` for generating JS artifacts.

## Key Decisions

| Decision | Rationale |
|----------|-----------|
| Place test vectors in `thorgCoreShared` | Exports automatically included in `ThorgKotlinMP-thorgCoreNodeJS` which is already configured |
| Use `List<List<String>>` for vectors | Cleaner JS interop than data class; produces `Array<Array<string>>` in TypeScript |
| Keep decode function | Both Kotlin and TypeScript implementations include decode for round-trip testing |

## Open Items

None - all questions from Revision 1 have been resolved:
- Import path: Resolved (use existing `ThorgKotlinMP-thorgCoreNodeJS`)
- Test vector structure: Resolved (use simple array of arrays)
- Need for decode: Included for completeness and round-trip testing

## Files to be Created/Modified

| File | Action |
|------|--------|
| `/source/libraries/kotlin-mp/thorgCoreShared/.../AsgardBase64UrlSpec.kt` | Create |
| `/source/libraries/kotlin-mp/asgardCore/.../AsgardBase64UrlEncoder.kt` | Create |
| `/source/libraries/kotlin-mp/asgardCore/.../AsgardBase64UrlEncoderTest.kt` | Create |
| `/source/app/thorg-vscode/thorg-core-shared-ts/.../AsgardBase64UrlEncoder.ts` | Create |
| `/source/app/thorg-vscode/thorg-core-shared-ts/.../AsgardBase64UrlEncoder.test.ts` | Create |
| `/source/app/thorg-vscode/thorg-core-shared-ts/.../encoding/index.ts` | Create |
| `/source/app/thorg-vscode/thorg-core-shared-ts/src/asgard/core/index.ts` | Update |

## Implementation Ready

Plan is ready for implementation. The implementer should follow the phases in order, with particular attention to Phase 4 (verification step) to confirm Kotlin/JS exports are visible before proceeding to TypeScript tests.
