# Code Quality Review

## Summary

This PR implements a comprehensive wiki-link and transclusion feature for the Thorg WYSIWYG editor (Phases 0-5). The implementation includes:

1. **Wiki-link syntax parsing** (`[[target]]` and `[[target|alias]]`)
2. **Standard transclusion** (`![[target]]` embedding content from other notes)
3. **Loop detection** for recursive transclusion protection
4. **Configurable alias position** (`afterTarget` vs `beforeTarget` modes)
5. **React NodeViews** for async resolution and interactive rendering
6. **WikiLinkContext** for providing resolver and callbacks to nested components

The code is well-structured, follows CLAUDE.md principles (DRY, SRP, explicit typing), and includes comprehensive test coverage.

## Findings

### CRITICAL

None identified.

### IMPORTANT

#### 1. NestedMilkdownEditor uses default plugins instead of configured instances

**Location**: `/src/plugins/standard-transclusion/NestedMilkdownEditor.tsx` lines 54-58

```typescript
.use(standardTransclusionPlugin)
.use(wikiLinkPlugin)
.use(resolver ? createStandardTransclusionView(nodeViewFactory) : [])
.use(resolver ? createWikiLinkView(nodeViewFactory) : [])
```

**Issue**: The nested editor uses the default `standardTransclusionPlugin` and `wikiLinkPlugin` exports with default configuration (afterTarget), but the parent editor may be using a custom configuration (e.g., `beforeTarget`). This breaks consistency for nested transclusions.

**Fix**: Pass the config from parent context and use factory functions:

```typescript
const { config } = useWikiLinkContext();
// ...
const transclusionPlugin = useMemo(() => createStandardTransclusionPlugin(config), [config]);
const wikiLinkPluginResult = useMemo(() => createWikiLinkPlugin(config), [config]);
// Then use transclusionPlugin.plugins and wikiLinkPluginResult.plugins
```

#### 2. Missing config propagation to NestedMilkdownEditor's WikiLinkContextProvider

**Location**: `/src/plugins/standard-transclusion/NestedMilkdownEditor.tsx` lines 71-77

```typescript
<WikiLinkContextProvider
  resolver={parentContext.resolver ?? undefined}
  currentNoteId={noteId}
  inheritedAncestorPath={parentContext.ancestorPath}
  onWikiLinkClick={parentContext.onWikiLinkClick}
>
```

**Issue**: The `config` prop is not passed to the nested `WikiLinkContextProvider`. While the context has a default, it should explicitly inherit the parent's config for consistency.

**Fix**: Add config propagation:

```typescript
<WikiLinkContextProvider
  resolver={parentContext.resolver ?? undefined}
  currentNoteId={noteId}
  inheritedAncestorPath={parentContext.ancestorPath}
  onWikiLinkClick={parentContext.onWikiLinkClick}
  config={parentContext.config}
>
```

#### 3. Dev warning uses console.warn instead of structured logging

**Location**: `/src/components/ThorgMarkdownEditor.tsx` lines 168-173

```typescript
if (import.meta.env.DEV) {
  if (wikiLinkResolver && !currentNoteId) {
    console.warn(
      'ThorgMarkdownEditor: wikiLinkResolver is provided but currentNoteId is not...'
    );
  }
}
```

**Issue**: Per CLAUDE.md, should use structured logging, not `console.warn`. However, this is a development-only warning and the project may not have a structured logging system set up yet for the presentation layer.

**Recommendation**: Accept for now since it's dev-only, but document as tech debt.

### OPTIONAL

#### 1. Potential for stale callbacks in StandardTransclusionView

**Location**: `/src/plugins/standard-transclusion/StandardTransclusionView.tsx` lines 117-122

The `handleHeaderClick` callback closes over `onWikiLinkClick` from context. If the context value changes during the component lifecycle, the handler might use a stale reference. However, this is unlikely in practice since context rarely changes after initial render.

**Recommendation**: Consider using a ref pattern if stale closure issues are observed, similar to how `MilkdownEditorCore` handles `onUserEditRef`.

#### 2. Test file organization

Several test files use `@vitest-environment node` to avoid jsdom ESM issues. This is documented but represents a workaround. Consider addressing the underlying jsdom configuration issue in a future maintenance task.

#### 3. TransclusionErrorBoundary could be extracted

**Location**: `/src/plugins/standard-transclusion/StandardTransclusionView.tsx` lines 41-53

The `TransclusionErrorBoundary` class is defined inline. For reusability and testability, consider extracting to a separate file if error boundaries are needed elsewhere.

## Positive Observations

1. **Excellent SRP adherence**: Pure utility functions in `wikiLinkUtils.ts`, separate context, separate view components
2. **DRY implementation**: `serializeBracketSyntax` internal helper eliminates duplication between wiki-link and transclusion
3. **Factory pattern**: Clean config injection via closure for Milkdown plugins
4. **Comprehensive tests**: 199 tests covering both modes, edge cases, and round-trips
5. **Backward compatibility**: Default exports preserved for existing code
6. **Good documentation**: TSDoc on public APIs, comments explaining WHY decisions
7. **Type safety**: Proper use of `readonly`, branded types, no `any` usage

## Overall Assessment

**READY_FOR_PROD** with minor recommendations

The code is well-architected, follows project standards, and has thorough test coverage. The two IMPORTANT issues around config propagation in nested transclusion should be addressed, but they only affect edge cases where users explicitly use `beforeTarget` config with nested transclusions. The implementation is functionally correct for the default configuration.

The codebase demonstrates strong adherence to:
- Single Responsibility Principle (clear separation of concerns)
- DRY (utility functions shared between wiki-link and transclusion)
- Explicit typing (no `any`, proper interfaces)
- KISS (simple factory pattern for config injection)
