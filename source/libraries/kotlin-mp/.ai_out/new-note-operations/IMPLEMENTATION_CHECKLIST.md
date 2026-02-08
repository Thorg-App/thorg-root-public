# Implementation Checklist: new-note-operations

Use this checklist to track implementation progress.

## Phase 1: API Data Classes

### Request Object
- [ ] Create directory: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/newNote/`
- [ ] Create `GetVaultChoicesForNewNoteApiRequest.kt`
  - [ ] Add `@Serializable` annotation
  - [ ] Add `@Serdeable` annotation
  - [ ] Implement `AsgardSerializable`
  - [ ] Add `noteName: String` field

### Response Object
- [ ] Create directory: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/newNote/`
- [ ] Create `VaultChoiceApiReply.kt`
  - [ ] Add `@Serializable` annotation
  - [ ] Add `@Serdeable` annotation
  - [ ] Implement `AsgardSerializable`
  - [ ] Add `name: String` field
  - [ ] Add `path: String` field

## Phase 2: URL Constants

### ServerInterfaceConstants
- [ ] Open `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ServerInterfaceConstants.kt`
- [ ] Add `NewNote` class after `VisitHistory` (around line 179)
  - [ ] Add `PATH = "/new-note"` constant
  - [ ] Add nested `Suffix` class
  - [ ] Add `VAULT_CHOICES = "/vault-choices"` constant

## Phase 3: Interface & Controller

### Interface
- [ ] Create `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/api/NewNoteOperations.kt`
  - [ ] Add interface definition
  - [ ] Add `@Post` annotation with correct URI
  - [ ] Add `getVaultChoicesForNoteCreation` method
  - [ ] Use `@Body` for request parameter
  - [ ] Return `List<VaultChoiceApiReply>`

### Controller Implementation
- [ ] Create `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerNewNote.kt`
  - [ ] Add `@Controller` annotation with base path
  - [ ] Implement `NewNoteOperations` interface
  - [ ] Add constructor parameters (ThorgKernel, OutFactory)
  - [ ] Initialize `out` property
  - [ ] Implement `getVaultChoicesForNoteCreation` method
    - [ ] Use `withRequestContext(out)`
    - [ ] Call `kernel.internalObjects().newNoteLogic.getVaultChoicesForNoteCreation()`
    - [ ] Map `List<Vault>` to `List<VaultChoiceApiReply>`

## Phase 4: Compilation Verification
- [ ] Compile main code: `./gradlew "thorgServer:compileKotlinJvm"`
- [ ] Fix any compilation errors

## Phase 5: Unit Tests

### Unit Test
- [ ] Create directory: `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/thorg/impl/`
- [ ] Create `ControllerNewNoteTest.kt`
  - [ ] Extend `AsgardDescribeSpec`
  - [ ] Test: mapping vault list to API reply objects
  - [ ] Test: empty vault list handling
  - [ ] Use MockK for mocking
  - [ ] Follow GIVEN/WHEN/THEN pattern

## Phase 6: Integration Tests

### Integration Test
- [ ] Create `ControllerNewNoteIntegTest.kt`
  - [ ] Extend `ThorgKernelDescribeSpec`
  - [ ] Add `@OptIn(ExperimentalKotest::class)`
  - [ ] Guard with `config(enabledIf = { isIntegTestEnabled() })`
  - [ ] Test: end-to-end with real kernel
  - [ ] Use `kernel.testNoteFactory` for test data
  - [ ] Call `kernel.awaitZeroOutstandingEventsWithoutDelay()`

## Phase 7: Test Execution
- [ ] Compile tests: `./gradlew "thorgServer:compileTestKotlinJvm"`
- [ ] Run unit tests: `./gradlew singleJvmTestAuto -PtestClass="com.thorg.server.controller.thorg.impl.ControllerNewNoteTest"`
- [ ] Run integration tests: `export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.server.controller.thorg.impl.ControllerNewNoteIntegTest"`
- [ ] Fix any test failures

## Phase 8: Manual Verification
- [ ] Start thorg server
- [ ] Test endpoint with curl or Postman
- [ ] Verify JSON request/response format
- [ ] Test with various note names

## Phase 9: Documentation (Optional)
- [ ] Update any relevant documentation if needed
- [ ] Add comments if complex logic exists

## Files Created Summary

**Total Files**: 7 (5 main + 2 test)

**Main Code** (5 files):
1. `GetVaultChoicesForNewNoteApiRequest.kt` (request)
2. `VaultChoiceApiReply.kt` (response)
3. `ServerInterfaceConstants.kt` (modified - URL constants)
4. `NewNoteOperations.kt` (interface)
5. `ControllerNewNote.kt` (controller implementation)

**Tests** (2 files):
1. `ControllerNewNoteTest.kt` (unit test)
2. `ControllerNewNoteIntegTest.kt` (integration test)

## Estimated Time
- **Simple Implementation**: 30-45 minutes
- **With Tests**: 60-90 minutes
- **With Debugging**: 2-3 hours max

## Pattern Reference
When in doubt, refer to:
- `VisitHistoryOperations.kt` (interface pattern)
- `ControllerVisitHistory.kt` (controller pattern)
- `RecordVisitEventByPathApiRequest.kt` (request pattern)
