# Completed: Align TypeScript Client with Server API Changes

## What was done

Updated the TypeScript client to use separate response types for native and webview editor changes, aligning with the server API changes.

**Changes:**
- Replaced unified `MarkdownEditorChangeApiResponse` with type-specific responses
- `sendChangeFromNative` now returns `Promise<NativeEditorChangeApiResponse>`
- `sendChangeFromWebview` now returns `Promise<WebviewEditorChangeApiResponse>`

## Files modified

### `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.ts`
- Added type aliases for `NativeEditorChangeApiResponse` and `WebviewEditorChangeApiResponse` from `@thorg/kotlin-core-shared`
- Removed old `MarkdownEditorChangeApiResponse` type alias
- Updated interface method return types
- Updated documentation to reflect status values for each endpoint:
  - **Native**: PROCESSED, DROPPED_AS_ECHO, VALIDATION_ERROR, MALFORMED, FRONTMATTER_NOT_PRESENT, FRONTMATTER_MISSING_ID
  - **Webview**: PROCESSED, DROPPED_AS_ECHO, VALIDATION_ERROR
- Updated re-exports to export new types

### `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/MarkdownEditorThorgServerClientImpl.ts`
- Updated imports to use new response types
- Updated method implementations with correct return types and generic parameters

### `libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/index.ts`
- Updated exports to export `NativeEditorChangeApiResponse` and `WebviewEditorChangeApiResponse` instead of `MarkdownEditorChangeApiResponse`

## Tests

- Compilation verification via `npm run compile:core` - PASSED (exit code 0)

## Notes

- All types are sourced from `@thorg/kotlin-core-shared` via the path `com.thorg.core.shared.vsc.*`
- The change follows the existing pattern in the codebase of creating type aliases for Kotlin-JS types
- No consumers of the old `MarkdownEditorChangeApiResponse` type were found in source code (only in `.ai_out/` documentation)
