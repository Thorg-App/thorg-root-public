# Wiki Link Feature - Planning Summary

## Latest: Phase 5: Alias Configuration

**Status**: PLAN_READY
**Date**: 2026-01-22
**Full Plan**: Below (self-contained)

---

## Phase 5 Summary

### Goal
Add configurable alias position support for wiki-link and transclusion syntax. Support both `[[target|alias]]` (Obsidian/default) and `[[alias|target]]` (some wikis) formats.

### Key Design Decisions

| Decision | Approach | Rationale |
|----------|----------|-----------|
| Config type | `WikiLinkConfig` interface | Type-safe, per-editor config |
| Default mode | `afterTarget` | Matches Obsidian, backward compatible |
| Config flow | Props -> Context -> Plugin factories | Standard React pattern |
| Parsing | Pure function `extractTargetAndAlias()` | Easy to test, reusable |
| Serialization | Pure function `serializeWikiLinkSyntax()` | Easy to test, captured in closure |
| Node factories | `createWikiLinkNode(config)` | Captures config without global state |
| Dynamic config | Editor recreated on change | Simple, acceptable per requirements |

### Current State

| Component | Status | Notes |
|-----------|--------|-------|
| `WikiLinkConfig` interface | NOT EXISTS | Create in `src/types/wiki-link.ts` |
| `WIKI_LINK_ALIAS_DIVIDER` | EXISTS | `'|'` in constants |
| `WikiLinkContext` | EXISTS | Needs `config` property |
| Parsing functions | EXISTS | Need `aliasPosition` parameter |
| Serialization | EXISTS | Need config-aware factories |
| `ThorgEditorProps.wikiLinkConfig` | NOT EXISTS | Add to main component |

### File Changes

**Create:**
```
src/utils/wikiLinkParsing.ts          # Pure parsing/serialization utilities
src/utils/wikiLinkParsing.test.ts     # Tests for both modes
src/utils/index.ts                    # Barrel export
```

**Modify:**
```
src/types/wiki-link.ts                # Add WikiLinkConfig, AliasPosition
src/types/index.ts                    # Export new types
src/context/WikiLinkContext.tsx       # Add config to context
src/plugins/wiki-link/remarkWikiLink.ts          # Factory pattern
src/plugins/wiki-link/wikiLinkNode.ts            # Factory pattern
src/plugins/wiki-link/index.ts                    # Factory exports
src/plugins/standard-transclusion/remarkStandardTransclusion.ts  # Factory pattern
src/plugins/standard-transclusion/standardTransclusionNode.ts    # Factory pattern
src/plugins/standard-transclusion/index.ts                        # Factory exports
src/components/ThorgMarkdownEditor.tsx            # wikiLinkConfig prop
+ corresponding test files
```

### Implementation Order

1. **Add WikiLinkConfig type** (`src/types/wiki-link.ts`)
2. **Create parsing utilities** (`src/utils/wikiLinkParsing.ts` + tests)
3. **Extend WikiLinkContext** (add config property)
4. **Update remark plugins** (factory pattern with aliasPosition)
5. **Update node schemas** (factory pattern with config)
6. **Update plugin exports** (factory functions)
7. **Update ThorgMarkdownEditor** (accept wikiLinkConfig prop)
8. **Integration tests** (round-trip both modes)

### Key Interfaces

**WikiLinkConfig:**
```typescript
export type AliasPosition = 'afterTarget' | 'beforeTarget';

export interface WikiLinkConfig {
  readonly aliasPosition: AliasPosition;
}

export const DEFAULT_WIKI_LINK_CONFIG: WikiLinkConfig = {
  aliasPosition: 'afterTarget',
};
```

**Parsing Utility:**
```typescript
export function extractTargetAndAlias(
  firstPart: string,
  secondPart: string | undefined,
  aliasPosition: AliasPosition
): { target: string; alias: string };
```

**Serialization Utility:**
```typescript
export function serializeWikiLinkSyntax(
  target: string,
  alias: string,
  aliasPosition: AliasPosition
): string;
```

**Plugin Factory:**
```typescript
export function createWikiLinkPlugin(
  config: WikiLinkConfig = DEFAULT_WIKI_LINK_CONFIG
): MilkdownPlugin[];
```

### Acceptance Criteria

- [ ] `afterTarget` config: `[[note|display]]` -> target="note", alias="display"
- [ ] `beforeTarget` config: `[[display|note]]` -> target="note", alias="display"
- [ ] Config passed via `wikiLinkConfig` prop on `ThorgMarkdownEditor`
- [ ] Default config is `afterTarget` when not specified
- [ ] Serialization respects configured format
- [ ] Unit tests: both parsing modes with various inputs
- [ ] Unit tests: round-trip preserves content in both modes
- [ ] `WIKI_LINK_ALIAS_DIVIDER` constant exported from ThorgMarkdownEditorConstants
- [ ] Transclusion syntax also respects config (`![[target|alias]]` vs `![[alias|target]]`)

### Test Strategy

**Unit Tests:**
- `wikiLinkParsing.test.ts`: extractTargetAndAlias, serialization (both modes)
- `remarkWikiLink.test.ts`: Add beforeTarget mode parsing tests
- `remarkStandardTransclusion.test.ts`: Add beforeTarget mode tests
- `wikiLinkNode.test.ts`: Serialization with both configs
- `standardTransclusionNode.test.ts`: Serialization with both configs

**Integration Tests:**
- Round-trip with afterTarget config
- Round-trip with beforeTarget config
- Mixed content (wiki-links + transclusions) in both modes

**Edge Cases:**
- `[[a|b|c]]` - multiple pipes (first pipe is divider)
- `[[]]` - empty target (skipped)
- No alias - same output for both configs

---

## Previous Phases (Reference)

### Phase 4: Standard Transclusion - COMPLETE
- `![[note]]` embeds content as bordered block
- Nested Milkdown with read-only mode
- Path-based loop detection
- Clickable title header

### Phase 3: NodeView with Async Resolution - COMPLETE
- WikiLinkContext with ancestorPath
- WikiLinkView React NodeView
- State machine: loading -> resolved | broken | error

### Phase 2: Basic Wiki Link Node - COMPLETE
- remarkWikiLink, wikiLinkNode, wikiLinkInputRule
- Static rendering with CSS classes

### Phase 1: CSS Foundation - COMPLETE
- CSS variables in `src/styling/editor-variables.css`

### Phase 0: Dev Bootstrap Setup - COMPLETE
- Types in `src/types/wiki-link.ts`
- DevWikiResolver with test notes

---

## Key Interfaces (Reference)

### WikiLinkResolver (unchanged)
```typescript
interface WikiLinkResolver {
  getMetadataForWikiLink(target: WikiLinkTarget): Promise<WikiLinkMetadata | null>;
  getContent(target: WikiLinkTarget): Promise<NoteContent | null>;
}
```

### WikiLinkContext (after Phase 5)
```typescript
interface WikiLinkContextValue {
  resolver: WikiLinkResolver | null;
  config: WikiLinkConfig;  // NEW in Phase 5
  onWikiLinkClick?: (target: WikiLinkTarget) => void;
  ancestorPath: readonly string[];
}
```

### ThorgEditorProps (after Phase 5)
```typescript
interface ThorgEditorProps {
  inMarkdown: string;
  onUserEdit: (edit: UserEdit) => void;
  wikiLinkResolver?: WikiLinkResolver;
  wikiLinkConfig?: WikiLinkConfig;  // NEW in Phase 5
  currentNoteId?: string;
  onWikiLinkClick?: (target: WikiLinkTarget) => void;
}
```

---

## Detailed Implementation Plan

### Phase 5.1: Add WikiLinkConfig Type

**Files:**
- `src/types/wiki-link.ts`
- `src/types/index.ts`

**Changes:**
```typescript
// src/types/wiki-link.ts

// ADD at top
export type AliasPosition = 'afterTarget' | 'beforeTarget';

export interface WikiLinkConfig {
  readonly aliasPosition: AliasPosition;
}

export const DEFAULT_WIKI_LINK_CONFIG: WikiLinkConfig = {
  aliasPosition: 'afterTarget',
};
```

```typescript
// src/types/index.ts - ADD exports
export type { AliasPosition, WikiLinkConfig } from './wiki-link';
export { DEFAULT_WIKI_LINK_CONFIG } from './wiki-link';
```

**Verification:** Types compile, exported correctly.

---

### Phase 5.2: Create Parsing Utilities

**Files:**
- `src/utils/wikiLinkParsing.ts` (CREATE)
- `src/utils/wikiLinkParsing.test.ts` (CREATE)
- `src/utils/index.ts` (CREATE)

**Key Functions:**

```typescript
// src/utils/wikiLinkParsing.ts
import { WIKI_LINK_ALIAS_DIVIDER } from '../constants';
import type { AliasPosition } from '../types';

/**
 * Extracts target and alias from regex capture groups based on alias position config.
 */
export function extractTargetAndAlias(
  firstPart: string,
  secondPart: string | undefined,
  aliasPosition: AliasPosition
): { target: string; alias: string } {
  if (!secondPart) {
    return { target: firstPart, alias: '' };
  }

  if (aliasPosition === 'afterTarget') {
    return { target: firstPart, alias: secondPart };
  } else {
    return { target: secondPart, alias: firstPart };
  }
}

/**
 * Serializes wiki-link to markdown syntax based on alias position config.
 */
export function serializeWikiLinkSyntax(
  target: string,
  alias: string,
  aliasPosition: AliasPosition
): string {
  if (!alias) {
    return `[[${target}]]`;
  }

  if (aliasPosition === 'afterTarget') {
    return `[[${target}${WIKI_LINK_ALIAS_DIVIDER}${alias}]]`;
  } else {
    return `[[${alias}${WIKI_LINK_ALIAS_DIVIDER}${target}]]`;
  }
}

/**
 * Serializes transclusion to markdown syntax based on alias position config.
 */
export function serializeTransclusionSyntax(
  target: string,
  alias: string,
  aliasPosition: AliasPosition
): string {
  if (!alias) {
    return `![[${target}]]`;
  }

  if (aliasPosition === 'afterTarget') {
    return `![[${target}${WIKI_LINK_ALIAS_DIVIDER}${alias}]]`;
  } else {
    return `![[${alias}${WIKI_LINK_ALIAS_DIVIDER}${target}]]`;
  }
}
```

**Test Cases:**
- extractTargetAndAlias with afterTarget: first=target, second=alias
- extractTargetAndAlias with beforeTarget: first=alias, second=target
- extractTargetAndAlias without secondPart: target=first, alias=''
- serializeWikiLinkSyntax with alias, afterTarget: `[[target|alias]]`
- serializeWikiLinkSyntax with alias, beforeTarget: `[[alias|target]]`
- serializeWikiLinkSyntax without alias: `[[target]]` (both modes)
- Same tests for transclusion syntax

**Verification:** All unit tests pass.

---

### Phase 5.3: Extend WikiLinkContext

**Files:**
- `src/context/WikiLinkContext.tsx`
- `src/context/WikiLinkContext.test.tsx`

**Changes:**

```typescript
// In WikiLinkContextValue - ADD:
readonly config: WikiLinkConfig;

// In WikiLinkContextProviderProps - ADD:
readonly config?: WikiLinkConfig;

// In default context value - ADD:
config: DEFAULT_WIKI_LINK_CONFIG,

// In provider - MODIFY useMemo:
const value = useMemo<WikiLinkContextValue>(() => ({
  resolver: resolver ?? null,
  config: config ?? DEFAULT_WIKI_LINK_CONFIG,  // ADD
  onWikiLinkClick,
  ancestorPath,
}), [resolver, config, onWikiLinkClick, ancestorPath]);  // ADD config to deps
```

**Verification:** Context provides config, default used when not specified.

---

### Phase 5.4: Update Remark Parsing

**Files:**
- `src/plugins/wiki-link/remarkWikiLink.ts`
- `src/plugins/wiki-link/remarkWikiLink.test.ts`
- `src/plugins/standard-transclusion/remarkStandardTransclusion.ts`
- `src/plugins/standard-transclusion/remarkStandardTransclusion.test.ts`

**Changes for remarkWikiLink.ts:**

```typescript
// ADD import
import { extractTargetAndAlias } from '../../utils/wikiLinkParsing';
import type { AliasPosition } from '../../types';
import { DEFAULT_WIKI_LINK_CONFIG } from '../../types';

// MODIFY function signature
export function parseWikiLinksFromText(
  text: string,
  aliasPosition: AliasPosition = DEFAULT_WIKI_LINK_CONFIG.aliasPosition
): Array<Text | WikiLinkMdastNode> {
  // ... existing setup ...

  while ((match = regex.exec(text)) !== null) {
    // REPLACE direct assignment with utility
    const { target, alias } = extractTargetAndAlias(
      match[1],
      match[2],
      aliasPosition
    );
    // ... rest unchanged ...
  }
}

// MODIFY remark plugin to factory
export function createRemarkWikiLink(aliasPosition: AliasPosition = DEFAULT_WIKI_LINK_CONFIG.aliasPosition) {
  return $remark('remarkWikiLink', () => () => (tree: Root) => {
    visit(tree, 'text', (node: Text, index: number | undefined, parent: Parent | undefined) => {
      // ... existing check ...
      const parsed = parseWikiLinksFromText(node.value, aliasPosition);
      // ... rest unchanged ...
    });
  });
}

// BACKWARD COMPAT: export default instance
export const remarkWikiLink = createRemarkWikiLink();
```

**Same pattern for remarkStandardTransclusion.ts**

**Test additions:**
```typescript
describe('GIVEN beforeTarget alias position', () => {
  it('WHEN parsing [[alias|target]] THEN extracts correctly', () => {
    const result = parseWikiLinksFromText('[[Display Name|my-note]]', 'beforeTarget');
    expect(result[0]).toEqual({
      type: 'wikiLink',
      target: 'my-note',
      alias: 'Display Name',
    });
  });
});
```

**Verification:** Tests pass for both modes.

---

### Phase 5.5: Update Node Schemas

**Files:**
- `src/plugins/wiki-link/wikiLinkNode.ts`
- `src/plugins/wiki-link/wikiLinkNode.test.ts`
- `src/plugins/standard-transclusion/standardTransclusionNode.ts`
- `src/plugins/standard-transclusion/standardTransclusionNode.test.ts`

**Changes for wikiLinkNode.ts:**

```typescript
// ADD imports
import { serializeWikiLinkSyntax } from '../../utils/wikiLinkParsing';
import type { WikiLinkConfig } from '../../types';
import { DEFAULT_WIKI_LINK_CONFIG } from '../../types';

// CONVERT to factory
export function createWikiLinkNode(config: WikiLinkConfig = DEFAULT_WIKI_LINK_CONFIG) {
  return $node('wikiLink', () => ({
    // ... existing schema (group, inline, atom, attrs, parseDOM, toDOM, parseMarkdown) ...

    toMarkdown: {
      match: (pmNode) => pmNode.type.name === 'wikiLink',
      runner: (state, pmNode) => {
        const attrs = pmNode.attrs as WikiLinkNodeAttrs;
        const value = serializeWikiLinkSyntax(
          attrs.target,
          attrs.alias,
          config.aliasPosition
        );
        state.addNode('text', undefined, undefined, { value });
      },
    },
  }));
}

// BACKWARD COMPAT
export const wikiLinkNode = createWikiLinkNode();
```

**Same pattern for standardTransclusionNode.ts** (using `serializeTransclusionSyntax`)

**Verification:** Serialization respects config.

---

### Phase 5.6: Update Plugin Exports

**Files:**
- `src/plugins/wiki-link/index.ts`
- `src/plugins/standard-transclusion/index.ts`

**Changes for wiki-link/index.ts:**

```typescript
import type { WikiLinkConfig } from '../../types';
import { DEFAULT_WIKI_LINK_CONFIG } from '../../types';
import { createRemarkWikiLink, remarkWikiLink } from './remarkWikiLink';
import { createWikiLinkNode, wikiLinkNode } from './wikiLinkNode';
import { wikiLinkInputRule } from './wikiLinkInputRule';

// FACTORY
export function createWikiLinkPlugin(config: WikiLinkConfig = DEFAULT_WIKI_LINK_CONFIG) {
  return [
    createRemarkWikiLink(config.aliasPosition),
    createWikiLinkNode(config),
    wikiLinkInputRule,
  ].flat();
}

// BACKWARD COMPAT
export const wikiLinkPlugin = createWikiLinkPlugin();

// RE-EXPORT
export { remarkWikiLink, createRemarkWikiLink };
export { wikiLinkNode, createWikiLinkNode };
export { wikiLinkInputRule };
export { createWikiLinkView } from './wikiLinkView';
```

**Same pattern for standard-transclusion/index.ts**

**Verification:** Factory functions exported, backward compatible.

---

### Phase 5.7: Update ThorgMarkdownEditor

**Files:**
- `src/components/ThorgMarkdownEditor.tsx`

**Changes:**

```typescript
// ADD import
import type { WikiLinkConfig } from '../types';
import { DEFAULT_WIKI_LINK_CONFIG } from '../types';
import { createWikiLinkPlugin } from '../plugins/wiki-link';
import { createStandardTransclusionPlugin } from '../plugins/standard-transclusion';

// ADD to ThorgEditorProps
wikiLinkConfig?: WikiLinkConfig;

// ADD to ThorgMarkdownEditor destructuring
wikiLinkConfig,

// MODIFY WikiLinkContextProvider
<WikiLinkContextProvider
  resolver={wikiLinkResolver}
  config={wikiLinkConfig}  // ADD
  currentNoteId={currentNoteId}
  onWikiLinkClick={onWikiLinkClick}
>

// MODIFY useEditor - use factories
const effectiveConfig = wikiLinkConfig ?? DEFAULT_WIKI_LINK_CONFIG;

useEditor((root) =>
  Editor.make()
    // ... existing config ...
    .use(createStandardTransclusionPlugin(effectiveConfig))  // CHANGE
    .use(createWikiLinkPlugin(effectiveConfig))              // CHANGE
    .use(resolver ? createStandardTransclusionView(nodeViewFactory) : [])
    .use(resolver ? createWikiLinkView(nodeViewFactory) : [])
, [resolver, nodeViewFactory, effectiveConfig]);  // ADD effectiveConfig to deps
```

**Verification:** Config prop accepted, plugins created with config.

---

### Phase 5.8: Integration Tests

**Files:**
- Add tests to existing test files or create integration test file

**Test Cases:**

```typescript
describe('GIVEN afterTarget config (default)', () => {
  it('WHEN parsing [[note|display]] THEN target=note, alias=display');
  it('WHEN serializing THEN outputs [[note|display]]');
  it('WHEN round-tripping [[note|display]] THEN content preserved');
});

describe('GIVEN beforeTarget config', () => {
  it('WHEN parsing [[display|note]] THEN target=note, alias=display');
  it('WHEN serializing THEN outputs [[display|note]]');
  it('WHEN round-tripping [[display|note]] THEN content preserved');
});

describe('GIVEN transclusion with alias', () => {
  it('WHEN afterTarget config THEN ![[note|title]] parses correctly');
  it('WHEN beforeTarget config THEN ![[title|note]] parses correctly');
});
```

**Verification:** All round-trip tests pass.

---

## Revision History

### Phase 5 Plan Initial (2026-01-22)
- Created comprehensive implementation plan for alias configuration
- Defined WikiLinkConfig interface and utilities
- Planned factory pattern for config-aware nodes
- Documented backward compatibility approach
