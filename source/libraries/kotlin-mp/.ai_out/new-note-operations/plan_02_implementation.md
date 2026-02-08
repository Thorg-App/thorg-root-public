# Implementation Plan: NewNoteOperations Controller

## Controller Implementation

### File Location
```
kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/impl/ControllerNewNote.kt
```

### Implementation
```kotlin
package com.thorg.server.controller.thorg.impl

import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.orchestration.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.thorg.api.NewNoteOperations
import com.thorg.serverInterface.ServerInterfaceConstants
import com.thorg.serverInterface.data.request.newNote.GetVaultChoicesForNewNoteApiRequest
import com.thorg.serverInterface.data.response.newNote.VaultChoiceApiReply
import io.micronaut.http.annotation.Controller

@Controller(ServerInterfaceConstants.UrlPath.NewNote.PATH)
class ControllerNewNote(
  private val thorgKernel: ThorgKernel,
  outFactory: OutFactory,
) : NewNoteOperations {
  private val out: Out = outFactory.getOutForClass(ControllerNewNote::class)

  override suspend fun getVaultChoicesForNoteCreation(
    request: GetVaultChoicesForNewNoteApiRequest,
  ): List<VaultChoiceApiReply> = withRequestContext(out) {
    val vaults = thorgKernel
      .internalObjects()
      .newNoteLogic
      .getVaultChoicesForNoteCreation(request.noteName)

    vaults.map { vault ->
      VaultChoiceApiReply(
        name = vault.name,
        path = vault.directory.path.absoluteNormalizedPathStr,
      )
    }
  }
}
```

### Key Implementation Points

1. **Dependency Injection**:
   - `ThorgKernel` - Access to backend logic
   - `OutFactory` - For structured logging

2. **Controller Annotation**:
   - `@Controller(ServerInterfaceConstants.UrlPath.NewNote.PATH)`
   - Binds to `/new-note` base path

3. **Logging Setup**:
   - `out: Out = outFactory.getOutForClass(ControllerNewNote::class)`
   - Standard pattern for structured logging

4. **Request Context**:
   - `withRequestContext(out)` - Handles request lifecycle
   - Standard wrapper for all controller operations

5. **Backend Integration**:
   - Call: `kernel.internalObjects().newNoteLogic.getVaultChoicesForNoteCreation(noteName)`
   - Returns: `List<Vault>`

6. **Response Mapping**:
   - Map `Vault` objects to `VaultChoiceApiReply`
   - Extract only `name` and `directory.path.absoluteNormalizedPathStr`
   - Keeps API surface clean

## Implementation Steps

### Step 1: Create Directory Structure
```bash
mkdir -p kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/newNote
mkdir -p kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/newNote
```

### Step 2: Create Request Object
Create `GetVaultChoicesForNewNoteApiRequest.kt` as specified in plan_01_api_design.md

### Step 3: Create Response Object
Create `VaultChoiceApiReply.kt` as specified in plan_01_api_design.md

### Step 4: Update ServerInterfaceConstants
Add `NewNote` class with nested `Suffix` class inside `UrlPath` as specified in plan_01_api_design.md

### Step 5: Create Interface
Create `NewNoteOperations.kt` as specified in plan_01_api_design.md

### Step 6: Create Controller
Create `ControllerNewNote.kt` as specified above

### Step 7: Verify Compilation
```bash
./gradlew "thorgServer:compileKotlinJvm"
```

## Error Handling

### Exceptions
- Backend logic (`NewNoteLogic.getVaultChoicesForNoteCreation`) should throw `AsgardBaseException` descendants
- `withRequestContext` handles exception logging and response formatting
- No additional error handling needed in controller (follows pattern)

### Validation
- Backend logic validates `noteName`
- No controller-level validation needed (follows pattern)

## Logging

### Structured Logging Pattern
```kotlin
// Example of what backend logic might log:
out.info("getting_vault_choices", Val(noteName, ValType.NOTE_NAME))
```

Controller uses `withRequestContext(out)` which automatically:
- Logs request start/end
- Logs exceptions
- Provides request context to nested calls

## Dependencies

### Required Imports
All standard dependencies already present in thorgServer module:
- `com.asgard.core.out.*` (logging)
- `com.thorg.core.orchestration.ThorgKernel` (kernel access)
- `com.thorg.server.context.withRequestContext` (request handling)
- `io.micronaut.http.annotation.*` (HTTP annotations)

### No New Dependencies Needed
- All required functionality exists
- Pattern is well-established
- No additional libraries required

## Compilation Verification

After implementation, verify:
```bash
# Compile controller
./gradlew "thorgServer:compileKotlinJvm"

# Compile tests (after test creation)
./gradlew "thorgServer:compileTestKotlinJvm"
```

## Next Steps
After implementation:
1. Create unit tests (see plan_03_testing.md)
2. Create integration tests (see plan_03_testing.md)
3. Run full test suite
4. Verify endpoint works with real HTTP requests
