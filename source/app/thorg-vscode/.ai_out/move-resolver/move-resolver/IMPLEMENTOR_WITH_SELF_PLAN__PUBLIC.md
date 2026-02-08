# Completed: Move wiki-link-types.ts to thorg-core-data-only-ts

## What was done

- Moved pure data types from `thorg-wysiwyg-editor-ts/src/external/wiki-link-types.ts` to `thorg-core-data-only-ts/src/data/wiki-link/`
- Updated all ~25 import references in thorg-wysiwyg-editor-ts to use the library import `@thorg/core-data-only`
- Updated the external barrel file to re-export types from the library (maintaining backward compatibility for external consumers)
- Deleted the original file

## Files created

| File | Description |
|------|-------------|
| `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts` | New home for wiki-link types |
| `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/index.ts` | Barrel file for wiki-link module |

## Files modified

### Core library (thorg-core-data-only-ts)
- `libs/core-shared/thorg-core-data-only-ts/src/data/index.ts` - Added export from wiki-link module

### thorg-wysiwyg-editor-ts (updated imports to use library)
- `src/external/index.ts` - Re-exports types from `@thorg/core-data-only`
- `src/external/ThorgMarkdownEditor.tsx`
- `src/internal/context/WikiLinkContext.tsx`
- `src/internal/context/WikiLinkContext.test.tsx`
- `src/internal/plugins/wikiFeaturePlugins.ts`
- `src/internal/plugins/wikiFeaturePlugins.test.ts`
- `src/internal/plugins/wiki-link/index.ts`
- `src/internal/plugins/wiki-link/wikiLinkNode.ts`
- `src/internal/plugins/wiki-link/wikiLinkInputRule.ts`
- `src/internal/plugins/wiki-link/wikiLinkUtils.ts`
- `src/internal/plugins/wiki-link/wikiLinkUtils.test.ts`
- `src/internal/plugins/wiki-link/remarkWikiLink.ts`
- `src/internal/plugins/wiki-link/WikiLinkView.tsx`
- `src/internal/plugins/wiki-link/WikiLinkView.test.tsx`
- `src/internal/plugins/standard-transclusion/index.ts`
- `src/internal/plugins/standard-transclusion/standardTransclusionNode.ts`
- `src/internal/plugins/standard-transclusion/remarkStandardTransclusion.ts`
- `src/internal/plugins/standard-transclusion/buildTabNotes.ts`
- `src/internal/plugins/standard-transclusion/buildTabNotes.test.ts`
- `src/internal/plugins/standard-transclusion/TabNote.ts`
- `src/internal/dev/DevWikiResolver.ts`
- `src/internal/dev/DevWikiResolver.test.ts`
- `src/internal/dev/DevBootstrapApp.tsx`
- `src/test/fixtures/mockWikiLinkResolver.ts`

## Files deleted
- `libs/ui/thorg-wysiwyg-editor-ts/src/external/wiki-link-types.ts` - Original location (now moved)

## Tests

- **thorg-wysiwyg-editor-ts**: 641 tests passed
- **Compilation**: `./compile.sh` succeeded

## Notes

- No dependency changes needed as thorg-wysiwyg-editor-ts already depended on `@thorg/core-data-only`
- The external barrel (`src/external/index.ts`) re-exports the types, maintaining backward compatibility for any external consumers who import from `thorg_thorg-wysiwyg-editor-ts`
- Types moved: `AliasPosition`, `WikiLinkConfig`, `WikiLinkTarget`, `WikiLinkMetadata`, `NoteContent`, `TransclusionNote`, `WikiLinkResolver`
- Const moved: `DEFAULT_WIKI_LINK_CONFIG`
- Pre-existing test failures in thorg-presentation (unrelated to this change) - missing `thorg_thorg-ui-test-tools` import
