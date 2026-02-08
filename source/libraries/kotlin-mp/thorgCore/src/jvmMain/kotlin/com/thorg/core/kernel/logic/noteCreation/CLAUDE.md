## Note Creation Logic

Contains types and logic for determining if a note can be created.

### API Reply Types & Serialization

Types in this folder that are returned in API responses (e.g., `NoteCreationEligibilityApiReply`, `ExistingNoteForNavigation`, `NoteCreationEligibilityReason`) use kotlinx `@Serializable`.

**IMPORTANT**: When adding new `@Serializable` types that appear in API responses, you MUST register them in `SerdeConfiguration.kt` via `@SerdeImport`:

```kotlin
// In thorgServer/src/main/kotlin/com/thorg/server/config/SerdeConfiguration.kt
@SerdeImport(YourNewType::class)
```

Without this, Micronaut Serde cannot serialize the type, causing 500 errors.
