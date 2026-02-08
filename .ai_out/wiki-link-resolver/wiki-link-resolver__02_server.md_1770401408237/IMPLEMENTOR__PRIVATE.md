# IMPLEMENTOR Private State -- Phase 02: Server

## Status: COMPLETE (Review Feedback Addressed)

All 8 phases (A-H) implemented and verified. Review feedback addressed in iteration.

## Review Feedback Changes

### IMPORTANT #1: Moved WikiLinkResolverModelImpl to impl package
- Created: `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/WikiLinkResolverModelImpl.kt`
- Removed impl class from: `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/WikiLinkResolverModel.kt`
- Updated import in: `ThorgKernelBuilder.kt` (line 85: `com.thorg.core.kernel.impl.internalApi.vsc.WikiLinkResolverModelImpl`)
- Added import in: `WikiLinkResolverModelImplTest.kt` (since impl is now in different package from test)

### IMPORTANT #2: Split transclusion test assertions
- Split "THEN returns metadata fields" (5 assertions) into 5 individual `it` blocks
- Test count increased from 16 to 20

## Implementation Notes

### Gradle Module Names
- thorgCore: `thorgCore` (direct)
- thorgServer: `:kotlin-jvm:thorgServer` (nested under kotlin-jvm)

### Build Commands That Work
- Compile: `./gradlew thorgCore:compileKotlinJvm :kotlin-jvm:thorgServer:compileKotlin`
- Test model: `./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.kernel.itnernalApi.vsc.WikiLinkResolverModelImplTest"`
- Test controller: `export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.server.controller.vsc.WikiLinkResolverControllerIntegTest"`
- Full test: `export ASGARD_RUN_INTEG_TESTS=true && ./gradlew thorgCore:jvmTest :kotlin-jvm:thorgServer:test`

### Test Fix: NoteMocker ID Collision
- When creating multiple mock notes with the same name, `NoteMocker.mockNoteWithName` generates the same SHA-256 based ID.
- Fix: Added explicit `noteId` parameter to `mockNoteFull` helper and override `note.id` via `Mocker.every` when provided.
- This was needed for the `selectedNoteId` filtering test scenario.

### Pre-existing Failures
- `asgardGit:jvmTest`: SSH key file not found (NonMobileDefaultSSHKeyKeyPathProviderUnixyIntegTest) -- environment issue
- TS SSE integ test: Needs running server -- known pre-existing failure (845/846 pass)

### Key Patterns Used
- Controller pattern: `MarkdownEditorAutoCompleteController` (ThorgKernel + OutFactory constructor, withRequestContext wrapper)
- Model pattern: Interface in `kernel/itnernalApi/vsc/`, Impl in `kernel/impl/internalApi/vsc/` (matches existing codebase pattern)
- Test pattern: FakeNoteNameIndex (map-backed), NoteMocker + VaultMocker for mock notes
- DTO pattern: @Serdeable @Introspected for request, @Serdeable only for response (per PLAN_REVIEWER)

### URL Constants Structure
```
ThorgServerConstants.VSC.PerView.WikiLinkResolver.PATH = "/vsc/api/per-view/wiki-link-resolver"
ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.METADATA = "/metadata"
ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.TRANSCLUSION_CONTENT = "/transclusion-content"
```
