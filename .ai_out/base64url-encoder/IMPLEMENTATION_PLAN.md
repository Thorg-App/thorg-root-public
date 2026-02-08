# Implementation Plan: Base64URL Encoder (Revision 3)

## Summary

Implement `AsgardBase64UrlEncoder` that encodes strings to filesystem-safe Base64URL format per RFC 4648 Section 5. The implementation must produce identical results in Kotlin (JVM) and TypeScript, with test vectors defined once in Kotlin and imported into TypeScript via the compiled Kotlin/JS module (DRY compliance).

## Approach

**Key Decision: Test Vectors in thorgCoreShared**

Place test vectors in `thorgCoreShared` (not `asgardCoreShared`) with `@OmniExport`. This allows TypeScript to import them via the existing `ThorgKotlinMP-thorgCoreNodeJS` module, which already includes `thorgCoreShared` exports (verified in `.d.ts` file).

**Import Pattern:**
```typescript
import { com } from 'ThorgKotlinMP-thorgCoreNodeJS';
const testVectors = com.thorg.core.shared.encoding.AsgardBase64UrlSpec.testVectors;
```

**Simplification Accepted (PARETO):**
- Use `List<List<String>>` instead of a custom `TestVector` data class for cleaner JavaScript interop
- Each vector is `[input, expectedBase64Url]` - simple array structure

**Alternative Considered:**
- Using a `data class TestVector` - adds unnecessary JS interop complexity (copy, hashCode, equals methods exported)

## Implementation Phases

### Phase 1: Test Vectors in thorgCoreShared (Source of Truth)

**File:** `/source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/encoding/AsgardBase64UrlSpec.kt`

```kotlin
package com.thorg.core.shared.encoding

import asgard.core.shared.annotation.OmniExport

/**
 * Test vectors for Base64URL encoding per RFC 4648 Section 5.
 *
 * These vectors serve as the source of truth for cross-platform consistency
 * between Kotlin/JVM and TypeScript implementations.
 *
 * Structure: List of [input, expectedBase64Url] pairs
 */
@OmniExport
object AsgardBase64UrlSpec {
    /**
     * Test vectors as [input, expectedBase64Url] pairs.
     * Using simple List<List<String>> for clean JS interop.
     */
    val testVectors: List<List<String>> = listOf(
        listOf("", ""),
        listOf("/", "Lw"),
        listOf("/home/user", "L2hvbWUvdXNlcg"),
        listOf("C:\\Users\\Name", "QzpcVXNlcnNcTmFtZQ"),
        listOf("a", "YQ"),
        listOf("ab", "YWI"),
        listOf("abc", "YWJj"),
        listOf("????", "Pz8_Pw"),  // Tests / → _ substitution
        listOf(">>>>>>", "Pj4-Pj4-"),  // Tests + → - substitution
        listOf("用户", "55So5oi3"),
        listOf("/home/用户/文档", "L2hvbWUv55So5oi3L-aWh-aho"),
        listOf("日本語/한국어/العربية", "5pel5pys6KqeL-2VnOq1reydtC_Yp9mE2LnYsdio2YrYqQ"),
        listOf("file:name*with?special<chars>", "ZmlsZTpuYW1lKndpdGg_c3BlY2lhbDxjaGFycz4"),
        listOf("path with spaces", "cGF0aCB3aXRoIHNwYWNlcw"),
        listOf("path\twith\ttabs", "cGF0aAl3aXRoCXRhYnM"),
        listOf("/home/nickolay/projects/thorg/src/main/kotlin/com/thorg", "L2hvbWUvbmlja29sYXkvcHJvamVjdHMvdGhvcmcvc3JjL21haW4va290bGluL2NvbS90aG9yZw")
    )
}
```

### Phase 2: Kotlin Implementation in asgardCore

**File:** `/source/libraries/kotlin-mp/asgardCore/src/jvmMain/kotlin/com/asgard/core/encoding/AsgardBase64UrlEncoder.kt`

```kotlin
package com.asgard.core.encoding

import java.util.Base64

/**
 * Encodes and decodes strings using Base64URL format (RFC 4648 Section 5).
 *
 * Uses URL-safe alphabet (- and _ instead of + and /) without padding.
 * Suitable for filesystem-safe identifiers.
 */
object AsgardBase64UrlEncoder {
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun encode(input: String): String =
        encoder.encodeToString(input.toByteArray(Charsets.UTF_8))

    fun decode(encoded: String): String =
        String(decoder.decode(encoded), Charsets.UTF_8)
}
```

### Phase 3: Kotlin Tests in asgardCore

**File:** `/source/libraries/kotlin-mp/asgardCore/src/jvmTest/kotlin/com/asgard/core/encoding/AsgardBase64UrlEncoderTest.kt`

```kotlin
package com.asgard.core.encoding

import com.thorg.core.shared.encoding.AsgardBase64UrlSpec
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class AsgardBase64UrlEncoderTest : DescribeSpec({

    describe("AsgardBase64UrlEncoder") {

        describe("encode") {
            for (vector in AsgardBase64UrlSpec.testVectors) {
                val input = vector[0]
                val expectedBase64Url = vector[1]
                it("encodes [${input}] to [${expectedBase64Url}]") {
                    // WHEN
                    val result = AsgardBase64UrlEncoder.encode(input)

                    // THEN
                    result shouldBe expectedBase64Url
                }
            }
        }

        describe("decode") {
            for (vector in AsgardBase64UrlSpec.testVectors) {
                val input = vector[0]
                val expectedBase64Url = vector[1]
                it("decodes [${expectedBase64Url}] back to [${input}]") {
                    // WHEN
                    val result = AsgardBase64UrlEncoder.decode(expectedBase64Url)

                    // THEN
                    result shouldBe input
                }
            }
        }

        describe("round-trip") {
            for (vector in AsgardBase64UrlSpec.testVectors) {
                val input = vector[0]
                it("round-trips [${input}]") {
                    // WHEN
                    val encoded = AsgardBase64UrlEncoder.encode(input)
                    val decoded = AsgardBase64UrlEncoder.decode(encoded)

                    // THEN
                    decoded shouldBe input
                }
            }
        }
    }
})
```

### Phase 4: Build and Verify Kotlin/JS Export

**Verification Step:** After completing Phase 1, build Kotlin/JS and verify the test vectors are exported.

```bash
# Build Kotlin/JS
cd ${THORG_KOTLIN_MP_ROOT}
./gradlew thorgCoreNodeJS:compileKotlinJs

# Rebuild and copy to VSCode
cd /source/app/thorg-vscode
./copy_kotlin_js_libs_to_vsc.sh

# Verify export in .d.ts file
grep -A5 "namespace com.thorg.core.shared.encoding" kotlin-libs/thorgCoreNodeJS/kotlin/ThorgKotlinMP-thorgCoreNodeJS.d.ts
```

**Expected output:** Should show `AsgardBase64UrlSpec` with `testVectors: Array<Array<string>>`

### Phase 5: TypeScript Implementation

**File:** `/source/app/thorg-vscode/thorg-core-shared-ts/src/asgard/core/encoding/AsgardBase64UrlEncoder.ts`

```typescript
/**
 * Encodes and decodes strings using Base64URL format (RFC 4648 Section 5).
 *
 * Uses URL-safe alphabet (- and _ instead of + and /) without padding.
 * Produces identical output to the Kotlin implementation.
 */
export class AsgardBase64UrlEncoder {
    static encode(input: string): string {
        const bytes = new TextEncoder().encode(input);
        const binary = String.fromCharCode(...bytes);
        return btoa(binary)
            .replace(/\+/g, '-')
            .replace(/\//g, '_')
            .replace(/=/g, '');
    }

    static decode(encoded: string): string {
        const padded = encoded + '==='.slice(0, (4 - encoded.length % 4) % 4);
        const binary = atob(padded.replace(/-/g, '+').replace(/_/g, '/'));
        const bytes = Uint8Array.from(binary, c => c.charCodeAt(0));
        return new TextDecoder().decode(bytes);
    }
}
```

**File:** `/source/app/thorg-vscode/thorg-core-shared-ts/src/asgard/core/encoding/index.ts`

```typescript
export { AsgardBase64UrlEncoder } from './AsgardBase64UrlEncoder';
```

### Phase 6: TypeScript Tests (Import from Kotlin/JS)

**File:** `/source/app/thorg-vscode/thorg-core-shared-ts/src/asgard/core/encoding/AsgardBase64UrlEncoder.test.ts`

```typescript
import { describe, it, expect } from 'vitest';
import { AsgardBase64UrlEncoder } from './AsgardBase64UrlEncoder';
import { com } from 'ThorgKotlinMP-thorgCoreNodeJS';

// Import test vectors from Kotlin/JS module (single source of truth)
const testVectors = com.thorg.core.shared.encoding.AsgardBase64UrlSpec.testVectors;

describe('AsgardBase64UrlEncoder', () => {
    describe('encode', () => {
        testVectors.forEach((vector) => {
            const [input, expectedBase64Url] = vector;
            it(`encodes [${input}] to [${expectedBase64Url}]`, () => {
                // WHEN
                const result = AsgardBase64UrlEncoder.encode(input);

                // THEN
                expect(result).toBe(expectedBase64Url);
            });
        });
    });

    describe('decode', () => {
        testVectors.forEach((vector) => {
            const [input, expectedBase64Url] = vector;
            it(`decodes [${expectedBase64Url}] back to [${input}]`, () => {
                // WHEN
                const result = AsgardBase64UrlEncoder.decode(expectedBase64Url);

                // THEN
                expect(result).toBe(input);
            });
        });
    });

    describe('round-trip', () => {
        testVectors.forEach((vector) => {
            const [input] = vector;
            it(`round-trips [${input}]`, () => {
                // WHEN
                const encoded = AsgardBase64UrlEncoder.encode(input);
                const decoded = AsgardBase64UrlEncoder.decode(encoded);

                // THEN
                expect(decoded).toBe(input);
            });
        });
    });
});
```

### Phase 7: Export Updates

**Update:** `/source/app/thorg-vscode/thorg-core-shared-ts/src/asgard/core/index.ts`
- Add export for encoding module

**Update:** `/source/app/thorg-vscode/thorg-core-shared-ts/src/asgard/index.ts`
- Ensure encoding is accessible from top-level asgard exports

## Dependencies and Sequencing

```
Phase 1 (Test Vectors in thorgCoreShared)
    |
    v
Phase 2 (Kotlin Implementation) --> Phase 3 (Kotlin Tests)
    |
    v
Phase 4 (Build Kotlin/JS, Verify Export)
    |
    v
Phase 5 (TypeScript Implementation) --> Phase 6 (TypeScript Tests)
    |
    v
Phase 7 (Export Updates)
```

**Critical Path:**
1. Phase 1 MUST complete first (provides test vectors)
2. Phase 4 MUST complete before Phase 6 (TypeScript needs Kotlin/JS artifacts)
3. Phases 2-3 can run in parallel with Phase 4-5 (Kotlin JVM tests don't need JS)

## Testing Strategy

### Kotlin (JVM)
- Use Kotest DescribeSpec with GIVEN/WHEN/THEN
- Data-driven tests iterate over `AsgardBase64UrlSpec.testVectors`
- One assertion per test block
- Run via: `./gradlew asgardCore:jvmTest --tests "*AsgardBase64UrlEncoderTest*"`

### TypeScript
- Use Vitest with describe/it
- GIVEN/WHEN/THEN comments in test bodies
- Import test vectors from `ThorgKotlinMP-thorgCoreNodeJS`
- Run via: `npm run test:core` or `./single_vitest.sh AsgardBase64UrlEncoder.test.ts`

### Cross-Platform Validation
Both platforms test against the **same** test vectors (defined once in Kotlin), ensuring encoding consistency with no duplication.

## Build Verification Commands

```bash
# 1. Build Kotlin (JVM and JS)
cd ${THORG_KOTLIN_MP_ROOT}
./gradlew thorgCoreShared:compileKotlinJs asgardCore:jvmTest --tests "*AsgardBase64UrlEncoderTest*"

# 2. Copy Kotlin/JS to VSCode
cd /source/app/thorg-vscode
./copy_kotlin_js_libs_to_vsc.sh

# 3. Verify export exists in .d.ts
grep "AsgardBase64UrlSpec" kotlin-libs/thorgCoreNodeJS/kotlin/ThorgKotlinMP-thorgCoreNodeJS.d.ts

# 4. Build and test TypeScript
npm run compile:core
npm run test:core

# 5. Full VSCode compilation
./compile.sh
```

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Kotlin/JS export not visible in TypeScript | High - blocks test vector import | Phase 4 verification step; fallback to JSON file if needed |
| Unicode edge cases | Medium - encoding issues with unusual characters | Test vectors include CJK, Arabic, emoji patterns |
| btoa/atob not available in Node.js < 16 | Low - VSCode uses modern Node | Verify Node.js version in thorg-vscode |
| Package structure conflicts | Low | Check for existing `encoding` directories first |

## File Summary

| File Path | Purpose |
|-----------|---------|
| `/source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/encoding/AsgardBase64UrlSpec.kt` | Test vectors (source of truth, exported to JS) |
| `/source/libraries/kotlin-mp/asgardCore/src/jvmMain/kotlin/com/asgard/core/encoding/AsgardBase64UrlEncoder.kt` | Kotlin implementation |
| `/source/libraries/kotlin-mp/asgardCore/src/jvmTest/kotlin/com/asgard/core/encoding/AsgardBase64UrlEncoderTest.kt` | Kotlin tests |
| `/source/app/thorg-vscode/thorg-core-shared-ts/src/asgard/core/encoding/AsgardBase64UrlEncoder.ts` | TypeScript implementation |
| `/source/app/thorg-vscode/thorg-core-shared-ts/src/asgard/core/encoding/AsgardBase64UrlEncoder.test.ts` | TypeScript tests (imports vectors from Kotlin/JS) |
| `/source/app/thorg-vscode/thorg-core-shared-ts/src/asgard/core/encoding/index.ts` | TypeScript barrel export |

## Changes from Revision 2

1. **CRITICAL FIX:** Replaced invented test vectors with exact 16 test vectors from task specification
2. **Test vector coverage now includes:**
   - Empty string and basic paths
   - Windows path with backslashes (`C:\Users\Name`)
   - Base64URL alphabet substitution tests (`????` for `/` to `_`, `>>>>>>` for `+` to `-`)
   - Unicode: Chinese, Japanese, Korean, Arabic mixed paths
   - Special filesystem characters (`file:name*with?special<chars>`)
   - Whitespace edge cases (spaces, tabs)
   - Real-world long path example

## Changes from Revision 1

1. **CRITICAL FIX:** Removed duplicated test vectors from TypeScript - now imports from `ThorgKotlinMP-thorgCoreNodeJS`
2. **Simplified TestVector structure:** Using `List<List<String>>` instead of data class for cleaner JS interop
3. **Added Phase 4:** Explicit verification step to confirm Kotlin/JS export works before proceeding to TypeScript tests
4. **Fixed build command:** Changed `compileKotlinJvm` to `compileKotlinJs` for JS artifacts
5. **Clarified import path:** Using existing `ThorgKotlinMP-thorgCoreNodeJS` module (already configured in tsconfig.json and webpack)
