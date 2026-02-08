# Implementation Review: Move wiki-link-types.ts to thorg-core-data-only-ts

## Summary

The implementation correctly moves pure data types (`AliasPosition`, `WikiLinkConfig`, `WikiLinkTarget`, `WikiLinkMetadata`, `NoteContent`, `TransclusionNote`, `WikiLinkResolver`, and `DEFAULT_WIKI_LINK_CONFIG`) from `thorg-wysiwyg-editor-ts/src/external/` to `thorg-core-data-only-ts/src/data/wiki-link/`.

All tests pass (641 unit tests in thorg-wysiwyg-editor-ts, sanity check, and full compile).

## Review Checklist

### 1. New file location correct?

**PASS**

- File created at: `libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts`
- All types present and properly documented:
  - `AliasPosition` (type)
  - `WikiLinkConfig` (interface)
  - `DEFAULT_WIKI_LINK_CONFIG` (const)
  - `WikiLinkTarget` (interface)
  - `WikiLinkMetadata` (interface)
  - `NoteContent` (interface)
  - `TransclusionNote` (interface)
  - `WikiLinkResolver` (interface)
- Barrel exports correctly configured:
  - `libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/index.ts` exports from `wiki-link-types.ts`
  - `libs/core-shared/thorg-core-data-only-ts/src/data/index.ts` exports from `wiki-link` module
  - `libs/core-shared/thorg-core-data-only-ts/src/index.ts` exports from `data` module

### 2. Imports updated correctly?

**PASS**

Sample verification of updated imports:
- `wikiLinkNode.ts`: `import { DEFAULT_WIKI_LINK_CONFIG, type WikiLinkConfig } from '@thorg/core-data-only';`
- `WikiLinkContext.tsx`: `import { DEFAULT_WIKI_LINK_CONFIG, type WikiLinkConfig, type WikiLinkTarget, type WikiLinkResolver } from '@thorg/core-data-only';`

External barrel (`src/external/index.ts`) correctly re-exports types from `@thorg/core-data-only` for backward compatibility:
```typescript
export type {
  AliasPosition,
  WikiLinkConfig,
  WikiLinkTarget,
  WikiLinkMetadata,
  NoteContent,
  TransclusionNote,
  WikiLinkResolver,
} from '@thorg/core-data-only';

export { DEFAULT_WIKI_LINK_CONFIG } from '@thorg/core-data-only';
```

### 3. No orphaned imports?

**PASS**

Grep for old relative imports shows no orphaned imports in actual source code. The only matches are:
- The barrel file in thorg-core-data-only-ts itself (expected)
- Old `.ai_out` documentation files (not source code)

Original file correctly deleted: `libs/ui/thorg-wysiwyg-editor-ts/src/external/wiki-link-types.ts` no longer exists.

### 4. Layer dependencies correct?

**PASS**

- thorg-wysiwyg-editor-ts (Purple layer, React-dependent) correctly depends on thorg-core-data-only-ts (Green layer, NodeJS-free, React-free)
- The dependency was already present in package.json: `"@thorg/core-data-only": "file:../../core-shared/thorg-core-data-only-ts"`
- No circular dependencies introduced
- thorg-core-data-only-ts remains a pure data library with no external dependencies

### 5. Documentation consistency?

**NEEDS UPDATE**

The CLAUDE.md for thorg-wysiwyg-editor-ts still references `wiki-link-types.ts` as being in `src/external/`:

File: `libs/ui/thorg-wysiwyg-editor-ts/ai_input/memory/auto_load/0_project_overview.md`

Line 42 states:
```
  - `wiki-link-types.ts` - Consumer-facing type contracts
```

This should be updated to reflect that:
1. The types are now sourced from `@thorg/core-data-only`
2. The external barrel re-exports them for backward compatibility

## Verdict: APPROVED (with minor doc update recommended)

The implementation is correct and complete. All tests pass.

### Recommended Follow-up (Non-blocking)

Update `libs/ui/thorg-wysiwyg-editor-ts/ai_input/memory/auto_load/0_project_overview.md` to clarify that wiki-link types are now sourced from `@thorg/core-data-only` and re-exported via the external barrel for backward compatibility.

Suggested change for line 42:
```
  - `index.ts` - Barrel file exporting the public API (re-exports wiki-link types from @thorg/core-data-only)
```

Or remove the `wiki-link-types.ts` line entirely since it no longer exists as a separate file in external/.

---

**Review completed**: 2026-02-05
**Tests verified**: 641 unit tests passed, sanity check passed, compile succeeded
