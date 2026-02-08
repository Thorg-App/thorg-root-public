# Phase 0: Dev Bootstrap Setup - Detailed Implementation Plan

## Problem Understanding

**Goal**: Establish development testing infrastructure for wiki-link feature development.

**Constraints**:
- Library must remain VSCode-agnostic (pure UI component)
- ThorgMarkdownEditor props will NOT be updated in this phase (Phase 3 work)
- Follow collocated testing approach (test files alongside source)
- Use Vitest with GIVEN/WHEN/THEN pattern

**Assumptions**:
- `src/types/` directory will be created for shared type definitions
- Dev infrastructure can use `console.log` (per supporting doc note)
- The dev wiki resolver is for local testing only, not production code

---

## High-Level Architecture

```
src/
  types/
    wiki-link.ts              # WikiLinkTarget, WikiLinkMetadata, NoteContent, WikiLinkResolver interfaces
  dev/
    DevWikiResolver.ts        # Mock implementation of WikiLinkResolver
    DevWikiResolver.test.ts   # Unit tests for DevWikiResolver
    DevBootstrapApp.tsx       # Updated with navigation support (existing)
    DevBootstrapApp.css       # Updated with note indicator styling (existing)
```

**Data Flow**:
```
DevBootstrapApp
    |-- [state] currentNoteId: string
    |-- [state] markdown: string
    |-- [const] devWikiResolver: DevWikiResolver
    |
    |-- handleWikiLinkClick(WikiLinkTarget)
    |       |-- Lookup note in DEV_NOTES by target
    |       |-- If found: setCurrentNoteId(), setMarkdown()
    |       |-- If not found: alert() for dev feedback
    |
    +-- <ThorgMarkdownEditor> (future props - Phase 3)
            |-- wikiLinkResolver={devWikiResolver}
            |-- currentNoteId={currentNoteId}
            |-- onWikiLinkClick={handleWikiLinkClick}
```

---

## Implementation Phases

### Phase 0.1: Create Interface Types

**Goal**: Define core wiki-link interfaces used throughout the feature.

**Location**: `src/types/wiki-link.ts`

**Key Steps**:
1. Create `src/types/` directory
2. Define `WikiLinkTarget` interface
3. Define `WikiLinkMetadata` interface
4. Define `NoteContent` interface
5. Define `WikiLinkResolver` interface
6. Export all interfaces from `src/types/wiki-link.ts`
7. Create barrel export `src/types/index.ts`

**Interface Specifications** (from high-level plan):

```typescript
// src/types/wiki-link.ts

/**
 * Strongly-typed representation of a wiki link target.
 * Parsed from [[target]] or [[target|alias]] syntax.
 */
export interface WikiLinkTarget {
  /** The note identifier/path from the wiki link */
  readonly target: string;
  /** Optional display alias from [[target|alias]] syntax */
  readonly alias?: string;
}

/**
 * Metadata for a note resolved from a wiki link.
 * Used for display (title) and loop detection (id).
 */
export interface WikiLinkMetadata {
  /** Display title for the note */
  readonly title: string;
  /** Unique note identifier (used for loop detection) */
  readonly id: string;
}

/**
 * Content of a note for transclusion rendering.
 */
export interface NoteContent {
  /** Raw Markdown content without frontmatter. Milkdown renders this directly. */
  readonly rawMarkdownWithoutFrontmatter: string;
}

/**
 * Resolver interface for wiki link operations.
 * Consumer implements this to provide note lookup functionality.
 */
export interface WikiLinkResolver {
  /**
   * Get note metadata for wiki link display and loop detection.
   * @param wikiLinkTarget - The parsed wiki link target
   * @returns Metadata with title and unique ID, or null if not found
   */
  getMetadataForWikiLink(wikiLinkTarget: WikiLinkTarget): Promise<WikiLinkMetadata | null>;

  /**
   * Get note content for transclusion rendering.
   * @param wikiLinkTarget - The parsed wiki link target
   * @returns Note content with raw Markdown, or null if not found
   */
  getContent(wikiLinkTarget: WikiLinkTarget): Promise<NoteContent | null>;
}
```

**Verification**:
- TypeScript compiles without errors
- Interfaces are properly exported and importable

---

### Phase 0.2: Create DevWikiResolver

**Goal**: Implement mock WikiLinkResolver for development testing.

**Location**: `src/dev/DevWikiResolver.ts`

**Dependencies**: Phase 0.1 (interfaces must exist)

**Key Steps**:
1. Define `DevNote` interface (internal to dev)
2. Create `DEV_NOTES` constant with mock note database
3. Implement `DevWikiResolver` class
4. Export `DEV_CURRENT_NOTE_ID` constant
5. Export `findNoteById` helper function
6. Export `DEV_NOTES` for DevBootstrapApp lookup

**File Structure**:

```typescript
// src/dev/DevWikiResolver.ts

import type { WikiLinkTarget, WikiLinkMetadata, NoteContent, WikiLinkResolver } from '../types';

/**
 * Internal representation of a development test note.
 */
interface DevNote {
  readonly id: string;
  readonly title: string;
  readonly content: string;
}

/**
 * Mock notes database for development testing.
 * Keys are wiki link targets (note names), values are note data.
 */
export const DEV_NOTES: Record<string, DevNote> = {
  // ... (8 mock notes from supporting doc)
};

/**
 * ID for the initial dev bootstrap document (not in DEV_NOTES).
 */
export const DEV_CURRENT_NOTE_ID = 'note-dev-001';

/**
 * Helper to find a note by its unique ID.
 * Used when navigating by ID rather than target name.
 */
export function findNoteById(id: string): DevNote | undefined {
  return Object.values(DEV_NOTES).find(note => note.id === id);
}

/**
 * Mock implementation of WikiLinkResolver for development testing.
 */
export class DevWikiResolver implements WikiLinkResolver {
  async getMetadataForWikiLink(wikiLinkTarget: WikiLinkTarget): Promise<WikiLinkMetadata | null> {
    const note = DEV_NOTES[wikiLinkTarget.target];
    if (!note) return null;
    return { title: note.title, id: note.id };
  }

  async getContent(wikiLinkTarget: WikiLinkTarget): Promise<NoteContent | null> {
    const note = DEV_NOTES[wikiLinkTarget.target];
    if (!note) return null;
    return { rawMarkdownWithoutFrontmatter: note.content };
  }
}
```

**Mock Notes Content** (from supporting doc - include all 8):

| Key | ID | Title | Purpose |
|-----|-----|-------|---------|
| `welcome` | `note-001` | Welcome Note | Basic link |
| `getting-started` | `note-002` | Getting Started Guide | Multi-link |
| `features` | `note-003` | Features Overview | Transclusion |
| `tips-and-tricks` | `note-004` | Tips and Tricks | Embedded content |
| `loop-test-a` | `note-005` | Loop Test A | Loop detection (A->B) |
| `loop-test-b` | `note-006` | Loop Test B | Loop detection (B->A) |
| `deep-nest` | `note-007` | Deep Nesting Test | Nested transclusion |
| `self-reference` | `note-008` | Self Reference Test | Self-loop detection |

**Verification**:
- TypeScript compiles without errors
- Class implements WikiLinkResolver interface correctly
- Mock notes cover all test scenarios

---

### Phase 0.3: Write DevWikiResolver Tests

**Goal**: Unit test DevWikiResolver to verify correct behavior.

**Location**: `src/dev/DevWikiResolver.test.ts`

**Dependencies**: Phase 0.2

**Key Steps**:
1. Create test file with describe blocks
2. Test `getMetadataForWikiLink` with existing notes
3. Test `getMetadataForWikiLink` with non-existent notes
4. Test `getContent` with existing notes
5. Test `getContent` with non-existent notes
6. Test `findNoteById` helper

**Test Structure**:

```typescript
// src/dev/DevWikiResolver.test.ts

import { describe, it, expect, beforeEach } from 'vitest';
import { DevWikiResolver, DEV_NOTES, DEV_CURRENT_NOTE_ID, findNoteById } from './DevWikiResolver';
import type { WikiLinkTarget } from '../types';

describe('DevWikiResolver', () => {
  let resolver: DevWikiResolver;

  beforeEach(() => {
    resolver = new DevWikiResolver();
  });

  describe('getMetadataForWikiLink', () => {
    describe('GIVEN an existing note target', () => {
      it('WHEN called with "welcome" THEN returns correct metadata', async () => {
        // Test implementation
      });

      it('WHEN called with "features" THEN returns correct metadata', async () => {
        // Test implementation
      });
    });

    describe('GIVEN a non-existent note target', () => {
      it('WHEN called with "does-not-exist" THEN returns null', async () => {
        // Test implementation
      });
    });
  });

  describe('getContent', () => {
    describe('GIVEN an existing note target', () => {
      it('WHEN called with "tips-and-tricks" THEN returns markdown content', async () => {
        // Test implementation
      });
    });

    describe('GIVEN a non-existent note target', () => {
      it('WHEN called with "does-not-exist" THEN returns null', async () => {
        // Test implementation
      });
    });
  });

  describe('findNoteById', () => {
    it('WHEN called with existing ID THEN returns note', () => {
      // Test implementation
    });

    it('WHEN called with non-existent ID THEN returns undefined', () => {
      // Test implementation
    });
  });

  describe('DEV_NOTES', () => {
    it('should contain all required test notes', () => {
      // Verify expected keys exist
    });
  });

  describe('DEV_CURRENT_NOTE_ID', () => {
    it('should be defined and not match any note in DEV_NOTES', () => {
      // Ensures initial state is separate from mock notes
    });
  });
});
```

**Test Scenarios** (8 tests minimum):

1. `getMetadataForWikiLink('welcome')` returns `{ title: 'Welcome Note', id: 'note-001' }`
2. `getMetadataForWikiLink('features')` returns `{ title: 'Features Overview', id: 'note-003' }`
3. `getMetadataForWikiLink('does-not-exist')` returns `null`
4. `getContent('tips-and-tricks')` returns content with `## Pro Tips`
5. `getContent('does-not-exist')` returns `null`
6. `findNoteById('note-001')` returns welcome note
7. `findNoteById('nonexistent')` returns `undefined`
8. `DEV_CURRENT_NOTE_ID` is not a key in `DEV_NOTES`

**Verification**:
- All tests pass: `npm run test`
- Tests follow GIVEN/WHEN/THEN pattern

---

### Phase 0.4: Update DevBootstrapApp

**Goal**: Add navigation infrastructure and note indicator UI.

**Location**: `src/dev/DevBootstrapApp.tsx`, `src/dev/DevBootstrapApp.css`

**Dependencies**: Phase 0.2

**Key Steps**:
1. Import DevWikiResolver and related exports
2. Import WikiLinkTarget type
3. Add `currentNoteId` state
4. Create `devWikiResolver` instance (useMemo for stability)
5. Implement `handleWikiLinkClick` callback
6. Add note indicator UI element
7. Update DEFAULT_MARKDOWN with wiki link test content
8. Add CSS for note indicator

**Code Changes to DevBootstrapApp.tsx**:

```typescript
// New imports
import { DevWikiResolver, DEV_NOTES, DEV_CURRENT_NOTE_ID, findNoteById } from './DevWikiResolver';
import type { WikiLinkTarget } from '../types';

// Inside component:

// New state for current note tracking
const [currentNoteId, setCurrentNoteId] = useState<string>(DEV_CURRENT_NOTE_ID);

// Memoized resolver instance (stable reference)
const devWikiResolver = useMemo(() => new DevWikiResolver(), []);

// Wiki link click handler
const handleWikiLinkClick = useCallback((wikiLinkTarget: WikiLinkTarget) => {
  const targetNote = DEV_NOTES[wikiLinkTarget.target];

  if (!targetNote) {
    console.log(`Wiki link clicked: [[${wikiLinkTarget.target}]] - note does not exist`);
    alert(`Note "${wikiLinkTarget.target}" does not exist. In production, this would offer to create it.`);
    return;
  }

  console.log(`Navigating to: [[${wikiLinkTarget.target}]] -> ${targetNote.title}`);
  setCurrentNoteId(targetNote.id);
  setMarkdown(targetNote.content);
}, []);

// In JSX - Add note indicator:
<div className="dev-bootstrap-app__note-indicator">
  Current Note: {findNoteById(currentNoteId)?.title ?? 'Dev Document'}
</div>
```

**Updated DEFAULT_MARKDOWN** (from supporting doc):

```typescript
const DEFAULT_MARKDOWN = `# Wiki Link Test Document

## Basic Links

Here's a link to [[welcome]] and another to [[getting-started]].

This link [[does-not-exist]] should show as broken.

## Aliased Links

Check out [[features|the features page]] for more info.

## Block Transclusion

The tips section is embedded below:

![[tips-and-tricks]]

## Inline Context Transclusion (V1: breaks to block)

You can also embed inline like this: ![[tips-and-tricks]] and continue writing.

(V1 renders above as: "You can also embed inline like this:" -> block transclusion -> "and continue writing.")

## Nested Transclusion

This embeds features (which itself embeds tips):

![[features]]

## Loop Detection Test

This should show a loop error:

![[loop-test-a]]

## Self-Reference Test

![[self-reference]]
`;
```

**CSS Addition** (to DevBootstrapApp.css):

```css
/* Note indicator styling */
.dev-bootstrap-app__note-indicator {
  padding: 0.5rem 1rem;
  background-color: #434c5e;
  color: #d8dee9;
  font-size: 0.875rem;
  border-radius: 4px;
  margin-bottom: 0.5rem;
}

/* Light mode */
@media (prefers-color-scheme: light) {
  .dev-bootstrap-app__note-indicator {
    background-color: #d8dee9;
    color: #2e3440;
  }
}
```

**Important Note**: The ThorgMarkdownEditor component does NOT yet accept wiki-link props. The following props are **prepared but NOT wired** in this phase:
- `wikiLinkResolver={devWikiResolver}` - Comment out or omit
- `currentNoteId={currentNoteId}` - Comment out or omit
- `onWikiLinkClick={handleWikiLinkClick}` - Comment out or omit

Add a comment indicating these will be enabled in Phase 3:

```typescript
{/* TODO: Phase 3 - Wire wiki link props once ThorgMarkdownEditor supports them:
  wikiLinkResolver={devWikiResolver}
  currentNoteId={currentNoteId}
  onWikiLinkClick={handleWikiLinkClick}
*/}
<ThorgMarkdownEditor
  inMarkdown={markdown}
  onUserEdit={handleWysiwygEdit}
/>
```

**Verification**:
- `npm run dev` starts without errors
- Note indicator displays "Dev Document" initially
- DEFAULT_MARKDOWN contains wiki link syntax for visual testing
- Console logs navigation clicks (handler ready but not wired to editor)

---

## Technical Considerations

### Type Design
- All interfaces use `readonly` properties for immutability
- `WikiLinkTarget.alias` is optional (standard links don't have aliases)
- `WikiLinkResolver` methods return `Promise` to support async backends

### Error Handling
- `getMetadataForWikiLink` returns `null` for non-existent notes (not throw)
- `getContent` returns `null` for non-existent notes (not throw)
- Click handler uses `alert()` for dev feedback on missing notes

### Performance
- `DevWikiResolver` uses simple object lookup (O(1))
- `findNoteById` uses `Object.values().find()` (O(n)) - acceptable for dev with 8 notes
- `devWikiResolver` is memoized to maintain stable reference

### Code Organization
- Types in `src/types/` for reusability across modules
- Dev infrastructure collocated in `src/dev/`
- Tests collocated with source files

---

## Testing Strategy

### Unit Tests (Phase 0.3)
| Test | File | Assert |
|------|------|--------|
| Metadata for existing note | DevWikiResolver.test.ts | Returns `{ title, id }` |
| Metadata for missing note | DevWikiResolver.test.ts | Returns `null` |
| Content for existing note | DevWikiResolver.test.ts | Returns `{ rawMarkdownWithoutFrontmatter }` |
| Content for missing note | DevWikiResolver.test.ts | Returns `null` |
| findNoteById existing | DevWikiResolver.test.ts | Returns DevNote |
| findNoteById missing | DevWikiResolver.test.ts | Returns `undefined` |
| DEV_NOTES completeness | DevWikiResolver.test.ts | Contains all 8 notes |
| DEV_CURRENT_NOTE_ID isolation | DevWikiResolver.test.ts | Not in DEV_NOTES |

### Manual Testing (Phase 0.4)
- Run `npm run dev`
- Verify note indicator shows "Dev Document"
- Verify DEFAULT_MARKDOWN displays with wiki link syntax visible (as raw text until Phase 2+)

---

## Acceptance Criteria Mapping

| Criterion | Deliverable | Phase |
|-----------|-------------|-------|
| `DevWikiResolver.ts` exists in `src/dev/` and implements `WikiLinkResolver` interface | DevWikiResolver.ts | 0.2 |
| `DEV_NOTES` contains mock notes for all test scenarios | DEV_NOTES constant with 8 notes | 0.2 |
| `DevBootstrapApp` ready to wire resolver once editor supports it | Props prepared, commented with TODO | 0.4 |
| Navigation handler implemented (console.log + state updates) | handleWikiLinkClick callback | 0.4 |
| Sample test markdown document available for manual testing | Updated DEFAULT_MARKDOWN | 0.4 |
| Unit tests verify `getMetadataForWikiLink()` returns correct data | 3 tests in DevWikiResolver.test.ts | 0.3 |
| Unit tests verify `getContent()` returns correct markdown | 2 tests in DevWikiResolver.test.ts | 0.3 |

---

## Open Questions / Decisions Needed

**None** - All requirements are clear from the task definition and supporting documentation.

---

## Files to Create/Modify

| Action | File Path | Description |
|--------|-----------|-------------|
| CREATE | `src/types/wiki-link.ts` | Interface definitions |
| CREATE | `src/types/index.ts` | Barrel export |
| CREATE | `src/dev/DevWikiResolver.ts` | Mock resolver implementation |
| CREATE | `src/dev/DevWikiResolver.test.ts` | Unit tests |
| MODIFY | `src/dev/DevBootstrapApp.tsx` | Add navigation, state, note indicator |
| MODIFY | `src/dev/DevBootstrapApp.css` | Add note indicator styling |

---

## Execution Order

1. **Phase 0.1**: Create interface types (no dependencies)
2. **Phase 0.2**: Create DevWikiResolver (depends on 0.1)
3. **Phase 0.3**: Write DevWikiResolver tests (depends on 0.2)
4. **Phase 0.4**: Update DevBootstrapApp (depends on 0.2)

Phases 0.3 and 0.4 can be done in parallel after 0.2 completes.
