# PLANNER Private Reasoning: new-note-operations

## Pattern Analysis: VisitHistoryOperations

### What I Learned
1. **File Structure**:
   - Interface in `server/controller/thorg/api/`
   - Implementation in `server/controller/thorg/impl/`
   - Request objects in `serverInterface/data/request/{feature}/`
   - Response objects would be in `serverInterface/data/response/{feature}/` (though VisitHistory has no response)

2. **URL Constants Pattern**:
   ```kotlin
   class FeatureName {
     companion object {
       const val PATH = "/feature-name"
     }
     class Suffix {
       companion object {
         const val OPERATION_NAME = "/operation-name"
       }
     }
   }
   ```

3. **Interface Pattern**:
   ```kotlin
   @Post(uri = Constants.PATH, produces = [MediaType.APPLICATION_JSON])
   suspend fun operationName(@Body request: RequestType): ResponseType
   ```

4. **Controller Pattern**:
   ```kotlin
   @Controller(Constants.PATH)
   class ControllerFeature(
     private val thorgKernel: ThorgKernel,
     outFactory: OutFactory
   ) : FeatureOperations {
     private val out: Out = outFactory.getOutForClass(ControllerFeature::class)
     
     override suspend fun operationName(request: RequestType) = 
       withRequestContext(out) {
         // implementation
       }
   }
   ```

5. **Request/Response Classes**:
   - Must be `@Serializable` and `@Serdeable`
   - Should implement `AsgardSerializable` for request objects
   - Data classes with clear field names

## Key Decisions Made

### 1. API Object Design
**Decision**: Create `VaultChoiceApiReply` instead of reusing `Vault`

**Reasoning**:
- `Vault` interface has `Directory` and `File` properties
- These are file system objects, not suitable for JSON serialization
- API layer should be minimal and explicit
- Only need `name` and `path` strings

**Alternative Considered**: 
- Reuse `Vault` directly - Rejected due to File/Directory serialization issues
- Use Vault and create custom serializer - Over-engineering for this simple use case

### 2. HTTP Method
**Decision**: POST with @Body

**Reasoning**:
- Follows existing pattern (VisitHistoryOperations)
- Consistency > semantic correctness in this codebase
- User already clarified this is acceptable approach

**Alternative Considered**:
- GET with query parameters - More semantically correct but breaks pattern

### 3. URL Structure
**Decision**: `/new-note/vault-choices`

**Reasoning**:
- Consistent with existing patterns (`/visit-history/*`, `/notes/*`)
- Clear and descriptive
- Matches feature name structure

### 4. Request Object Name
**Decision**: `GetVaultChoicesForNewNoteApiRequest`

**Reasoning**:
- Descriptive and clear about purpose
- Follows pattern of operation-focused naming
- "ForNewNote" clarifies context (vs. general vault choices)

## Testing Strategy Reasoning

### Unit Test
- Mock ThorgKernel
- Verify correct method calls
- Fast execution, no real kernel needed

### Integration Test
- Use ThorgKernelDescribeSpec
- Test actual backend logic integration
- Verify end-to-end flow
- Guard with `isIntegTestEnabled()`

## Potential Issues & Mitigations

### Issue 1: Vault Serialization
**Mitigation**: Use dedicated API reply object with only serializable fields

### Issue 2: Test Data Setup
**Mitigation**: Use `TestNoteFactory` from ThorgKernelDescribeSpec

### Issue 3: Async Event Processing
**Mitigation**: Call `kernel.awaitZeroOutstandingEventsWithoutDelay()` in tests

## Validation Checklist
- ✅ Follows VisitHistoryOperations pattern exactly
- ✅ Proper module structure (thorgServer)
- ✅ Naming conventions from CLAUDE.md
- ✅ Testing standards (ThorgKernelDescribeSpec for integration)
- ✅ Structured logging (Out from OutFactory)
- ✅ Request context handling (withRequestContext)
- ✅ @Serdeable annotation on API objects
- ✅ Proper URL constant structure

## Simplicity Analysis (PARETO Check)

**80% Value Delivered By**:
1. Basic API endpoint that calls existing backend logic
2. Minimal request/response objects
3. Standard controller pattern
4. Basic integration test

**20% Complexity Avoided**:
- Custom serializers
- Complex error handling
- Advanced validation
- Multiple response formats

**Conclusion**: This plan is appropriately simple and follows PARETO principle.

---

## ITERATION 1: Review Feedback and Corrections

### Feedback Analysis

**Issue 1: ServerInterfaceConstants Namespace**
- **Valid**: ✅ YES - This is a structural correctness issue
- **Severity**: BLOCKING - Code won't compile without proper nesting
- **Action**: MUST FIX

**Issue 2: Directory Path Property Access**
- **Valid**: ✅ YES - Type mismatch, incorrect property chain
- **Severity**: BLOCKING - Code won't compile (type error)
- **Action**: MUST FIX

### Corrections Applied

#### 1. ServerInterfaceConstants Namespace Fix

**Before (INCORRECT)**:
```kotlin
// NewNote class at top level
class NewNote {
  companion object {
    const val PATH = "/new-note"
  }
}
```

**After (CORRECT)**:
```kotlin
// NewNote class nested inside UrlPath
class UrlPath {
  // ... existing classes ...
  
  class NewNote {
    companion object {
      const val PATH = "/new-note"
    }
    class Suffix {
      companion object {
        const val VAULT_CHOICES = "/vault-choices"
      }
    }
  }
}
```

**Files Updated**:
- plan_01_api_design.md: Lines 86-106 (class definition and location note)
- References already used correct namespace: `ServerInterfaceConstants.UrlPath.NewNote.*`

#### 2. Directory Path Property Access Fix

**Before (INCORRECT)**:
```kotlin
path = vault.directory.path  // Returns FilePath object
```

**After (CORRECT)**:
```kotlin
path = vault.directory.path.absoluteNormalizedPathStr  // Returns String
```

**Verification**: Checked existing codebase:
- `MatchedNoteApiReply.kt:35`
- `NoteApiReply.kt:70`
- `NotePreviewApiReply.kt:70`

All use `vault.directory.path.absoluteNormalizedPathStr` pattern.

**Files Updated**:
- plan_01_api_design.md: Line 71 (documentation)
- plan_02_implementation.md: Line 42 (controller implementation)
- plan_02_implementation.md: Line 75 (key points documentation)

### Rejected Feedback

None. Both issues were valid and necessary to fix.

### Convergence Assessment

**All blocking issues resolved**: ✅ YES

**Readiness for implementation**:
- ✅ Correct namespace structure (matches VisitHistory pattern)
- ✅ Correct property access (matches existing API reply objects)
- ✅ No type mismatches
- ✅ Will compile successfully
- ✅ Follows established patterns exactly

**Signal**: **READY_TO_PROCEED**

### Validation Checklist (Post-Corrections)

- ✅ ServerInterfaceConstants.UrlPath.NewNote nested correctly
- ✅ All references use full namespace path
- ✅ Directory path uses `.absoluteNormalizedPathStr`
- ✅ Response type matches (String, not FilePath)
- ✅ Pattern consistency with existing code
- ✅ No compilation blockers remaining
- ✅ PARETO alignment maintained (no added complexity)

### What Changed

**plan_01_api_design.md**:
1. Lines 86-106: Rewrote ServerInterfaceConstants section to show NewNote nested inside UrlPath
2. Line 71: Updated documentation to show `.absoluteNormalizedPathStr`
3. Line 106: Clarified insertion location ("inside UrlPath class")

**plan_02_implementation.md**:
1. Line 42: Fixed path mapping to use `.absoluteNormalizedPathStr`
2. Line 75: Updated documentation to reflect correct property chain
3. Line 94: Clarified that NewNote goes "inside UrlPath"

**plan_03_testing.md**:
- No changes needed (mock setup uses real `directory()` factory which already works correctly)

### Confidence Level

**Implementation Success**: 95% confident
- All structural issues resolved
- Verified against existing code patterns
- Type-safe, will compile correctly
- No new complexity introduced

**Remaining 5% Risk**:
- Minor: Integration test might need event synchronization adjustments
- Minor: Unexpected backend logic behavior

These are implementation risks, not plan risks.

