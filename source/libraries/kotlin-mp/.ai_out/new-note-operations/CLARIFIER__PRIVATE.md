# CLARIFIER Private Analysis: new-note-operations

## Task Summary
Create a new controller operation following the VisitHistoryOperations pattern:
- Operation: `getVaultChoicesForNoteCreation`
- INPUT: note name (String)
- OUTPUT: list of vault API responses
- Backend: Use `kernel.internalObjects().newNoteLogic.getVaultChoicesForNoteCreation()`

## Code Analysis Findings

### 1. Existing Patterns Discovered

**Operations Interface Pattern (VisitHistoryOperations.kt)**:
```kotlin
interface VisitHistoryOperations {
  @Post(
    uri = ServerInterfaceConstants.UrlPath.VisitHistory.Suffix.ENQUEUE_EVENT_BY_PATH,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun enqueueVisitEvent(@Body request: RecordVisitEventByPathApiRequest)
}
```

**Controller Implementation Pattern (ControllerVisitHistory.kt)**:
```kotlin
@Controller(ServerInterfaceConstants.UrlPath.VisitHistory.PATH)
class ControllerVisitHistory(
  private val thorgKernel: ThorgKernel,
  outFactory: OutFactory,
) : VisitHistoryOperations {
  private val out: Out = outFactory.getOutForClass(ControllerVisitHistory::class)

  override suspend fun enqueueVisitEvent(request: RecordVisitEventByPathApiRequest) =
    withRequestContext(out) {
      // Implementation
    }
}
```

**Request Object Pattern (RecordVisitEventByPathApiRequest.kt)**:
```kotlin
@Serializable
@Serdeable
data class RecordVisitEventByPathApiRequest(
  val notePath: String,
  val action: VisitAction,
  val timestampMillisSinceEpoch: Long,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}
```

**Reply Object Pattern (NoteIdsApiReply.kt)**:
```kotlin
@Serializable
@Serdeable
data class NoteIdsApiReply(
  @JsonProperty("ids") val ids: List<String>,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}
```

### 2. Backend Logic Available
- `NewNoteLogic` interface exists in `InternalObjects`
- Method: `suspend fun getVaultChoicesForNoteCreation(newNoteName: String): List<Vault>`
- Access: `kernel.internalObjects().newNoteLogic`

### 3. Vault Data Class
```kotlin
interface Vault : ExternallyDocumented, AsgardSerializable {
  val directory: Directory
  val rootNoteFile: File
  val name: String
  val nameLowercase: String
  fun noteCandidateFiles(): List<File>
}
```

## Key Ambiguities Identified

### #QUESTION_FOR_HUMAN: 1. HTTP Method Choice
**Issue**: VisitHistoryOperations uses POST with @Body, but our operation is a query/read operation.

**Options**:
- A) POST with request body (like VisitHistoryOperations)
  - Pro: Consistent with existing pattern
  - Con: POST typically for mutations, not queries

- B) GET with query parameter
  - Pro: Semantically correct for read operation
  - Con: Deviates from @Body pattern, query params for complex inputs

- C) POST but acknowledge it's a query operation
  - Pro: Allows complex request object, follows existing pattern
  - Con: Not RESTful

**Recommendation**: Need HUMAN decision on HTTP method (GET vs POST).

### #QUESTION_FOR_HUMAN: 2. API Response Type
**Issue**: Should we return the full `Vault` interface or create a simplified API response?

The `Vault` interface includes:
- `directory: Directory` (file system path)
- `rootNoteFile: File` (file system file)
- `name: String`
- `nameLowercase: String`
- `noteCandidateFiles(): List<File>` (method)

**Options**:
- A) Create new `VaultApiReply` with only essential fields (name, maybe id)
  - Pro: Clean API contract, doesn't expose internals
  - Pro: Easier to version/evolve
  - Con: Extra mapping code needed

- B) Return full Vault (if serializable)
  - Pro: Reuse existing type
  - Con: Exposes file system paths to API layer
  - Con: `Vault` has methods, not just data

- C) Create `VaultChoiceApiReply` specific to this use case
  - Pro: Self-documenting, purpose-specific
  - Con: More types to maintain

**Recommendation**: Need HUMAN decision. I lean toward Option A (VaultApiReply) or C (VaultChoiceApiReply).

### #QUESTION_FOR_HUMAN: 3. URL Path Naming
**Issue**: What should the URL path be?

Current patterns in ServerInterfaceConstants:
- `/visit-history/...`
- `/notes/get/...`
- `/graph/...`

**Options for base path**:
- A) `/new-note` (matches interface name)
- B) `/note/create` (action-oriented)
- C) `/note/new` (shorter)

**Options for operation suffix**:
- A) `/vault-choices` (matches method name)
- B) `/get-vault-choices` (explicit)
- C) `/vaults` (shorter)

**Recommendation**: Need HUMAN decision. Suggest `/new-note/vault-choices` for consistency.

### #QUESTION_FOR_HUMAN: 4. Request Object Naming
**Issue**: What should the request object be named?

**Options**:
- A) `GetVaultChoicesForNoteCreationApiRequest`
  - Pro: Explicit, matches method name
  - Con: Very long

- B) `VaultChoicesApiRequest`
  - Pro: Concise
  - Con: Less descriptive

- C) `NewNoteVaultChoicesApiRequest`
  - Pro: Balanced length/clarity
  - Con: Still a bit long

**Recommendation**: Option C seems balanced.

## Additional Observations

### No Blocking Issues Found
- All required backend logic exists
- Pattern is well-established in codebase
- No technical blockers identified

### File Locations Clear
- Operations interface: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/api/NewNoteOperations.kt`
- Controller: Will create `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerNewNote.kt`
- Request: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/newNote/...`
- Response: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/newNote/...` or `.../reply/newNote/...`
- Constants: Add to `ServerInterfaceConstants.kt`

### Testing Requirements
- Will need integration test following `ControllerVisitHistoryIntegTest.kt` pattern
- Must use camelCase for test methods (Micronaut requirement)
- Tests go in `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/...`

## Summary
The implementation is straightforward once we clarify:
1. HTTP method (GET vs POST)
2. Response type design (new VaultApiReply vs reuse)
3. URL path naming convention
4. Request object naming

No technical blockers. Ready to proceed after HUMAN clarification.
