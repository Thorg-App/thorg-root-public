# Plan Review: Base64URL Encoder (Revision 2)

## Executive Summary

The revised plan correctly addresses the DRY violation from the previous review - TypeScript now imports test vectors from Kotlin/JS instead of duplicating them. However, the plan introduces **incorrect test vectors** that do not match the task specification. The task explicitly provided 17 test vectors including critical edge cases that produce `-` and `_` characters, but the plan substitutes 14 different vectors missing these important cases.

## Critical Issues (BLOCKERS)

### 1. Test Vectors Do Not Match Task Specification

- **Issue:** The plan (Phase 1, lines 51-66) uses different test vectors than those explicitly provided in the task specification:

  **Task provided (17 vectors, including):**
  ```kotlin
  "????" to "Pz8_Pw",           // Critical: produces '_' character
  ">>>>>>" to "Pj4-Pj4-",       // Critical: produces '-' character
  "C:\\Users\\Name" to "QzpcVXNlcnNcTmFtZQ",
  "/home/nickolay/projects/thorg/src/main/kotlin/com/thorg" to "L2hvbWUvbmlja29sYXkvcHJvamVjdHMvdGhvcmcvc3JjL21haW4va290bGluL2NvbS90aG9yZw",
  ```

  **Plan uses (14 vectors, including):**
  ```kotlin
  "hello world" to "aGVsbG8gd29ybGQ",  // Not in task
  "test/path+name" to "dGVzdC9wYXRoK25hbWU",  // Not in task
  ```

- **Impact:** The two vectors `"????"` and `">>>>>>"` are essential - they test the Base64URL-specific character substitutions (`+` becomes `-`, `/` becomes `_`). Without these, the implementation could fail silently on the core RFC 4648 Section 5 requirements.

- **Recommendation:** Replace the invented test vectors with the exact vectors from the task specification:
  ```kotlin
  val testVectors: List<List<String>> = listOf(
      listOf("", ""),
      listOf("/", "Lw"),
      listOf("/home/user", "L2hvbWUvdXNlcg"),
      listOf("C:\\Users\\Name", "QzpcVXNlcnNcTmFtZQ"),
      listOf("a", "YQ"),
      listOf("ab", "YWI"),
      listOf("abc", "YWJj"),
      listOf("????", "Pz8_Pw"),
      listOf(">>>>>>", "Pj4-Pj4-"),
      listOf("...", "..."),  // Continue with all 17 vectors from task
  )
  ```

## Major Concerns

None - the DRY architecture is now correct.

## Simplification Opportunities (PARETO)

No new simplification opportunities - the previous suggestions were incorporated.

## Minor Suggestions

1. **Test vector source comment:** Add a comment in `AsgardBase64UrlSpec.kt` noting these vectors were provided in the task specification (not invented), so future maintainers know the source of truth.

## Strengths

1. **DRY Compliance Achieved:** TypeScript tests now import from `ThorgKotlinMP-thorgCoreNodeJS` (Phase 6, line 222). The critical blocker from revision 1 is resolved.

2. **Verification Step Added:** Phase 4 includes explicit verification that the Kotlin/JS export works before proceeding to TypeScript tests.

3. **Simplified Data Structure:** Using `List<List<String>>` for cleaner JavaScript interop as suggested.

4. **Clear Dependency Sequencing:** The phase diagram (lines 277-291) correctly shows the build order dependencies.

5. **Correct Build Commands:** Fixed `compileKotlinJvm` to `compileKotlinJs` for JS artifact generation.

## Verdict

- [ ] APPROVED
- [ ] APPROVED WITH MINOR REVISIONS
- [x] NEEDS REVISION
- [ ] REJECTED

**Reason:** The test vectors in the plan do not match the task specification. This is a documentation fidelity issue - the task explicitly provided 17 vectors and those exact vectors should be used. The vectors `"????"` and `">>>>>>"` are particularly important as they are the only vectors that produce the `-` and `_` characters unique to Base64URL encoding.

**Required Changes:**

1. Replace test vectors in Phase 1 with the exact 17 vectors from the task specification:
   ```kotlin
   listOf("", ""),
   listOf("/", "Lw"),
   listOf("/home/user", "L2hvbWUvdXNlcg"),
   listOf("C:\\Users\\Name", "QzpcVXNlcnNcTmFtZQ"),
   listOf("a", "YQ"),
   listOf("ab", "YWI"),
   listOf("abc", "YWJj"),
   listOf("????", "Pz8_Pw"),
   listOf(">>>>>>", "Pj4-Pj4-"),
   listOf("...", "55So5oi3"),  // And all remaining vectors...
   ```

**Note:** This revision successfully addressed the critical DRY blocker from the previous review. The remaining issue is straightforward to fix - simply use the exact vectors from the task specification.
