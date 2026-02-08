# API Design: NewNoteOperations

## URL Structure

### Base Path
```
/new-note
```

### Full Endpoint
```
POST /new-note/vault-choices
```

## Request Object

### File Location
```
kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/newNote/GetVaultChoicesForNewNoteApiRequest.kt
```

### Implementation
```kotlin
package com.thorg.serverInterface.data.request.newNote

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Serdeable
data class GetVaultChoicesForNewNoteApiRequest(
  val noteName: String,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}
```

### Fields
- `noteName: String` - The name of the note to be created (used by backend logic to determine valid vault choices)

## Response Object

### File Location
```
kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/newNote/VaultChoiceApiReply.kt
```

### Implementation
```kotlin
package com.thorg.serverInterface.data.response.newNote

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Serdeable
data class VaultChoiceApiReply(
  val name: String,
  val path: String,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}
```

### Fields
- `name: String` - The vault name (from `Vault.name`)
- `path: String` - The vault directory path (from `Vault.directory.path.absoluteNormalizedPathStr`)

### Design Rationale
- **Minimal API Surface**: Only expose what's needed for client
- **Serialization Safe**: Avoid `File`/`Directory` objects in API
- **Clear Fields**: Explicit `name` and `path` instead of nested objects

## URL Constants

### File Location
```
kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ServerInterfaceConstants.kt
```

### Addition to ServerInterfaceConstants
```kotlin
// Add inside the existing UrlPath class (after VisitHistory, before Health)
class UrlPath {
  // ... existing classes ...

  /** New note operations */
  class NewNote {
    companion object {
      /** Base path for all new note operations. Example: "/new-note" */
      const val PATH = "/new-note"
    }

    /** Suffixes for specific new note actions, relative to NewNote.PATH */
    class Suffix {
      companion object {
        /** Path suffix for vault choices endpoint. Example: "/vault-choices" */
        const val VAULT_CHOICES = "/vault-choices"
      }
    }
  }
}
```

### Location in File
Add inside `UrlPath` class after `VisitHistory` class (around line 179), before `Health` class.

## Interface Definition

### File Location
```
kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/thorg/api/NewNoteOperations.kt
```

### Implementation
```kotlin
package com.thorg.server.controller.thorg.api

import com.thorg.serverInterface.ServerInterfaceConstants
import com.thorg.serverInterface.data.request.newNote.GetVaultChoicesForNewNoteApiRequest
import com.thorg.serverInterface.data.response.newNote.VaultChoiceApiReply
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Post

/**
 * Operations for creating new notes.
 */
interface NewNoteOperations {

  @Post(
    uri = ServerInterfaceConstants.UrlPath.NewNote.Suffix.VAULT_CHOICES,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun getVaultChoicesForNoteCreation(
    @Body request: GetVaultChoicesForNewNoteApiRequest,
  ): List<VaultChoiceApiReply>
}
```

### Key Points
- POST method (follows pattern, even though GET is semantically correct)
- Returns `List<VaultChoiceApiReply>` (backend returns `List<Vault>`, we map to API type)
- Uses `@Body` annotation for request
- Produces JSON response

## API Contract Summary

| Aspect | Value |
|--------|-------|
| HTTP Method | POST |
| URL Path | `/new-note/vault-choices` |
| Request Content-Type | application/json |
| Response Content-Type | application/json |
| Request Body | `{ "noteName": "string" }` |
| Response Body | `[{ "name": "string", "path": "string" }, ...]` |
| Backend Method | `kernel.internalObjects().newNoteLogic.getVaultChoicesForNoteCreation(noteName)` |
