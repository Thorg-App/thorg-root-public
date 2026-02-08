# Icon Component System - Implementation Plan (v2)

## Revision Summary

**Changes from v1**:
1. **Folder naming clarified**: Use existing `PapersOverlaidOnEachOtherHasNumber` folder (already exists and follows CLAUDE.md convention)
2. **BaseIcon simplified to shared types only**: No BaseIcon component; use `IconBaseProps` type instead
3. **Count edge cases documented**: Internal accepts any integer; displays "0" for <=0, "9+" for >9
4. **Phases 1 & 2 merged**: Since BaseIcon is now types-only, no separate phase needed
5. **External icons have no CSS files**: Pure wrappers only

---

## 1. Problem Understanding

### Goal
Create a two-layer icon component system in `thorg-react-primitives`:
1. **Internal icons** (`src/internal/icon/`) - Named by visual appearance, reusable building blocks
2. **External icons** (`src/external/icon/`) - Named by semantic meaning in Thorg, wrap internal icons

### Key Requirements
- Icons with dynamic data (e.g., count) must have those as **REQUIRED** props
- Support light and dark mode via CSS `prefers-color-scheme`
- Browser-safe (no Node.js APIs)
- Follow existing Button component patterns

### Constraints
- Must use inline SVG for dynamic content (e.g., count badge text)
- CSS must handle `currentColor` for theme adaptation
- Internal icons are purely visual; external icons provide semantic context

---

## 2. High-Level Architecture

```
src/
  |- index.ts                    # Public API (exports external icons only)
  |
  |- internal/
  |    |- icon/
  |         |- types.ts          # Shared IconBaseProps type
  |         |- PapersOverlaidOnEachOtherHasNumber/
  |         |- ...
  |
  |- external/
       |- icon/
            |- WikiLinkHasMultipleTargetNotesIcon/
            |- ...
```

### Data Flow
```
External Icon (semantic)
    ├── Props: semantic data (targetCount, etc.)
    ├── Validates business rules (e.g., >= 2)
    ├── Translates to internal props
    └── Renders Internal Icon (visual)
            ├── Props: visual data (count, etc.)
            └── Renders SVG with CSS
```

### Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| Inline SVG | Required for dynamic text (count badge) |
| `currentColor` | Inherits text color for theme support |
| CSS via className | Consistent with Button pattern |
| REQUIRED props for dynamic data | Explicit over implicit; avoids magic defaults |
| Types only, no BaseIcon component | KISS - follows Button pattern (no BaseButton exists) |
| External icons = pure wrappers | No CSS files; styling lives in internal icons only |

---

## 3. Implementation Phases

### Phase 1: Internal Icon (Papers Overlaid with Number)

**Goal**: Implement the provided SVG as an internal icon with shared types

**Components Affected**: `src/internal/icon/`

**Key Steps**:
1. Create `types.ts` with `IconBaseProps` interface
2. Implement `PapersOverlaidOnEachOtherHasNumber` component (uses existing folder)
3. Accept REQUIRED `count` prop (number)
4. Format count for display:
   - `count <= 0`: Display "0"
   - `count > 9`: Display "9+"
   - Otherwise: Display as-is
5. Implement CSS for light/dark mode badge colors
6. Write unit tests
7. Create barrel exports

**Files to Create**:
```
src/internal/icon/types.ts

src/internal/icon/PapersOverlaidOnEachOtherHasNumber/
  |- PapersOverlaidOnEachOtherHasNumber.tsx
  |- PapersOverlaidOnEachOtherHasNumber.css
  |- PapersOverlaidOnEachOtherHasNumber.test.tsx
  |- index.ts

src/internal/icon/index.ts
```

**Verification**: Icon renders with dynamic count, passes tests

---

### Phase 2: External Icon (WikiLink Multi-Target)

**Goal**: Create semantic wrapper for wiki link multi-target indicator

**Dependencies**: Phase 1 (PapersOverlaidOnEachOtherHasNumber)

**Key Steps**:
1. Create `WikiLinkHasMultipleTargetNotesIcon` component
2. Accept REQUIRED `targetCount` prop (number, must be >= 2)
3. Validate `targetCount >= 2` (throw or log warning if violated)
4. Delegate to `PapersOverlaidOnEachOtherHasNumber` with count
5. Generate semantic aria-label (e.g., "2 target notes")
6. Write unit tests
7. **No CSS file** - pure wrapper only

**Files to Create**:
```
src/external/icon/WikiLinkHasMultipleTargetNotesIcon/
  |- WikiLinkHasMultipleTargetNotesIcon.tsx
  |- WikiLinkHasMultipleTargetNotesIcon.test.tsx
  |- index.ts

src/external/icon/index.ts
```

**Verification**: External icon wraps internal correctly, passes tests

---

### Phase 3: Showcase and Visual Testing

**Goal**: Add icons to App.tsx showcase for visual verification

**Dependencies**: Phases 1-2

**Key Steps**:
1. Add Icon section to App.tsx
2. Display internal and external icons with various counts
3. Show counts: 0, 1, 2, 5, 9, 10, 99 (to demonstrate edge cases)
4. Document visual appearance in light/dark mode

**Verification**: Visual inspection via `npm run dev` and screenshots

---

## 4. Technical Considerations

### Icon Base Props Type (Shared)

```typescript
// src/internal/icon/types.ts

/**
 * Common props for all icons.
 */
export interface IconBaseProps {
  /** Icon size in pixels. Defaults to 24. */
  readonly size?: number
  /** Additional CSS class names. */
  readonly className?: string
  /** Accessible label for screen readers. */
  readonly 'aria-label'?: string
}
```

### Papers Overlaid Props (Internal)

```typescript
export interface PapersOverlaidOnEachOtherHasNumberProps extends IconBaseProps {
  /** Count to display in badge. REQUIRED. */
  readonly count: number
}
```

### WikiLink Icon Props (External)

```typescript
export interface WikiLinkHasMultipleTargetNotesIconProps extends Omit<IconBaseProps, 'aria-label'> {
  /** Number of target notes. REQUIRED. Must be >= 2. */
  readonly targetCount: number
}
```

### Count Display Logic

```typescript
function formatBadgeCount(count: number): string {
  if (count <= 0) return '0'
  if (count > 9) return '9+'
  return String(count)
}
```

### CSS Strategy

- Use `currentColor` for strokes to inherit text color
- Badge fill: theme-aware (dark bg in light mode, maintain visibility)
- Badge text: white for contrast
- Support `prefers-color-scheme: light` media query

---

## 5. Testing Strategy

### Unit Tests (Vitest)

**Internal Icon (PapersOverlaidOnEachOtherHasNumber)**:
1. Renders with required props
2. Applies correct CSS classes
3. Count display edge cases:
   - count = 0 displays "0"
   - count = 5 displays "5"
   - count = 9 displays "9"
   - count = 10 displays "9+"
   - count = 99 displays "9+"
   - count = -1 displays "0"
4. Size prop changes SVG dimensions (default and custom)
5. Custom className is appended

**External Icon (WikiLinkHasMultipleTargetNotesIcon)**:
1. Renders internal icon with correct count
2. Generates semantic aria-label
3. Forwards size and className props
4. Validation: targetCount < 2 behavior documented

### Visual Tests (Playwright E2E)

1. Navigate to dev server
2. Screenshot icon section
3. Verify appearance in light/dark mode
4. Compare counts: 0, 1, 2, 5, 9, 10, 99

---

## 6. File Naming Conventions

| Layer | Folder Pattern | File Pattern |
|-------|----------------|--------------|
| Internal | `src/internal/icon/{PascalCaseName}/` | `{Name}.tsx`, `{Name}.css`, `{Name}.test.tsx`, `index.ts` |
| External | `src/external/icon/{PascalCaseName}/` | `{Name}.tsx`, `{Name}.test.tsx`, `index.ts` |

**Naming Rules**:
- Internal: Describe what it **looks like** (e.g., `PapersOverlaidOnEachOtherHasNumber`)
- External: Describe what it **means** in Thorg (e.g., `WikiLinkHasMultipleTargetNotesIcon`)

---

## 7. Initial Icon Inventory

### Phase 1-2 (MVP)

| External (Semantic) | Internal (Visual) | Dynamic Props |
|---------------------|-------------------|---------------|
| `WikiLinkHasMultipleTargetNotesIcon` | `PapersOverlaidOnEachOtherHasNumber` | count (REQUIRED) |

### Future Icons (Not in Scope)

| External (Semantic) | Internal (Visual) | Notes |
|---------------------|-------------------|-------|
| `StubNoteIcon` | `DashedDocument` | Stub/virtual note |
| `NoteIcon` | `Document` | Regular note |
| `VaultIcon` | `Folder` | Note collection |
| `WorkspaceIcon` | `MultipleFolders` | Contains vaults |
| `HierarchyIndicatorIcon` | `ChevronRight` | Parent-child |
| `EmbedIcon` | `LinkArrowIn` | Embedded content |

---

## 8. Acceptance Criteria

### Shared Types (Phase 1)
- [ ] `IconBaseProps` type exists in `src/internal/icon/types.ts`
- [ ] Type exported from internal icon barrel

### Papers Overlaid Icon (Phase 1)
- [ ] `PapersOverlaidOnEachOtherHasNumber` renders SVG with dynamic count
- [ ] Count edge cases handled: <=0 shows "0", >9 shows "9+"
- [ ] Icon inherits text color via `currentColor`
- [ ] Badge is visible in both light and dark mode
- [ ] Unit tests pass for all scenarios

### WikiLink Icon (Phase 2)
- [ ] `WikiLinkHasMultipleTargetNotesIcon` wraps internal icon correctly
- [ ] `targetCount` prop is REQUIRED
- [ ] Validates targetCount >= 2 (behavior documented/tested)
- [ ] Provides semantic aria-label automatically
- [ ] **No CSS file** - pure wrapper
- [ ] Unit tests pass
- [ ] Exported from `src/index.ts`

### Visual (Phase 3)
- [ ] Icons visible in App.tsx showcase
- [ ] Screenshots captured showing light/dark mode
- [ ] Edge case counts displayed (0, 1, 2, 9, 10, 99)
- [ ] Visual appearance matches design intent

---

## 9. Open Questions

None - requirements are clear.

---

## 10. Export Strategy

**Public API** (`src/index.ts`):
- Export ONLY external icons
- Export their prop types

**Internal** (not exported from root):
- Internal icons are implementation details
- Can be imported directly if needed: `from 'thorg-react-primitives/internal/icon/...'`

This keeps the public API clean and semantic.

---

## Reviewer Feedback Response

### Required Revisions - Addressed

1. **Folder naming clarified**: Using existing `PapersOverlaidOnEachOtherHasNumber` folder. This name is more descriptive (follows CLAUDE.md guideline for visual description) and the folder already exists. No need to delete or rename.

2. **BaseIcon simplified**: Removed `BaseIcon` component entirely. Now using `IconBaseProps` type only (in `types.ts`). This follows the Button pattern which has no BaseButton component.

3. **Count edge cases documented**:
   - `count <= 0`: Display "0"
   - `count > 9`: Display "9+"
   - Internal icon accepts any integer without validation
   - External icon validates `targetCount >= 2`

### Suggestions - Accepted/Rejected

1. **Merge Phase 1 and 2**: **ACCEPTED** - Phases merged. Original Phase 1 (infrastructure) and Phase 2 (internal icon) are now a single Phase 1.

2. **External icons no CSS files**: **ACCEPTED** - Explicitly documented that external icons are pure wrappers with no CSS files.

---

## CONVERGENCE SIGNAL
READY_FOR_IMPLEMENTATION
