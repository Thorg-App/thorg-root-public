# Phase 5: Alias Configuration - Implementation Plan

## Problem Understanding

### Goal
Add configurable alias position support for wiki-link syntax, allowing users to choose between:
- `afterTarget`: `[[target|alias]]` (Obsidian/Wikipedia style - **default**)
- `beforeTarget`: `[[alias|target]]` (some other wiki systems)

### Constraints
- Config must flow through WikiLinkContext to all wiki-link components
- Config is per-editor (via props), not global
- Editor recreation on config change is acceptable (not a hot-swap)
- PIPE character (`|`) remains the standard divider (not configurable)

### Assumptions
- Both parsing modes support the same features (basic links, aliases, transclusion)
- The regex pattern `WIKI_LINK_PATTERN_CORE` captures correctly regardless of interpretation
- Config affects only the semantic interpretation of captured groups, not the regex itself

---

## High-Level Architecture

```
ThorgMarkdownEditor
  |
  +-- Props (extended)
  |     +-- wikiLinkConfig?: WikiLinkConfig  // NEW: alias position config
  |
  +-- WikiLinkContext (extended)
  |     +-- config: WikiLinkConfig           // NEW: passed to context
  |
  +-- Parsing Layer (utilities)
  |     +-- extractTargetAndAlias(g1, g2, position)  // NEW: interprets captures
  |     +-- serializeBracketSyntax(target, alias, position, prefix)  // NEW: shared
  |
  +-- Plugin Factories (closure-based)
        +-- createWikiLinkPlugin(config)           // NEW: factory
        +-- createStandardTransclusionPlugin(config)  // NEW: factory
```

### Data Flow

1. Consumer passes `wikiLinkConfig` prop to `ThorgMarkdownEditor`
2. Editor passes config to `WikiLinkContextProvider`
3. Plugin factories capture config via closure at creation time
4. `toMarkdown` accesses captured config for serialization
5. Remark plugins use utility functions that respect config

---

## Implementation Phases

### Phase 5.1: Types and Constants

**Goal**: Define the `WikiLinkConfig` interface and default configuration.

**Files Affected**:
- `src/types/wiki-link.ts`
- `src/types/index.ts`

**Key Steps**:
1. Add `AliasPosition` type: `'afterTarget' | 'beforeTarget'`
2. Add `WikiLinkConfig` interface with `aliasPosition` property
3. Add `DEFAULT_WIKI_LINK_CONFIG` constant with `aliasPosition: 'afterTarget'`
4. Export from `src/types/index.ts`

**Dependencies**: None

**Verification**: TypeScript compilation passes, types are exported

---

### Phase 5.2: Pure Utility Functions for Parsing/Serialization

**Goal**: Create pure, testable utility functions for alias handling.

**Files Affected**:
- `src/plugins/wiki-link/wikiLinkUtils.ts` (NEW)
- `src/plugins/wiki-link/wikiLinkUtils.test.ts` (NEW)

**Key Steps**:

1. Create `extractTargetAndAlias(group1: string, group2: string | undefined, aliasPosition: AliasPosition)`:
   - Returns `{ target: string, alias: string }`
   - When `afterTarget`: group1 = target, group2 = alias
   - When `beforeTarget`: group1 = alias (if group2 exists), group2 = target (if group2 exists)
   - Edge case: no alias (group2 undefined) -> target = group1, alias = ''

2. Create internal `serializeBracketSyntax(target: string, alias: string, aliasPosition: AliasPosition, prefix: '' | '!')`:
   - DRY helper used by both wiki-link and transclusion serialization
   - Returns `${prefix}[[...]]` with correct alias ordering

3. Export convenience wrappers:
   - `serializeWikiLinkSyntax(target, alias, aliasPosition)` -> calls `serializeBracketSyntax` with empty prefix
   - `serializeTransclusionSyntax(target, alias, aliasPosition)` -> calls `serializeBracketSyntax` with `!` prefix

4. **Unit tests** (comprehensive, including edge cases):
   - Basic `afterTarget`: `[[note|display]]` -> target="note", alias="display"
   - Basic `beforeTarget`: `[[display|note]]` -> target="note", alias="display"
   - No alias: `[[note]]` -> target="note", alias="" (both modes)
   - Empty strings handling
   - Serialization round-trip tests
   - **Multiple pipes edge case**: `[[a|b|c]]` -> first pipe is divider, so:
     - In `afterTarget`: target="a", alias="b|c"
     - In `beforeTarget`: target="b|c", alias="a"
   - Test explicitly documents that first `|` is the divider (regex captures this way)

**Dependencies**: Phase 5.1 (types)

**Verification**: All utility tests pass

---

### Phase 5.3: WikiLinkContext Extension

**Goal**: Add `config` to WikiLinkContext for downstream access.

**Files Affected**:
- `src/context/WikiLinkContext.tsx`
- `src/context/WikiLinkContext.test.tsx`

**Key Steps**:
1. Add `config: WikiLinkConfig` to `WikiLinkContextValue` interface
2. Add `config?: WikiLinkConfig` to `WikiLinkContextProviderProps`
3. Update provider to use `props.config ?? DEFAULT_WIKI_LINK_CONFIG`
4. Update `useWikiLinkContext` return type
5. Update tests for config propagation

**Dependencies**: Phase 5.1 (types)

**Verification**: Context tests pass, config defaults correctly

---

### Phase 5.4: Remark Plugin Updates

**Goal**: Update remark plugins to use utility functions with config.

**Files Affected**:
- `src/plugins/wiki-link/remarkWikiLink.ts`
- `src/plugins/wiki-link/remarkWikiLink.test.ts`
- `src/plugins/standard-transclusion/remarkStandardTransclusion.ts`
- `src/plugins/standard-transclusion/remarkStandardTransclusion.test.ts`

**Key Steps**:

1. Update `parseWikiLinksFromText` to accept `aliasPosition` parameter
2. Call `extractTargetAndAlias(match[1], match[2], aliasPosition)` instead of direct assignment
3. Update `remarkWikiLink` factory to accept config (will be wired via closure in Phase 5.6)
4. Mirror changes for `remarkStandardTransclusion`
5. Update tests for both alias position modes

**Note**: The remark plugins need config at parse time. Since Milkdown's `$remark` doesn't support passing config directly, we'll use a factory pattern in Phase 5.6.

**Dependencies**: Phase 5.2 (utilities)

**Verification**: Remark tests pass for both modes

---

### Phase 5.5: Node Schema Updates (toMarkdown)

**Goal**: Update `toMarkdown` serialization to respect config.

**Files Affected**:
- `src/plugins/wiki-link/wikiLinkNode.ts`
- `src/plugins/wiki-link/wikiLinkNode.test.ts`
- `src/plugins/standard-transclusion/standardTransclusionNode.ts`
- `src/plugins/standard-transclusion/standardTransclusionNode.test.ts`

**Key Steps**:

1. Create factory function `createWikiLinkNode(config: WikiLinkConfig)`:
   - Returns `$node(...)` with `toMarkdown.runner` using `serializeWikiLinkSyntax(target, alias, config.aliasPosition)`

2. Create factory function `createStandardTransclusionNode(config: WikiLinkConfig)`:
   - Returns `$node(...)` with `toMarkdown.runner` using `serializeTransclusionSyntax(target, alias, config.aliasPosition)`

3. Keep existing `wikiLinkNode` and `standardTransclusionNode` exports as default instances (backward compatibility)

4. Update tests for serialization in both modes

**Dependencies**: Phase 5.2 (utilities)

**Verification**: Node tests pass for both serialization modes

---

### Phase 5.6: Plugin Factory Functions

**Goal**: Create factory functions that combine all wiki-link/transclusion components with config.

**Files Affected**:
- `src/plugins/wiki-link/index.ts`
- `src/plugins/standard-transclusion/index.ts`

**Key Steps**:

1. Create `createWikiLinkInputRule(config: WikiLinkConfig)`:
   - Capture config via closure
   - Call `extractTargetAndAlias(match[1], match[2], config.aliasPosition)` when creating node

2. Create `createWikiLinkPlugin(config: WikiLinkConfig)`:
   ```typescript
   export function createWikiLinkPlugin(config: WikiLinkConfig) {
     const remarkPlugin = createRemarkWikiLink(config);
     const nodeSchema = createWikiLinkNode(config);
     const inputRule = createWikiLinkInputRule(config);
     return [remarkPlugin, nodeSchema, inputRule].flat();
   }
   ```

3. Create `createStandardTransclusionPlugin(config: WikiLinkConfig)`:
   - Similar pattern for transclusion components (including input rule factory)

4. Keep existing `wikiLinkPlugin` and `standardTransclusionPlugin` exports as default instances (using `DEFAULT_WIKI_LINK_CONFIG`) for backward compatibility

**Dependencies**: Phases 5.4, 5.5

**Verification**: Plugin exports work, backward-compatible defaults

---

### Phase 5.7: ThorgMarkdownEditor Integration

**Goal**: Wire config prop through the editor to plugins and context.

**Files Affected**:
- `src/components/ThorgMarkdownEditor.tsx`

**Key Steps**:

1. Add `wikiLinkConfig?: WikiLinkConfig` to `ThorgEditorProps`
2. Add JSDoc comment noting config changes require editor recreation
3. Compute `effectiveConfig = props.wikiLinkConfig ?? DEFAULT_WIKI_LINK_CONFIG`
4. Pass `config={effectiveConfig}` to `WikiLinkContextProvider`
5. Update `useEditor` dependency array to include `effectiveConfig`
6. Call `createStandardTransclusionPlugin(effectiveConfig)` and `createWikiLinkPlugin(effectiveConfig)` in `.use()`

**Dependencies**: Phases 5.3, 5.6

**Verification**: Editor compiles, accepts config prop

---

### Phase 5.8: Integration and Round-Trip Tests

**Goal**: Verify end-to-end behavior with both configurations.

**Files Affected**:
- `src/components/ThorgMarkdownEditor.test.tsx` (or new integration test file)

**Key Steps**:

1. Test `afterTarget` mode:
   - Parse `[[note|display]]` -> verify rendered display text
   - Edit and save -> verify output is `[[note|display]]`

2. Test `beforeTarget` mode:
   - Parse `[[display|note]]` -> verify rendered display text is "display"
   - Edit and save -> verify output is `[[display|note]]`

3. Round-trip preservation tests:
   - Content parsed and serialized maintains original format
   - No data loss in target/alias values

4. Transclusion tests mirror wiki-link tests

5. **Multiple pipes round-trip**: Verify `[[a|b|c]]` round-trips correctly in both modes

**Dependencies**: Phase 5.7

**Verification**: All integration tests pass

---

## Technical Considerations

### Why Factory Pattern for Node Schema?

The `toMarkdown.runner` function in Milkdown's `$node` has signature `(state, pmNode) => void` - it receives no context parameter. The only way to pass config is via closure at creation time. A factory function captures the config and returns a configured `$node`.

### Input Rule Also Needs Config

**Important correction**: The input rule also needs config because it creates nodes directly from regex captures.

When user types `[[display|note]]` in `beforeTarget` mode:
- Regex captures: match[1]="display", match[2]="note"
- Input rule must call `extractTargetAndAlias(match[1], match[2], config.aliasPosition)` to correctly assign:
  - In `beforeTarget`: target="note", alias="display"

So `createWikiLinkInputRule(config: WikiLinkConfig)` is needed alongside the other factories. This is included in Phase 5.6.

### Backward Compatibility Strategy

Existing code uses:
```typescript
.use(wikiLinkPlugin)
.use(standardTransclusionPlugin)
```

This continues to work because we export default instances:
```typescript
export const wikiLinkPlugin = createWikiLinkPlugin(DEFAULT_WIKI_LINK_CONFIG);
```

New code can use:
```typescript
.use(createWikiLinkPlugin(customConfig))
```

---

## Testing Strategy

### Unit Tests (Phases 5.2, 5.4, 5.5)
- Utility functions with comprehensive edge cases
- Including explicit test for multiple pipes: `[[a|b|c]]`
- Remark plugins with both modes
- Node serialization with both modes

### Integration Tests (Phase 5.8)
- Full round-trip: markdown -> editor -> markdown
- Config propagation through context
- Both alias position modes

### Manual Verification
- DevBootstrapApp with sample markdown containing aliases
- Visual confirmation of display text

---

## Open Questions / Decisions Needed

None - all requirements are clear from the task document.

---

## Acceptance Criteria Mapping

| Criterion | Phase |
|-----------|-------|
| `afterTarget` config: `[[note\|display]]` -> target="note", alias="display" | 5.2, 5.4 |
| `beforeTarget` config: `[[display\|note]]` -> target="note", alias="display" | 5.2, 5.4 |
| Config passed via `wikiLinkConfig` prop | 5.7 |
| Default config is `afterTarget` | 5.1 |
| Serialization respects configured format | 5.5 |
| Unit tests: both parsing modes | 5.2, 5.4 |
| Unit tests: round-trip preserves content | 5.8 |
| `WIKI_LINK_ALIAS_DIVIDER` exported | Already done |
| Transclusion also respects config | 5.4, 5.5, 5.6 |
| Multiple pipes edge case documented/tested | 5.2 |
