# Private Planning Notes: Vault Name Index Implementation (ITERATION 1)

## Feedback Review Decisions

### Critical Issues - All Addressed ✅

1. **Boost Value: 0.8f → 0.5f** - ACCEPTED
   - Human confirmed: 0.5f is the decision
   - Removed all references to 0.8f
   - Removed #QUESTION_FOR_HUMAN section
   - Updated: SearchBoostConfig default, legacy config, all documentation

2. **Test Structure** - ACCEPTED
   - Original plan had setupWorkspace() creating notes outside describe blocks
   - Reviewer correctly identified this violates test independence
   - Fixed: Moved note creation inside each test scenario's describe block
   - Pattern now matches ExactSearchIntegTest.kt

3. **Vault Name Verification** - ACCEPTED
   - Tests will document actual vault names before crafting searches
   - Added vault name logging in test setup
   - Makes tests self-documenting

### Important Feedback

4. **Legacy Config** - ACCEPTED
   - Add vaultNameForSearchBoost = 0.5f to SearchBoostConfig.legacy()
   - Simple, consistent with standard config
   - One-line change

5. **Field.Store.NO** - ACCEPTED
   - Make it explicit rather than relying on default
   - Improves code clarity
   - Zero cost, better documentation

### Rejected Feedback

6. **Empty Vault Name Check** - REJECTED ⚠️
   - Reviewer suggested defensive: `val vaultNameToIndex = note.vault.nameLowercase.takeIf { it.isNotBlank() } ?: ""`
   - **Why Rejected**: 
     - Reviewer themselves said "might be over-engineering"
     - PARETO principle: Don't add code for impossible scenarios
     - If vaults can have empty names, that's a vault creation bug (fix at source)
     - No evidence this is possible
     - Adding defensive code here papers over the real issue
   - **Decision**: Follow KISS - no defensive check

7. **Special Character Test** - REJECTED ⚠️
   - Reviewer suggested adding test for "my-kotlin_notes" style vault names
   - Marked as "nice-to-have"
   - **Why Rejected**:
     - FileNameAnalyzer already proven (used for note names)
     - Integration tests will implicitly verify this works
     - Dedicated tokenization test has insufficient ROI
     - We'd be testing the analyzer, not our feature
   - **Decision**: Integration tests are sufficient

## Research Findings

### File Locations & Line Numbers

#### 1. IndexDocumentFieldName.kt
**Path**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexDocumentFieldName.kt`
**Relevant Lines**: 5-91

**Current Structure**:
```kotlin
enum class IndexDocumentFieldName(
  override val fieldName: String,
  override val analyzerType: AnalyzerType,
) : Indexable {
  NOTE_ID("note_id", AnalyzerType.KEYWORD),
  TITLE("title", AnalyzerType.CONTENT),
  TITLE_EXACT("title_exact", AnalyzerType.WHITESPACE_EXACT),
  CONTENT("content", AnalyzerType.CONTENT),
  CONTENT_EXACT("content_exact", AnalyzerType.WHITESPACE_EXACT),
  
  NOTE_NAME_LOWERCASE_FOR_SEARCH(
    fieldName = "note_name_lowercase_for_search",
    analyzerType = AnalyzerType.FILE_NAME_FOR_SEARCH,
  ),
  NOTE_NAME_LOWERCASE_FOR_LOOKUP(
    fieldName = "note_name_lowercase_for_lookup",
    analyzerType = AnalyzerType.FILE_NAME_FOR_LOOKUP,
  ),
  
  DESCRIPTION("description", AnalyzerType.CONTENT),
  DESCRIPTION_EXACT("description_exact", AnalyzerType.WHITESPACE_EXACT),
  UPDATED_MILLIS("updated_millis", AnalyzerType.STANDARD),
  CREATED_MILLIS("created_millis", AnalyzerType.STANDARD),
  VISITED_MILLIS("visited_millis", AnalyzerType.STANDARD),
}
```

**Insertion Point**: After `NOTE_NAME_LOWERCASE_FOR_LOOKUP` (line ~63)

**New Code**:
```kotlin
  VAULT_NAME_LOWERCASE_FOR_SEARCH(
    fieldName = "vault_name_lowercase_for_search",
    analyzerType = AnalyzerType.FILE_NAME_FOR_SEARCH,
  ),
```

---

#### 2. SearchBoostConfig.kt
**Path**: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/config/SearchBoostConfig.kt`
**Relevant Lines**: 16-29

**Current Constructor**:
```kotlin
data class SearchBoostConfig(
  val noteIdBoost: Float = 1.0f,
  val titleBoost: Float = 1.5f,
  val titleExactBoost: Float = 1.0f,
  val contentBoost: Float = 1.0f,
  val contentExactBoost: Float = 1.0f,
  val noteNameForSearchBoost: Float = 1.6f,
  val noteNameForLookupBoost: Float = 1.0f,
  val descriptionBoost: Float = 1.0f,
  val descriptionExactBoost: Float = 1.0f,
  val updatedMillisBoost: Float = 1.0f,
  val createdMillisBoost: Float = 1.0f,
  val visitedMillisBoost: Float = 1.0f,
)
```

**Insertion Point**: After `noteNameForLookupBoost` (line ~23)

**New Code**:
```kotlin
  val vaultNameForSearchBoost: Float = 0.5f,
```

**Legacy Factory Update** (around line 35):
```kotlin
fun legacy(): SearchBoostConfig =
  SearchBoostConfig(
    titleExactBoost = 0.01f,
    contentExactBoost = 0.01f,
    descriptionExactBoost = 0.01f,
    vaultNameForSearchBoost = 0.5f,  // NEW LINE
  )
```

---

#### 3. SearchBoostConfigExtensions.kt
**Path**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/config/SearchBoostConfigExtensions.kt`
**Relevant Lines**: 12-26

**Current When Statement**:
```kotlin
fun SearchBoostConfig.getBoostFor(fieldName: IndexDocumentFieldName): Float =
  when (fieldName) {
    IndexDocumentFieldName.NOTE_ID -> noteIdBoost
    IndexDocumentFieldName.TITLE -> titleBoost
    IndexDocumentFieldName.TITLE_EXACT -> titleExactBoost
    IndexDocumentFieldName.CONTENT -> contentBoost
    IndexDocumentFieldName.CONTENT_EXACT -> contentExactBoost
    IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_SEARCH -> noteNameForSearchBoost
    IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_LOOKUP -> noteNameForLookupBoost
    IndexDocumentFieldName.DESCRIPTION -> descriptionBoost
    IndexDocumentFieldName.DESCRIPTION_EXACT -> descriptionExactBoost
    IndexDocumentFieldName.UPDATED_MILLIS -> updatedMillisBoost
    IndexDocumentFieldName.CREATED_MILLIS -> createdMillisBoost
    IndexDocumentFieldName.VISITED_MILLIS -> visitedMillisBoost
  }
```

**Insertion Point**: After `NOTE_NAME_LOWERCASE_FOR_LOOKUP` case (line ~20)

**New Code**:
```kotlin
    IndexDocumentFieldName.VAULT_NAME_LOWERCASE_FOR_SEARCH -> vaultNameForSearchBoost
```

---

#### 4. IndexDocumentFactory.kt
**Path**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexDocumentFactory.kt`
**Relevant Lines**: 13-70 (buildDocument method)

**Current Pattern** (lines 33-35):
```kotlin
    doc.add(typicalTextField(IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_SEARCH, note.noteNameLowercase, Field.Store.YES))
    doc.add(StringField(IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_LOOKUP.fieldName, note.noteNameLowercase, Field.Store.NO))
```

**Insertion Point**: After NOTE_NAME fields (line ~36)

**New Code**:
```kotlin
    doc.add(typicalTextField(IndexDocumentFieldName.VAULT_NAME_LOWERCASE_FOR_SEARCH, note.vault.nameLowercase, Field.Store.NO))
```

**Note Access Pattern**:
- `note.vault` returns `Vault` interface (located at `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/Vault.kt`)
- `Vault.name: String` - original case (line 22)
- `Vault.nameLowercase: String` - lowercase (line 24)

---

#### 5. QueryFactory.kt
**Path**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/QueryFactory.kt`
**Relevant Lines**: 96-119 (SearchQueryBuilder companion object)

**Current List** (lines 99-115):
```kotlin
    private val FIELD_NAMES_THAT_WE_SEARCH_AGAINST =
      listOf(
        // Analyzed fields (component matching)
        IndexDocumentFieldName.CONTENT,
        IndexDocumentFieldName.TITLE,
        IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_SEARCH,
        IndexDocumentFieldName.DESCRIPTION,
        IndexDocumentFieldName.NOTE_ID,

        // Exact match fields (compound term matching)
        IndexDocumentFieldName.TITLE_EXACT,
        IndexDocumentFieldName.CONTENT_EXACT,
        IndexDocumentFieldName.DESCRIPTION_EXACT,
      )
```

**Insertion Point**: After `NOTE_NAME_LOWERCASE_FOR_SEARCH` (line ~106)

**New Code**:
```kotlin
        IndexDocumentFieldName.VAULT_NAME_LOWERCASE_FOR_SEARCH,
```

---

### Test File Structure

#### Location
`thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/focusedTests/VaultNameSearchIntegTest.kt`

#### Updated Pattern (Post-Review)
```kotlin
package com.thorg.core.index.searchIndex.impl.focusedTests

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.orchestration.search
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.testsetup.shouldHaveNoteNames
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldContain

/**
 * Integration tests for vault name search functionality.
 *
 * Tests that vault names are indexed and searchable, allowing users to find
 * notes by searching for terms in the vault name.
 */
@OptIn(ExperimentalKotest::class)
class VaultNameSearchIntegTest :
  ThorgKernelDescribeSpec({
    describe("Vault name search").config(enabledIf = { isIntegTestEnabled() }) {
      
      describe("GIVEN notes in vaults with different names") {
        // Get available vaults
        val allVaults = kernel.workspace().vaults.toList()
        val vault1 = allVaults[0]
        val vault2 = allVaults[1]
        
        // Document vault names for test clarity
        val vault1Name = vault1.name
        val vault2Name = vault2.name
        
        // Create test notes
        val noteInVault1 = kernel.testNoteFactory.createTestNote(
          name = "note.alpha",
          markdownRawContent = "general content",
          vault = vault1,
        ).note
        
        val noteInVault2 = kernel.testNoteFactory.createTestNote(
          name = "note.beta",
          markdownRawContent = "general content",
          vault = vault2,
        ).note
        
        kernel.awaitZeroOutstandingEventsWithoutDelay()
        
        it("WHEN searching for term from vault1 name THEN finds notes from vault1") {
          // This test assumes vault1.name contains searchable terms
          // Craft search based on actual vault name
          val searchTerm = extractSearchableTerm(vault1Name)
          val results = kernel.search(SimpleSearchRequestUI(searchTerm))
          
          results.noteBundle.notes shouldContain noteInVault1
        }
      }
      
      describe("GIVEN note with vault name term vs note with content term") {
        val allVaults = kernel.workspace().vaults.toList()
        val vault1 = allVaults[0]
        val vault2 = allVaults[1]
        
        val noteInVault1WithoutSearchTerm = kernel.testNoteFactory.createTestNote(
          name = "note.gamma",
          markdownRawContent = "unrelated content",
          vault = vault1,
        ).note
        
        val noteInVault2WithSearchTermInContent = kernel.testNoteFactory.createTestNote(
          name = "note.delta",
          markdownRawContent = "content with ${vault1.name} mentioned",
          vault = vault2,
        ).note
        
        kernel.awaitZeroOutstandingEventsWithoutDelay()
        
        it("WHEN searching for vault name term THEN content match ranks higher (boost 1.0 > 0.5)") {
          val searchTerm = extractSearchableTerm(vault1.name)
          val results = kernel.search(SimpleSearchRequestUI(searchTerm))
          
          // Content boost (1.0) > vault name boost (0.5)
          // So note with term in content should rank higher
          val noteNames = results.noteBundle.notes.map { it.noteNameOriginalCase }
          val deltaIndex = noteNames.indexOf(noteInVault2WithSearchTermInContent.noteNameOriginalCase)
          val gammaIndex = noteNames.indexOf(noteInVault1WithoutSearchTerm.noteNameOriginalCase)
          
          // delta (content match) should come before gamma (vault match)
          deltaIndex shouldBe lessThan(gammaIndex)
        }
      }
    }
  })

// Helper to extract a searchable term from vault name
private fun extractSearchableTerm(vaultName: String): String {
  // Vault names like "vault-1" or "test_vault" - extract first component
  return vaultName.split("-", "_").firstOrNull() ?: vaultName
}
```

**Key Changes from Original**:
1. ✅ Notes created INSIDE describe blocks (not setupWorkspace)
2. ✅ Vault names documented explicitly
3. ✅ Helper function to extract searchable terms from actual vault names
4. ✅ Test scenarios verify boost behavior (0.5 < 1.0)

---

### Analyzer Configuration

#### AnalyzerType.FILE_NAME_FOR_SEARCH
**Location**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/AnalyzerFactory.kt` (lines 38-40)

```kotlin
AnalyzerType.FILE_NAME_FOR_SEARCH -> fileNameAnalyzer
```

**Analyzer Details**: `FileNameAnalyzer` (private val, line 16)
- Uses WordDelimiterGraphFilter
- Splits on: underscores, hyphens, case changes, special characters
- Example: "my-vault_test" → ["my", "vault", "test"]
- Suitable for vault names with similar patterns

---

### Boost Value Analysis - FINAL

**Confirmed Boost Hierarchy** (0.5f decision):
- NOTE_NAME (1.6f) - most specific identifier
- TITLE (1.5f) - document title
- CONTENT (1.0f) - document body
- VAULT_NAME (**0.5f**) - organizational context

**Ranking Behavior**:
- Vault name matches rank BELOW content matches
- This makes sense: a term in content is more relevant than in vault name
- Vault provides context but not primary relevance

**Example**:
- Search: "kotlin"
- Note A: Vault="kotlin-notes", Content="general info" → vault match (boost 0.5)
- Note B: Vault="general", Content="kotlin programming" → content match (boost 1.0)
- Result: Note B ranks higher ✅

---

## Implementation Checklist

- [ ] Add VAULT_NAME_LOWERCASE_FOR_SEARCH to IndexDocumentFieldName enum
- [ ] Add vaultNameForSearchBoost = 0.5f to SearchBoostConfig constructor
- [ ] Add vaultNameForSearchBoost = 0.5f to SearchBoostConfig.legacy() factory
- [ ] Add mapping in SearchBoostConfigExtensions.getBoostFor()
- [ ] Add vault name field to IndexDocumentFactory.buildDocument() with Field.Store.NO
- [ ] Add VAULT_NAME to FIELD_NAMES_THAT_WE_SEARCH_AGAINST list
- [ ] Create VaultNameSearchIntegTest.kt with inline note creation
- [ ] Run test: `export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.searchIndex.impl.focusedTests.VaultNameSearchIntegTest"`
- [ ] Run all tests: `./gradlew jvmTest`
- [ ] Verify no performance degradation

---

## Notes on Compilation Dependencies

**Build Order**: Changes must be made in this order to maintain compilation:
1. IndexDocumentFieldName (defines enum) 
2. SearchBoostConfig (references enum in config - default + legacy)
3. SearchBoostConfigExtensions (uses both - exhaustive when)
4. IndexDocumentFactory (uses enum)
5. QueryFactory (uses enum)
6. Tests (uses all)

**Exhaustive When**: The `getBoostFor()` function uses exhaustive when, so it will fail compilation if new enum value is not handled. This is intentional safety.

---

## Convergence Notes

**Status**: READY_FOR_IMPLEMENTATION

All critical issues from review addressed:
- Boost value: 0.5f (not 0.8f)
- Test structure: notes inside describe blocks
- Vault names: explicitly documented in tests
- Legacy config: updated
- Field.Store: explicit

Rejected items justified with PARETO/KISS principles:
- No defensive empty check (over-engineering)
- No special tokenization test (insufficient ROI)

Plan is complete, simple, and ready for implementation.
