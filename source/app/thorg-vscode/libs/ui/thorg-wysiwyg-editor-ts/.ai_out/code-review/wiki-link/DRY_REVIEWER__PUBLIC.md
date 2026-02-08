# DRY Principle Review

## Summary

This review covers the wiki-link feature implementation including:
- Wiki-link plugin (`src/plugins/wiki-link/`) - `[[target|alias]]` syntax
- Standard transclusion plugin (`src/plugins/standard-transclusion/`) - `![[target|alias]]` syntax
- Shared utilities (`wikiLinkUtils.ts`) for parsing and serialization
- Context system for resolver injection
- Type definitions and constants

## Findings

### CRITICAL

None identified.

### IMPORTANT

**1. Similar Structure Between `remarkWikiLink.ts` and `remarkStandardTransclusion.ts`**

Both files follow an identical pattern:
- Type guard `isTextNode()` duplicated in both files (lines 26-33 in each)
- Near-identical `parseXXXFromText()` function structure
- Near-identical `createRemarkXXX()` function structure

Files:
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/wiki-link/remarkWikiLink.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/submodules/thorg-wysiwyg-editor-ts/src/plugins/standard-transclusion/remarkStandardTransclusion.ts`

**Assessment**: This is **acceptable knowledge separation**. While the code structure is similar, wiki-links (`[[...]]`) and transclusions (`![[...]]`) represent **different knowledge domains** - one creates links, the other embeds content. They may evolve independently (e.g., transclusions might need block-level handling, different MDAST types, different error states). The shared utility `extractTargetAndAlias` already abstracts the common alias-parsing knowledge.

**Recommendation**: No immediate action needed. If future requirements cause these to change together consistently, consider a generic `createBracketSyntaxParser` factory. For now, the separation is correct.

**2. Similar Test File Structure**

Test files `remarkWikiLink.test.ts` and `remarkStandardTransclusion.test.ts` have very similar test cases. This is acceptable because:
- Tests document the behavior of each module independently
- Test code duplication does not create maintenance burden if the knowledge being tested is different
- The tests verify different MDAST node types (`wikiLink` vs `standardTransclusion`)

**Assessment**: Acceptable. Tests for different features should be independent even if structurally similar.

### OPTIONAL

**1. Type Guard Pattern Could Be Centralized**

The `isTextNode()` type guard appears in both remark plugins:

```typescript
function isTextNode(node: unknown): node is Text {
  return (
    typeof node === 'object' &&
    node !== null &&
    'type' in node &&
    (node as { type: unknown }).type === 'text'
  );
}
```

This could be moved to a shared utility, but:
- It's a small, simple function (4 lines)
- TypeScript's type narrowing benefits from local definitions
- The duplication is code duplication, not knowledge duplication

**Recommendation**: Optional cleanup. Could extract to `src/plugins/shared/mdastUtils.ts` if more MDAST utilities are needed later.

**2. parseMarkdown Match Functions Have Similar Pattern**

Both `wikiLinkNode.ts` and `standardTransclusionNode.ts` have identical match function structure:

```typescript
match: (mdastNode: unknown): mdastNode is WikiLinkMdastNode => {
  return (
    typeof mdastNode === 'object' &&
    mdastNode !== null &&
    'type' in mdastNode &&
    (mdastNode as { type: unknown }).type === 'wikiLink' // or 'standardTransclusion'
  );
}
```

**Assessment**: This is acceptable. The knowledge being encoded (how to identify each MDAST type) is different. A generic type guard factory would add indirection without significant benefit.

**3. CSS Files Share Similar Structure**

`wikiLink.css` and `standardTransclusion.css` both use the same CSS variable naming pattern and similar state-based styling. This is intentional design consistency, not knowledge duplication.

## Positive DRY Observations

The codebase demonstrates **excellent DRY practices**:

1. **`wikiLinkUtils.ts`** - Centralizes the alias position interpretation logic in `extractTargetAndAlias()` and serialization in `serializeBracketSyntax()`. Both wiki-link and transclusion use these utilities.

2. **`constants.ts`** - Defines `WIKI_LINK_ALIAS_DIVIDER` and `WIKI_LINK_PATTERN_CORE` in one place, used by all parsing code.

3. **Type system** - `AliasPosition`, `WikiLinkConfig`, and `WikiLinkResolver` types are defined once and shared.

4. **Configuration pattern** - Both plugins support configurable alias position through the same `WikiLinkConfig` interface.

5. **Context system** - `WikiLinkContext` provides resolver injection without prop drilling.

6. **`serializeBracketSyntax()`** - Internal helper handles both wiki-link and transclusion serialization with a prefix parameter, eliminating serialization logic duplication.

## Overall Assessment

**READY_FOR_PROD**

The code demonstrates mature understanding of the DRY principle. The authors correctly identified that wiki-links and transclusions, while syntactically similar, represent different knowledge domains that may evolve independently. The shared utilities (`wikiLinkUtils.ts`, `constants.ts`) properly abstract the common knowledge (alias parsing, bracket syntax serialization) while keeping domain-specific code separate.

The minor code similarities between the two plugins are structural (how Milkdown plugins are written) rather than knowledge duplication. Forcing these into a shared abstraction would create coupling between features that should remain independent.
