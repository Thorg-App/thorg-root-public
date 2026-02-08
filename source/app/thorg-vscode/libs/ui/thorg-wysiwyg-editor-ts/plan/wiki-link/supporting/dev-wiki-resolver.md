# DevWikiResolver - Development Testing Infrastructure

## Overview

The `DevWikiResolver` is a mock implementation of `WikiLinkResolver` used for interactive development testing. It provides a set of predefined notes that exercise all wiki link scenarios without requiring a backend server.

**Location**: `src/internal/dev/DevWikiResolver.ts`

---

## DevNote Interface

```typescript
interface DevNote {
  id: string;      // Unique identifier for loop detection
  title: string;   // Display title
  content: string; // Markdown content
}
```

---

## Mock Notes Database (DEV_NOTES)

```typescript
// Mock notes database for development testing
const DEV_NOTES: Record<string, DevNote> = {
  'welcome': {
    id: 'note-001',
    title: 'Welcome Note',
    content: '# Welcome\n\nThis is the welcome note.\n\nSee also: [[getting-started]]'
  },
  'getting-started': {
    id: 'note-002',
    title: 'Getting Started Guide',
    content: '# Getting Started\n\nFollow these steps:\n\n1. Read [[welcome]]\n2. Check [[features]]\n3. Explore [[tips-and-tricks]]'
  },
  'features': {
    id: 'note-003',
    title: 'Features Overview',
    content: '# Features\n\n- Wiki links: [[welcome]]\n- Transclusion in list: ![[tips-and-tricks]]\n\n- Transclusion outside of list\n\n![[tips-and-tricks]] \n- Nested content'
  },
  'tips-and-tricks': {
    id: 'note-004',
    title: 'Tips and Tricks',
    content: '## Pro Tips\n\n- Use `[[note]]` for links\n- Use `![[note]]` for embedding\n- **Bold** and *italic* work too!'
  },
  'loop-test-a': {
    id: 'note-005',
    title: 'Loop Test A',
    content: '# Loop A\n\nThis embeds B: ![[loop-test-b]]'
  },
  'loop-test-b': {
    id: 'note-006',
    title: 'Loop Test B',
    content: '# Loop B\n\nThis embeds A (creates loop): ![[loop-test-a]]'
  },
  'deep-nest': {
    id: 'note-007',
    title: 'Deep Nesting Test',
    content: '# Deep\n\n![[features]]'
  },
  'self-reference': {
    id: 'note-008',
    title: 'Self Reference Test',
    content: '# Self\n\nThis tries to embed itself: ![[self-reference]]'
  }
};
```

---

## DevWikiResolver Class

```typescript
// DevWikiResolver implements WikiLinkResolver
class DevWikiResolver implements WikiLinkResolver {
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

// Current note ID for the dev bootstrap document
export const DEV_CURRENT_NOTE_ID = 'note-dev-001';
```

---

## DevBootstrapApp Integration

The `DevBootstrapApp.tsx` will be updated to:
1. Import and instantiate `DevWikiResolver`
2. Pass resolver and `currentNoteId` to `ThorgMarkdownEditor` props
3. Implement `onWikiLinkClick` handler that logs to console and shows alert
4. Pre-populate editor with test markdown containing wiki links

---

## Navigation Support

### Overview

When a user clicks a wiki link in DevBootstrapApp, the editor should navigate to that note's content. This simulates real PKM navigation behavior.

### State Management

DevBootstrapApp needs to track:
1. **Current Note ID**: Which note is being displayed
2. **Current Markdown**: The content of the current note

```typescript
// New state in DevBootstrapApp.tsx
const [currentNoteId, setCurrentNoteId] = useState<string>(DEV_CURRENT_NOTE_ID);
const [markdown, setMarkdown] = useState<string>(DEFAULT_MARKDOWN);
```

### Navigation Handler

> **Dev-only pattern note**: `console.log` is acceptable in DevBootstrapApp because this is dev/test infrastructure, not production code. Production code must use structured logging via `Out` interface per CLAUDE.md guidelines.

```typescript
const handleWikiLinkClick = useCallback((wikiLinkTarget: WikiLinkTarget) => {
  const targetNote = DEV_NOTES[wikiLinkTarget.target];

  if (!targetNote) {
    // Note doesn't exist - could show alert or create-note UI
    // V1: Just log and alert
    console.log(`Wiki link clicked: [[${wikiLinkTarget.target}]] - note does not exist`);
    alert(`Note "${wikiLinkTarget.target}" does not exist. In production, this would offer to create it.`);
    return;
  }

  // Navigate to the target note
  console.log(`Navigating to: [[${wikiLinkTarget.target}]] -> ${targetNote.title}`);
  setCurrentNoteId(targetNote.id);
  setMarkdown(targetNote.content);
}, []);
```

### ThorgMarkdownEditor Integration

```typescript
<ThorgMarkdownEditor
  inMarkdown={markdown}
  onUserEdit={handleWysiwygEdit}
  // New wiki link props (once implemented):
  wikiLinkResolver={devWikiResolver}
  currentNoteId={currentNoteId}
  onWikiLinkClick={handleWikiLinkClick}
/>
```

### UI Enhancement: Current Note Indicator

Display which note is currently being viewed.

**Lookup Approach**: Since `DEV_NOTES` is keyed by `target` (wiki link reference), we need a helper function to find notes by `id`:

```typescript
// Helper function to find note by ID
const findNoteById = (id: string): DevNote | undefined => {
  return Object.values(DEV_NOTES).find(note => note.id === id);
};

// In the component render:
<div className="dev-bootstrap-app__note-indicator">
  Current Note: {findNoteById(currentNoteId)?.title ?? 'Dev Document'}
</div>
```

**Alternative**: If lookups become frequent, define a derived `DEV_NOTES_BY_ID` object:
```typescript
const DEV_NOTES_BY_ID: Record<string, DevNote> = Object.fromEntries(
  Object.values(DEV_NOTES).map(note => [note.id, note])
);
```

**Recommendation for V1**: Use the helper function approach - simpler and sufficient for dev infrastructure.

### Default/Initial State

The DevBootstrapApp should start with the test document (not a real note):
- `DEV_CURRENT_NOTE_ID = 'note-dev-001'` (not in DEV_NOTES)
- `DEFAULT_MARKDOWN` contains the wiki link test document
- Navigation changes to actual notes in DEV_NOTES

### Back Navigation (V1: Out of Scope)

Back navigation (breadcrumb or history) is deferred:
- V1: Simple forward navigation only
- V2+: Could add navigation stack with back button

**Rationale**: 80/20 - forward navigation demonstrates the feature adequately for development testing.

---

## Test Scenarios

| Scenario | How to Test | Expected Behavior |
|----------|-------------|-------------------|
| Basic wiki link | Type `[[welcome]]` | Shows "Welcome Note" title, clickable |
| Wiki link loading | Type `[[welcome]]` | Initially shows target text with loading style, then resolves to title |
| Non-existent link | Type `[[does-not-exist]]` | Shows "does-not-exist" with broken-link styling |
| Aliased link | Type `[[welcome\|My Custom Text]]` | Shows "My Custom Text" |
| Block transclusion | Type `![[tips-and-tricks]]` on own line | Bordered box with "Tips and Tricks" header, content rendered |
| Inline context transclusion | Type `text ![[tips-and-tricks]] more` | V1: Breaks into "text" -> bordered block -> "more" |
| Nested transclusion | Type `![[features]]` | Shows features content which includes `![[tips-and-tricks]]` |
| Loop detection | Type `![[loop-test-a]]` | Shows loop detection message after A->B->A |
| Self-reference | Type `![[self-reference]]` | Shows loop detection (self->self) |
| Deep nesting | Type `![[deep-nest]]` | Multiple levels of transclusion render correctly |

The test scenarios should be tested with automated unit testing.

---

## Sample Test Markdown

```markdown
# Wiki Link Test Document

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
```
