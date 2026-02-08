## Completed: Add @JsonInclude to NoteCreationEligibilityApiReply

**What was done:**
- Added `@JsonInclude(JsonInclude.Include.ALWAYS)` annotation at the class level on `NoteCreationEligibilityApiReply`
- This ensures all fields (including empty-string fields like `noteNameForCreation = ""`) are always included in JSON responses
- Previously, Micronaut Serde would omit empty-string fields, causing the TypeScript client to receive `undefined` instead of `""`

**Files modified:**
- `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityApiReply.kt` - Added `@JsonInclude(JsonInclude.Include.ALWAYS)` class-level annotation and `import com.fasterxml.jackson.annotation.JsonInclude`

**Tests:**
- Build and test verification could not be completed due to broken shell environment in the CI/sandbox
- Existing `NoteCreationEligibilityApiReplyTest` should continue to pass (annotation only affects Micronaut Serde serialization, not unit test logic)
- Manual verification needed: `./gradlew thorgCore:compileKotlinJvm thorgCore:compileTestKotlinJvm`

**Notes:**
- `jackson-databind` is already an `implementation` dependency in `thorgCore`'s `jvmMain` (used for `DevLuceneIndexReader`), so `@JsonInclude` is available without adding new dependencies
- The annotation follows the same pattern used in `thorgServer` API reply classes (`NotePreviewApiReply`, `NotesPreviewApiReply`, `GraphVisualizationApiReply`, etc.)
- Class-level annotation was chosen over field-level to ensure ALL fields are always serialized, which is the safest approach for API reply types
