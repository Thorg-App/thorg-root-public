# Implementation Plan: Add Vault Name to Lucene Search Index (ITERATION 1)

## Feedback Resolution (Iteration 1)

### Accepted Feedback

1. **Boost Value Correction** ✅
   - **What**: Changed from 0.8f to 0.5f across all locations
   - **Why**: Confirmed design decision by human (note_name: 1.6, title: 1.5, content: 1.0, vault_name: 0.5)
   - **Impact**: Removed #QUESTION_FOR_HUMAN section, updated all code snippets and documentation

2. **Test Structure Refinement** ✅
   - **What**: Moved note creation inside describe blocks
   - **Why**: Follows ExactSearchIntegTest pattern, ensures test independence
   - **Impact**: Removed setupWorkspace() helper, notes now created per-test scenario

3. **Vault Name Verification in Tests** ✅
   - **What**: Added explicit vault name logging/documentation in test setup
   - **Why**: Tests should be explicit about what they're searching for
   - **Impact**: Each test scenario will document actual vault names being used

4. **Legacy Config Update** ✅
   - **What**: Use vaultNameForSearchBoost = 0.5f in legacy config
   - **Why**: Simplest approach - same behavior as standard config
   - **Impact**: One line addition to SearchBoostConfig.legacy() factory

5. **Explicit Field Storage** ✅
   - **What**: Add Field.Store.NO parameter explicitly
   - **Why**: Makes intent clear - we're indexing for search only, not retrieval
   - **Impact**: Better code documentation at zero cost

### Rejected Feedback

1. **Empty Vault Name Defensive Check** ⚠️
   - **What**: Add null-safety check for empty vault names
   - **Why Rejected**: Over-engineering (PARETO principle violation)
   - **Reasoning**: 
     - Reviewer noted "might be over-engineering"
     - If vaults can have empty names, that's a bug in vault creation logic
     - Adding defensive code here papers over the real issue
     - No evidence that empty vault names are possible
     - Follows KISS - don't add code for impossible scenarios

2. **Multi-word Vault Name Special Test** ⚠️
   - **What**: Add specific test for special characters in vault names
   - **Why Rejected**: Insufficient ROI (PARETO principle)
   - **Reasoning**:
     - FileNameAnalyzer already proven with note names (same analyzer)
     - Integration tests will implicitly verify tokenization works
     - Dedicated tokenization test doesn't deliver proportional value
     - Test would be testing the analyzer, not our feature

### Convergence Status
**READY_FOR_IMPLEMENTATION** ✅

All critical issues addressed:
- ✅ Boost value corrected to 0.5f
- ✅ #QUESTION_FOR_HUMAN removed (decision made)
- ✅ Test structure follows best practices
- ✅ Vault names explicitly documented in tests
- ✅ Minor clarifications added (Field.Store, legacy config)

No blocking issues remain. Plan is solid, simple, and ready for implementation.

---

## Overview
Add vault name as a searchable field in the Lucene index to enable users to filter search results by vault. This will allow searches like "kotlin test" to find notes containing "kotlin" from vaults named "test".

## High-Level Approach

### 1. Add New Index Field
**Decision**: Add `VAULT_NAME_LOWERCASE_FOR_SEARCH` to `IndexDocumentFieldName` enum
- **Rationale**: Follows existing naming convention (matches `NOTE_NAME_LOWERCASE_FOR_SEARCH`)
- **Analyzer**: Use `AnalyzerType.FILE_NAME_FOR_SEARCH` (already configured with FileNameAnalyzer)
  - Splits on underscores, hyphens, case changes, special characters
  - Suitable for vault names which may contain similar patterns
- **Field Name**: `"vault_name_lowercase_for_search"`

### 2. Boost Configuration
**Decision**: Set boost = **0.5f** (confirmed by human)
- **Final Ranking Hierarchy**:
  - note_name (1.6) - most specific identifier
  - title (1.5) - document title
  - content (1.0) - document body
  - vault_name (0.5) - organizational context
  
- **Rationale**: 
  - Vault name provides organizational context but is less specific than content
  - A term appearing in content is more relevant than appearing in vault name
  - Maintains clean ranking: specific → general

### 3. Index Population
**Location**: `IndexDocumentFactory.buildDocument()`
- Add field using: `doc.add(typicalTextField(IndexDocumentFieldName.VAULT_NAME_LOWERCASE_FOR_SEARCH, note.vault.nameLowercase, Field.Store.NO))`
- **Field.Store.NO**: Explicit - we only need to search, not retrieve this value

### 4. Query Integration  
**Location**: `QueryFactory` - `SearchQueryBuilder.FIELD_NAMES_THAT_WE_SEARCH_AGAINST`
- Add new field to the list of searchable fields
- Boost will be applied automatically via `searchBoostConfig.getBoostFor(fieldName)`

### 5. Legacy Config Support
**Location**: `SearchBoostConfig.legacy()`
- Add `vaultNameForSearchBoost = 0.5f` to legacy factory method
- Maintains consistent behavior across config versions

### 6. Integration Test
**New File**: `VaultNameSearchIntegTest.kt`
- **Pattern**: Use ThorgKernelDescribeSpec with GWT structure
- **Note Creation**: Inside describe blocks (not shared setup) for test independence
- **Vault Name Documentation**: Log/document actual vault names in tests
- **Setup**: 2 vaults with notes containing different terms
- **Scenarios**:
  1. Search term in vault name finds notes from that vault
  2. Verify vault name boost is lower than content (0.5 < 1.0)
  3. Multiple vaults - verify correct vault filtering

## Files to Modify

### Core Implementation (5 files + legacy config)
1. **IndexDocumentFieldName.kt** (lines 5-91)
   - Add enum value after `NOTE_NAME_LOWERCASE_FOR_LOOKUP`
   
2. **SearchBoostConfig.kt** (lines 16-29)
   - Add `val vaultNameForSearchBoost: Float = 0.5f` parameter
   - Update `legacy()` factory to include `vaultNameForSearchBoost = 0.5f`
   
3. **SearchBoostConfigExtensions.kt** (lines 12-26)
   - Add case in exhaustive `when`: `IndexDocumentFieldName.VAULT_NAME_LOWERCASE_FOR_SEARCH -> vaultNameForSearchBoost`

4. **IndexDocumentFactory.kt** (line ~36, after NOTE_NAME fields)
   - Add document field with explicit Field.Store.NO

5. **QueryFactory.kt** (lines ~105-120 in FIELD_NAMES_THAT_WE_SEARCH_AGAINST)
   - Add to searchable fields list (after NOTE_NAME_LOWERCASE_FOR_SEARCH)

### Test (1 new file)
6. **VaultNameSearchIntegTest.kt** (new)
   - Location: `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/focusedTests/`
   - ~100-150 lines (simplified from original estimate due to inline setup)

## Implementation Order
1. Add enum field (enables compilation)
2. Add boost config parameter (enables boost calculation) 
3. Update legacy config factory (maintains backward compatibility)
4. Update boost extension (connects enum to boost via exhaustive when)
5. Update index factory (populates field during indexing)
6. Update query factory (makes field searchable)
7. Write integration test (validates behavior)

## Edge Cases Considered
- **Empty vault name**: Not adding defensive check - if this occurs it's a bug in vault creation logic that should be fixed at source (not papered over in indexing)
- **Special characters in vault name**: FileNameAnalyzer splits appropriately (e.g., "my-vault" → ["my", "vault"])
- **Case sensitivity**: Using `nameLowercase` for consistency with note names
- **Multi-vault scenarios**: Test explicitly covers this
- **Vault name tokenization**: Implicitly validated by integration tests (FileNameAnalyzer already proven with note names)

## Rollback Strategy
If issues arise post-deployment:
1. **Immediate**: Remove field from `FIELD_NAMES_THAT_WE_SEARCH_AGAINST` in QueryFactory (stops querying, keeps indexing)
2. **Next release**: Remove from IndexDocumentFieldName and all references (full removal)
3. **Index rebuild**: Not required unless removing field entirely (Lucene handles missing fields gracefully)

## Success Criteria
- [ ] All existing tests pass
- [ ] New integration test passes with 2-vault scenario
- [ ] Search for vault name term returns notes from that vault
- [ ] Boost weighting behaves as expected (vault: 0.5 < content: 1.0 < title: 1.5 < note_name: 1.6)
- [ ] No performance degradation in search operations
- [ ] Legacy config maintains compatibility
