# Architecture Review

## Summary

This diff implements wiki-link (`[[target]]`) and transclusion (`![[target]]`) support for the Thorg WYSIWYG editor. The implementation includes:

1. **Core Types**: `WikiLinkConfig`, `AliasPosition`, `WikiLinkResolver`, `WikiLinkTarget`, `WikiLinkMetadata`, `NoteContent`
2. **Milkdown Plugins**: Remark parsers, ProseMirror node schemas, input rules, and React NodeViews for both wiki-links and transclusions
3. **Context System**: `WikiLinkContextProvider` for dependency injection of resolvers and config
4. **Configurable Alias Position**: Support for both `afterTarget` (`[[target|alias]]`) and `beforeTarget` (`[[alias|target]]`) modes
5. **Loop Detection**: Infrastructure for detecting circular transclusion references

The implementation spans approximately 6000+ lines of new code across ~35 new files.

## Findings

### CRITICAL

None identified.

### IMPORTANT

**1. Plugin Loading Order Dependency**

The code correctly documents that transclusion must load before wiki-link:

```typescript
// src/components/ThorgMarkdownEditor.tsx:130-132
// IMPORTANT: Transclusion must be loaded BEFORE wiki-link so ![[...]] is parsed
// before [[...]] (transclusion pattern includes the !, wiki-link pattern doesn't)
.use(transclusionPlugin.plugins)
.use(wikiLinkPluginResult.plugins)
```

This is correct but fragile. Consider encapsulating this ordering requirement in a combined factory function to prevent future misuse.

**Recommendation**: Create `createWikiFeaturePlugins(config)` that returns both plugins in correct order.

**2. NodeView Identity Requirement**

The code correctly documents that `$view` matches by object identity:

```typescript
// CRITICAL: Pass the same nodeSchema instances that were used above
.use(resolver ? createStandardTransclusionView(nodeViewFactory, transclusionPlugin.nodeSchema) : [])
.use(resolver ? createWikiLinkView(nodeViewFactory, wikiLinkPluginResult.nodeSchema) : [])
```

This is a subtle requirement that could cause silent failures if violated. The factory pattern with returned `nodeSchema` is the right approach.

**3. Dev Warning for Missing currentNoteId**

```typescript
// src/components/ThorgMarkdownEditor.tsx:174-179
if (wikiLinkResolver && !currentNoteId) {
  console.warn(
    'ThorgMarkdownEditor: wikiLinkResolver is provided but currentNoteId is not. ' +
    'currentNoteId is required for loop detection in transclusion.'
  );
}
```

This is a runtime warning rather than a type-level enforcement. The current approach is acceptable for backward compatibility, but consider making `currentNoteId` required when `wikiLinkResolver` is provided via discriminated union types in a future iteration.

### OPTIONAL

**1. CSS Variables Organization**

`src/styling/editor-variables.css` defines themeable CSS variables. This is well-structured and follows the CLAUDE.md principle of explicit, discoverable configuration.

**2. Test Environment Workaround**

Tests use `@vitest-environment node` to avoid jsdom ESM module issues. This is documented and acceptable as a workaround for a known infrastructure issue.

**3. Inline Type Assertions**

Some files use `as unknown as CustomType` patterns for custom MDAST types:

```typescript
const transclusion = mdastNode as unknown as StandardTransclusionMdastNode;
```

This is acceptable given Milkdown's type system limitations for custom MDAST nodes.

## Architecture Compliance

### Strengths

1. **Layer Separation**: The implementation correctly keeps the library VSCode-agnostic. All dependencies are on React, Milkdown, and ProseMirror - no Node.js or VSCode-specific imports in core code.

2. **Dependency Direction**: Clean dependency flow:
   - `types/` - no dependencies (pure types)
   - `constants/` - no dependencies
   - `context/` - depends on types
   - `plugins/` - depends on types, constants, utilities
   - `components/` - depends on all above

3. **Factory Pattern for Config Injection**: Correctly uses factory functions (`createWikiLinkPlugin`, `createRemarkWikiLink`, etc.) because Milkdown's plugin system doesn't support runtime config. Config is captured via closure - this is the idiomatic pattern for Milkdown.

4. **Context-Based Dependency Injection**: `WikiLinkContextProvider` provides resolver and callbacks without prop drilling. Views access via `useWikiLinkContext()`. This follows React best practices.

5. **DRY Principle**: `wikiLinkUtils.ts` centralizes alias extraction and serialization logic, shared by both wiki-link and transclusion plugins.

6. **SRP Adherence**:
   - `remarkWikiLink.ts` - MDAST parsing only
   - `wikiLinkNode.ts` - ProseMirror schema only
   - `wikiLinkInputRule.ts` - Live typing only
   - `WikiLinkView.tsx` - React rendering only
   - `wikiLinkView.ts` - Milkdown $view registration only

7. **Immutability**: All type interfaces use `readonly` properties.

8. **Explicit Types**: Clear named types (`WikiLinkTarget`, `WikiLinkMetadata`) instead of inline object literals.

### Potential Concerns (Not Blocking)

**Plugin Composition Complexity**: The `MilkdownEditorCore` now has multiple `useMemo` calls and conditional plugin loading. While correct, this increases cognitive load. Consider extracting to a custom hook (`useWikiPlugins`) in future refactoring.

**Transclusion as Inline Node**: The transclusion is defined as `group: 'inline'` but rendered as block via CSS (`display: block`). The code documents this as "V1 simplicity" which is acceptable, but be aware this may need revisiting for complex document structures.

## Simplification Opportunities

1. **Combined Plugin Factory**: Consider `createThorgWikiPlugins(config)` that returns both wiki-link and transclusion plugins in correct order with their schemas.

2. **Config Validation**: Move the `currentNoteId` requirement to type level using discriminated unions:
   ```typescript
   type WithResolver = { wikiLinkResolver: WikiLinkResolver; currentNoteId: string; ... }
   type WithoutResolver = { wikiLinkResolver?: undefined; currentNoteId?: undefined; ... }
   type ThorgEditorProps = (WithResolver | WithoutResolver) & BaseProps;
   ```

These are minor improvements for future consideration, not blocking issues.

## Decision Points for Human Review

None requiring immediate decision. The implementation follows established patterns and the approved plan.

## Overall Assessment

**APPROVED**

The architecture is sound, follows CLAUDE.md principles (DRY, SRP, KISS, Explicit), and maintains proper layer separation. The implementation correctly leverages Milkdown's plugin architecture with appropriate factory patterns for configuration injection. No VSCode or Node.js dependencies leak into this presentation-layer library.

Key architectural decisions are well-documented in code comments, particularly around plugin loading order and NodeView identity requirements.

Test coverage appears comprehensive with 174+ tests covering both alias position modes, edge cases, and round-trip serialization.
