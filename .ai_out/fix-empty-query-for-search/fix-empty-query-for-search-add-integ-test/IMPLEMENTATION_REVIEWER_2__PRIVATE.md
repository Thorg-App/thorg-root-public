# Implementation Review - Private Notes

## Verdict: PASS

## Key Observations

### Serialization Chain Traced
1. `ControllerGetNotePreviews.bySearch()` -> returns `NotesPreviewApiReply`
2. `NotesPreviewApiReply` contains `noteCreationEligibility: NoteCreationEligibilityApiReply?`
3. Micronaut Serde (via `micronaut-serde-jackson`) serializes the response
4. `@SerdeImport(NoteCreationEligibilityApiReply::class)` in `SerdeConfiguration.kt` ensures Serde can handle the type
5. `@JsonInclude(ALWAYS)` at class level overrides the global `NON_NULL` from `AsgardJson.OBJECT_MAPPER`

### Why class-level is correct here vs field-level elsewhere
- Other classes use field-level because only specific fields need the override (e.g., `truncatedMarkdown: String` which can be `""`)
- `NoteCreationEligibilityApiReply` needs ALL nullable fields included (3 of 5 fields have defaults), so class-level is more concise

### Potential concern investigated: Does class-level `@JsonInclude(ALWAYS)` propagate to nested types?
- No. Jackson `@JsonInclude` at class level only affects the fields of THAT class, not the serialization strategy of nested object types.
- `ExistingNoteForNavigation` and `NoteCreationEligibilityReason` retain their own serialization behavior.

### Risk assessment
- Very low risk. Single annotation addition.
- jackson-databind already a dependency.
- Pattern used extensively in the codebase (field-level).
- Class-level is new but semantically identical to applying field-level to all fields.

### Build not verified
- Shell environment broken in sandbox (profile script `gt__where_are_we_env_checks.sh` fails with exit code 1 before any command runs).
- Cannot run `./gradlew buildLibs` or tests.
- Recommendation: Verify build passes in CI or local environment.

### No integration test for the serialization behavior
- The existing unit tests (`NoteCreationEligibilityApiReplyTest`) only test the `from()` conversion logic, not the JSON serialization output.
- The actual bug (empty-string/null fields omitted) would only be caught by a serialization test or an integration test hitting the API endpoint.
- Suggested as non-blocking improvement.
