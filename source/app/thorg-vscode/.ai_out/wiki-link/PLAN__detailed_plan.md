# Detailed Plan: Document Refactoring and Navigation Planning

## 1. Problem Understanding

### Goals
1. **Document Refactoring**: Extract DevWikiResolver implementation details from the high-level design document into a dedicated supporting document
2. **Navigation Planning**: Plan how DevBootstrapApp handles wiki link navigation (changing displayed note on click)

### Constraints
- High-level design should remain concise and focused on architecture decisions
- Supporting documents should contain implementation details
- Navigation must work with existing `DEV_NOTES` mock database
- DevBootstrapApp must integrate with `ThorgMarkdownEditor`'s upcoming wiki link props

### Assumptions
- The `DevNote` interface definition is acceptable to keep in either document (user indicated it could stay in high-level)
- Navigation is for V1 development testing only, not production use
- Back navigation is optional for V1 (simple forward navigation is sufficient)

---

## 2. Document Refactoring Plan

### 2.1 Content to MOVE to `supporting/dev-wiki-resolver.md`

**Source**: "Development Testing (DevWikiResolver)" section through end of "Sample Test Markdown" code block in `wiki-link-high-level.md`

> **Note**: Line numbers are approximate and may shift during edits. Use section headers to locate content reliably.

The following sections will be moved:

#### A. DevWikiResolver Implementation Code Block
**Section Header**: "Development Testing (DevWikiResolver)" - TypeScript code block

The TypeScript code block containing:
- `DevNote` interface (can stay or move - see 2.2)
- `DEV_NOTES` mock database (8 sample notes)
- `DevWikiResolver` class implementation
- `DEV_CURRENT_NOTE_ID` constant

#### B. Test Scenarios Table
**Section**: Table after the code block with "Scenario | Wiki Link Syntax | Expected Behavior" header

Complete table with 10 test scenarios:
- Basic wiki link
- Wiki link loading
- Non-existent link
- Aliased link
- Block transclusion
- Inline context transclusion
- Nested transclusion
- Loop detection
- Self-reference
- Deep nesting

#### C. DevBootstrapApp Integration Notes
**Section**: Bullet list starting with "DevBootstrapApp.tsx will:"

The bullet list describing what DevBootstrapApp.tsx will do:
1. Import and instantiate DevWikiResolver
2. Pass resolver and currentNoteId to ThorgMarkdownEditor props
3. Implement onWikiLinkClick handler
4. Pre-populate editor with test markdown

#### D. Sample Test Markdown
**Section**: Markdown code block following "Sample Test Markdown for Copy-Paste"

The complete markdown code block for testing wiki links.

---

### 2.2 Content to KEEP in `wiki-link-high-level.md`

#### A. Section Header and Purpose (Keep as brief reference)
Keep a minimal "Development Testing (DevWikiResolver)" section that:
- States the purpose: "For interactive development testing"
- States the location: `src/dev/DevWikiResolver.ts`
- Links to the supporting document

#### B. Optionally Keep DevNote Interface
The `DevNote` interface is small and useful context:
```typescript
interface DevNote {
  id: string;      // Unique identifier for loop detection
  title: string;   // Display title
  content: string; // Markdown content
}
```
**Decision**: Keep a brief mention but move the full interface to supporting doc.

---

### 2.3 Updated High-Level Section (Replacement)

**Replace**: "Development Testing (DevWikiResolver)" section through end of "Sample Test Markdown" code block with:

```markdown
## Development Testing (DevWikiResolver)

To enable interactive testing during development, we create a `DevWikiResolver` in `src/dev/` that simulates wiki link resolution with predefined notes.

**Location**: `src/dev/DevWikiResolver.ts`

**Purpose**: Mock implementation of `WikiLinkResolver` with predefined notes for testing all wiki link scenarios (basic links, transclusion, loop detection, etc.).

**Detailed implementation**: See [`./supporting/dev-wiki-resolver.md`](supporting/dev-wiki-resolver.md)
```

This keeps the high-level document focused on architecture while deferring implementation details.

---

## 3. New Supporting Document Structure

### File: `plan/wiki-link/supporting/dev-wiki-resolver.md`

```
# DevWikiResolver - Development Testing Infrastructure

## Overview
[Brief purpose statement]

## DevNote Interface
[Interface definition]

## Mock Notes Database (DEV_NOTES)
[Full mock database with 8 notes]

## DevWikiResolver Class
[Class implementation]

## DevBootstrapApp Integration
[Integration requirements including navigation]

## Navigation Support (NEW)
[Detailed navigation planning - see Section 4]

## Test Scenarios
[Test scenarios table]

## Sample Test Markdown
[Full markdown for testing]
```

---

## 4. Navigation Planning (New Content for Supporting Doc)

### 4.1 Overview

When a user clicks a wiki link in DevBootstrapApp, the editor should navigate to that note's content. This simulates real PKM navigation behavior.

### 4.2 State Management

DevBootstrapApp needs to track:
1. **Current Note ID**: Which note is being displayed
2. **Current Markdown**: The content of the current note

```typescript
// New state in DevBootstrapApp.tsx
const [currentNoteId, setCurrentNoteId] = useState<string>(DEV_CURRENT_NOTE_ID);
const [markdown, setMarkdown] = useState<string>(DEFAULT_MARKDOWN);
```

### 4.3 Navigation Handler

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

### 4.4 ThorgMarkdownEditor Integration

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

### 4.5 UI Enhancement: Current Note Indicator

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

### 4.6 Default/Initial State

The DevBootstrapApp should start with the test document (not a real note):
- `DEV_CURRENT_NOTE_ID = 'note-dev-001'` (not in DEV_NOTES)
- `DEFAULT_MARKDOWN` contains the wiki link test document
- Navigation changes to actual notes in DEV_NOTES

### 4.7 Back Navigation (V1: Out of Scope)

Back navigation (breadcrumb or history) is deferred:
- V1: Simple forward navigation only
- V2+: Could add navigation stack with back button

**Rationale**: 80/20 - forward navigation demonstrates the feature adequately for development testing.

---

## 5. Implementation Phases

### Phase A: Document Refactoring

| Step | Action |
|------|--------|
| A1 | Create `supporting/dev-wiki-resolver.md` with header and overview |
| A2 | Move DevWikiResolver implementation code block |
| A3 | Move test scenarios table |
| A4 | Move DevBootstrapApp integration notes |
| A5 | Move sample test markdown |
| A6 | Add navigation planning section (new content) |
| A7 | Replace high-level DevWikiResolver section with brief reference |
| A8 | Verify all links work correctly |

### Phase B: Navigation Implementation (Future - when wiki link feature is built)

| Step | Action |
|------|--------|
| B1 | Create DevWikiResolver instance (needed for DEV_NOTES access) |
| B2 | Add currentNoteId and findNoteById state/helper to DevBootstrapApp |
| B3 | Implement handleWikiLinkClick with navigation logic |
| B4 | Pass new props to ThorgMarkdownEditor |
| B5 | Add current note indicator UI |
| B6 | Test all navigation scenarios from test table |

> **Note**: B1 must precede B2 because the state depends on `DEV_NOTES` from the resolver module.

---

## 6. Files Affected

| File | Action |
|------|--------|
| `plan/wiki-link/wiki-link-high-level.md` | EDIT - Replace DevWikiResolver section with brief reference |
| `plan/wiki-link/supporting/dev-wiki-resolver.md` | CREATE - New file with moved content + navigation planning |
| `src/dev/DevBootstrapApp.tsx` | FUTURE EDIT - Add navigation (when wiki link feature is implemented) |
| `src/dev/DevWikiResolver.ts` | FUTURE CREATE - Actual implementation |

---

## 7. Verification Checklist

### Document Refactoring
- [ ] `dev-wiki-resolver.md` contains all implementation details
- [ ] `wiki-link-high-level.md` has brief reference with link
- [ ] All internal links work (`./supporting/dev-wiki-resolver.md`)
- [ ] No content duplication between documents
- [ ] Navigation planning is complete and actionable

### Navigation Logic
- [ ] State management approach is clear
- [ ] Click handler covers existing and non-existing notes
- [ ] Integration with ThorgMarkdownEditor props is specified
- [ ] V1 scope is clear (no back navigation)

---

## 8. Open Questions / Decisions Needed

None - all requirements are clear from the provided context.

---

## 9. Risk Mitigation

| Risk | Mitigation |
|------|------------|
| Link breakage | Keep consistent relative paths (`./supporting/`) |
| Content loss during move | Move section by section, verify each |
| Navigation complexity creep | Explicitly scope V1 to forward navigation only |

---

## 10. Revision Log

### Revision 1 (2026-01-22) - Addressing PLAN_REVIEWER Feedback

**Status**: APPROVED WITH MINOR REVISIONS

#### Changes Made

| Feedback Point | Action | Section Updated |
|----------------|--------|-----------------|
| Line numbers are approximate | ACCEPTED - Changed to section header references | 2.1, 2.3 |
| console.log is acceptable for dev code | ACCEPTED - Added explicit clarification note | 4.3 |
| DEV_NOTES_BY_ID undefined | ACCEPTED - Clarified lookup approach with helper function | 4.5 |
| Keep DevNote in high-level (optional) | REJECTED - Current "brief mention" approach keeps high-level concise | N/A |
| Reorder Phase B steps (optional) | ACCEPTED - B1/B2 reordered for logical dependency flow | Phase B |

#### Rationale for Rejections

**DevNote interface in high-level doc**: The plan already specifies "Keep a brief mention" which provides sufficient context. Moving the full interface to supporting doc keeps the high-level document focused on architecture decisions (PARETO: 80% value with less content). The interface is not truly architectural - it's a data structure for mock testing infrastructure.
