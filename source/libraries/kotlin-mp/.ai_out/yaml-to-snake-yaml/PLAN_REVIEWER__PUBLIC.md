# Plan Review: Switch from yamlkt to SnakeYAML

## Executive Summary

**VERDICT: APPROVED WITH MINOR REVISIONS**

The plan is technically sound, well-structured, and properly addresses the failing test case (YAML with colons in values). The architecture maintains clean separation between platform-independent types and JVM-specific implementation. However, there are a few critical issues regarding boolean/number handling that must be addressed, and some simplification opportunities that would improve the implementation.

The plan demonstrates good adherence to PARETO's principle by focusing on the specific problem (yamlkt's inability to parse colons in values) without over-engineering the solution. The risk analysis is thorough and mitigations are appropriate.

---

## Critical Issues (BLOCKERS)

### Issue 1: Boolean Handling Loss in Conversion

**Problem:** The plan's `toInternalYamlElement()` function (line 97-108) has a logic flaw that will break boolean handling:

```kotlin
is Boolean -> InternalYamlLiteral(this)  // Line 105 - this won't compile!
```

**Impact:**
- This code won't compile because `InternalYamlLiteral(value: Boolean)` constructor expects a Boolean, but the conversion stores everything as strings
- The existing test suite expects booleans to be preserved (see `YamlUtilTest.kt` line 48-49: `YamlLiteral("true").toInternalYamlElement() shouldBe InternalYamlLiteral(true)`)
- Current yamlkt implementation explicitly handles "true"/"false" string conversion to boolean `InternalYamlLiteral`

**Recommendation:**
```kotlin
fun Any?.toInternalYamlElement(): InternalYamlElement = when (this) {
    null -> InternalYamlNull
    is Map<*, *> -> InternalYamlMap(
        this.entries.associate { (k, v) ->
            InternalYamlLiteral(k.toString()) to v.toInternalYamlElement()
        }
    )
    is List<*> -> InternalYamlList(this.map { it.toInternalYamlElement() })
    is Boolean -> InternalYamlLiteral(this)  // ✅ Correct - uses Boolean constructor
    is Number -> InternalYamlLiteral(this.toString())  // Convert to string
    else -> InternalYamlLiteral(this.toString())
}
```

**Why this matters:** SnakeYAML automatically converts YAML boolean literals (`true`, `false`) to `Boolean` objects, not strings. The conversion function must handle this correctly.

---

### Issue 2: Number Type Coercion Behavior Change Not Fully Analyzed

**Problem:** The plan mentions (Risk 2, line 284) that "SnakeYAML automatically converts numeric strings to numbers" and claims the mitigation is to "store everything as strings in InternalYamlLiteral". However, the proposed code contradicts this:

```kotlin
is Number -> InternalYamlLiteral(this.toString())  // Converting back to string
```

**Impact:**
- Current yamlkt behavior: `"123"` in YAML stays as string `"123"` in `InternalYamlLiteral`
- SnakeYAML behavior: `123` (unquoted) in YAML becomes `Integer` object, then converted back to string `"123"`
- Quoted numbers: `"123"` stays as string `"123"`
- This is actually **correct behavior** for YAML spec, but different from yamlkt's behavior

**Recommendation:**
1. **Accept this behavior change** - it's YAML spec-compliant
2. Update the test expectations in `YamlMapperDefaultTest.kt`:
   - Line 96: `(testMap.value[InternalYamlLiteral("value")] as InternalYamlLiteral).value shouldBe "123"` expects string `"123"`, which should still work
   - Verify all tests handle numeric values correctly
3. **Document this behavior change** explicitly: SnakeYAML follows YAML 1.1 spec where unquoted numbers are typed

**Alternative (if strict backward compatibility needed):**
- Configure SnakeYAML to disable type inference: `SafeConstructor` with custom type resolution
- This adds complexity and violates PARETO - **NOT RECOMMENDED** unless there's a compelling reason

---

### Issue 3: Missing Step - Verify YamlUtil.toPrimitiveMap() Usage

**Problem:** The plan mentions (Step 6, line 253) checking if `toPrimitiveMap()` is needed but doesn't provide a clear decision path.

**Impact:**
- Grep shows `toPrimitiveMap()` is only used in its own test file
- If unused, we're leaving dead code in the codebase (violates KISS)
- If used elsewhere (not found in search), removing it would break things

**Recommendation:**
1. Confirm `toPrimitiveMap()` has **zero usage** outside tests (grep results suggest this)
2. **DELETE** `YamlUtilTest.kt` entirely (as suggested in Step 5, Option A)
3. **DELETE** `toPrimitiveMap()` function from `YamlUtil.kt`
4. **MOVE** only the conversion functions (`toInternalYamlElement()`, `toYamlKtElement()`) to `jvmMain` - but wait, these are yamlkt-specific and won't be needed with SnakeYAML!

**Actually - Simpler approach:**
Since `YamlUtil.kt` only contains yamlkt conversion functions and `toPrimitiveMap()`:
- **DELETE** entire `YamlUtil.kt` file (it becomes obsolete)
- **DELETE** entire `YamlUtilTest.kt` file
- **CREATE** new `SnakeYamlConverter.kt` with SnakeYAML-specific conversions

This is cleaner and avoids the confusing "move then keep unused code" path.

---

## Major Concerns (STRONG recommendations)

### Concern 1: Serialization Output Format Testing Strategy Too Fragile

**Current approach:** Line 40 in test expects exact string match:
```kotlin
yaml shouldBe "name: test\nvalue: 123"
```

**Why this is problematic:**
- SnakeYAML may produce slightly different formatting (trailing newlines, spacing, quoting)
- Risk 1 (line 279) acknowledges this but doesn't provide concrete solution
- The DumperOptions configuration (line 210-213) may not match yamlkt's output exactly

**Suggestion:**
1. **Keep the exact match test initially** to verify format consistency
2. **Be prepared to adjust** the expected string based on SnakeYAML's actual output
3. **Consider** adding a round-trip test instead:
   ```kotlin
   it("should serialize and deserialize without data loss") {
       val original = InternalYamlMap(...)
       val yaml = yamlMapper.toYamlString(original)
       val roundTrip = yamlMapper.fromYamlString(yaml)
       roundTrip shouldBe original
   }
   ```
   This is more robust and focuses on correctness over format matching

**Alternative:** Update the exact match tests to match SnakeYAML's format after observing actual output. This is pragmatic and acceptable.

---

### Concern 2: Unclear Handling of SnakeYAML Version Selection

**Current approach:** Line 42 specifies `snakeyaml = "2.2"`

**Why this matters:**
- SnakeYAML 2.x is a recent major version (released 2023)
- Breaking changes from 1.x series
- Version 2.2 is latest stable (good choice)
- No justification in plan for why 2.2 vs other versions

**Suggestion:**
- **Document** in code comment why version 2.2 was chosen
- Add to `gradle/libs.versions.toml` with comment:
  ```toml
  # SnakeYAML 2.2 - Latest stable, needed for correct colon handling in values
  # Do not downgrade to 1.x - different API
  snakeyaml = "2.2"
  ```

---

### Concern 3: Test Mocking Strategy Needs Clarification

**Current approach:** Line 224 mentions updating mocking for SnakeYAML's `Yaml` class

**Why this is problematic:**
- The existing test (line 66-83 in YamlMapperDefaultTest.kt) mocks `Yaml.encodeToString()`
- SnakeYAML uses `Yaml.dump()` (different method signature)
- Mock setup needs to change:
  ```kotlin
  every { yamlMock.dump(any<Map<*, *>>()) } throws IOException(...)
  ```

**Suggestion:**
- Explicitly document the mock change in the plan
- Consider if this mock test adds value - mocking external libraries can be fragile
- **Alternative:** Replace with integration test that uses real SnakeYAML but tests error handling through malformed input

---

## Simplification Opportunities (PARETO)

### Opportunity 1: Eliminate YamlUtil.kt Entirely

**Current approach:** Step 2 (line 60) moves `YamlUtil.kt` from commonMain to jvmMain

**Simpler alternative:**
- **DELETE** `YamlUtil.kt` entirely (it's yamlkt-specific)
- **DELETE** `YamlUtilTest.kt` entirely
- **CREATE** only `SnakeYamlConverter.kt` with new functions

**Value:** Cleaner codebase, no dead code, no confusing "moved but unused" files

**Cost saved:** Avoids cognitive load of "why is this yamlkt code still here?"

---

### Opportunity 2: Simplify Dependency Cleanup Decision

**Current approach:** Step 6 (line 245) has complex analysis of where to remove yamlkt

**Simpler alternative:**
1. Remove yamlkt from `asgardCore/commonMain` (after deleting YamlUtil.kt)
2. Check if other modules import it: `grep -r "import net.mamoe.yamlkt" thorgCore/ thorgCoreTestTools/ thorgSandbox/`
3. If no imports found → remove from all build files
4. If imports found → investigate and fix

**Value:** Clear, step-by-step decision tree

**Cost saved:** Reduces analysis paralysis, makes implementation path obvious

---

### Opportunity 3: Combine Verification Steps

**Current approach:** Multiple grep commands and checks scattered through Steps 5-6

**Simpler alternative:** Add a verification checklist in one place:

**Pre-implementation verification:**
```bash
# 1. Find all yamlkt imports
grep -r "import net.mamoe.yamlkt" asgardCore/ thorgCore/ thorgCoreTestTools/ thorgSandbox/

# 2. Find all toPrimitiveMap usages
grep -r "toPrimitiveMap" asgardCore/ thorgCore/ thorgCoreTestTools/ thorgSandbox/

# 3. List files to be deleted
# - YamlUtil.kt
# - YamlUtilTest.kt
```

**Value:** Single command set to run before starting, clear go/no-go decision

---

## Minor Suggestions (Optional improvements)

### Suggestion 1: Add Explicit SnakeYAML Configuration Documentation

The `createDefaultYaml()` companion function (line 209-215) configures DumperOptions. Add KDoc:

```kotlin
/**
 * Creates SnakeYAML instance configured to match expected output format.
 *
 * Configuration:
 * - BLOCK style: Multi-line format (not inline)
 * - Indent: 2 spaces (matches yamlkt default)
 */
private fun createDefaultYaml(): Yaml { ... }
```

### Suggestion 2: Consider Adding SnakeYAML Configuration for YAML Version

SnakeYAML supports YAML 1.1 and 1.2. Consider explicitly setting:

```kotlin
val options = DumperOptions().apply {
    defaultFlowStyle = DumperOptions.FlowStyle.BLOCK
    indent = 2
    yamlDirective = true  // Optional: emit YAML version directive
}
```

This is a **nice-to-have**, not necessary for solving the immediate problem.

### Suggestion 3: Add Comment About Failing Test in Code

When modifying `YamlMapperDefault.kt`, add a comment referencing the issue:

```kotlin
/**
 * YamlMapper implementation using SnakeYAML.
 *
 * Switched from yamlkt to SnakeYAML to properly handle YAML values
 * containing colons (e.g., git URLs like git@github.com:user/repo.git).
 */
class YamlMapperDefault( ... )
```

This helps future maintainers understand the "why" of the library choice.

---

## Strengths

### Strength 1: Clean Architecture Preservation
The plan correctly identifies that `InternalYamlElement` types should remain in `commonMain` (line 16-19). This maintains platform independence and follows Kotlin MP best practices.

### Strength 2: Comprehensive Risk Analysis
The risk section (lines 276-297) is thorough and identifies real concerns (format differences, type coercion, null handling). Each risk has a mitigation strategy.

### Strength 3: Clear File Modification Summary
The table (lines 299-312) provides an excellent at-a-glance view of all changes. This is exactly what an implementer needs.

### Strength 4: Appropriate Use of SnakeYAML for JVM-Only Context
The plan correctly recognizes that `YamlMapperDefault` is already JVM-only (line 7), so using JVM-only SnakeYAML is architecturally sound.

### Strength 5: Test-Driven Approach
The plan starts with the failing test (line 99 in YamlMapperDefaultTest.kt) and builds the solution around making it pass. This is the right approach.

### Strength 6: Appropriate Scoping (PARETO)
The plan doesn't try to solve other YAML problems or add new features. It focuses solely on fixing the colon parsing issue. This is excellent scope control.

---

## Questions for Clarification

### #QUESTION_FOR_HUMAN: Are there any production systems currently using YamlMapperDefault?

If yes, we need to be extra careful about type coercion behavior changes (numbers, booleans). If no, we have more freedom to accept YAML-spec-compliant behavior.

### #QUESTION_FOR_HUMAN: Is there a preference for strict backward compatibility vs YAML spec compliance?

Specifically: Should `123` (unquoted) in YAML be treated as number-then-stringified or as string? SnakeYAML will type it as a number per YAML spec, then we stringify it. This is technically correct but different from yamlkt.

---

## Verdict

**Status: APPROVED WITH MINOR REVISIONS**

### Must Address Before Implementation:
1. ✅ Fix boolean handling in `toInternalYamlElement()` (Critical Issue 1)
2. ✅ Clarify and document number type coercion behavior (Critical Issue 2)
3. ✅ Decide on YamlUtil.kt deletion vs move (Critical Issue 3) - Recommend: DELETE entirely
4. ✅ Update mock test strategy for SnakeYAML (Major Concern 3)

### Should Consider:
- Simplify by deleting YamlUtil.kt entirely instead of moving
- Add round-trip tests for robustness
- Document SnakeYAML version choice

### Can Proceed With:
- The overall architecture (excellent)
- The SnakeYAML conversion approach (sound)
- The risk mitigation strategies (adequate)
- The testing strategy (needs minor adjustments but fundamentally correct)

**Bottom line:** This is a well-thought-out plan that solves the right problem in the right way. The critical issues are minor code-level fixes, not architectural problems. Once the boolean/number handling is clarified and the YamlUtil cleanup path is simplified, this is ready for implementation.

---

## Recommended Modified Implementation Order

1. **Verify and cleanup:**
   - Confirm `toPrimitiveMap()` is unused outside tests
   - Confirm yamlkt is not imported in thorg* modules

2. **Add dependency:**
   - Add SnakeYAML to gradle/libs.versions.toml
   - Add SnakeYAML to asgardCore jvmMain

3. **Create new converter:**
   - Create `SnakeYamlConverter.kt` with **corrected** conversion functions

4. **Update YamlMapperDefault:**
   - Switch to SnakeYAML implementation
   - Update imports

5. **Update tests:**
   - Update `YamlMapperDefaultTest.kt` imports and mocking
   - Run tests, adjust expected strings if needed

6. **Cleanup:**
   - DELETE `YamlUtil.kt` (entire file)
   - DELETE `YamlUtilTest.kt` (entire file)
   - Remove yamlkt from asgardCore/commonMain dependencies
   - Remove yamlkt from other modules if unused

7. **Verify:**
   - Run full test suite
   - Verify failing test now passes
   - Verify build succeeds

This order minimizes risk by creating new code before deleting old code, allowing for easy rollback if needed.
