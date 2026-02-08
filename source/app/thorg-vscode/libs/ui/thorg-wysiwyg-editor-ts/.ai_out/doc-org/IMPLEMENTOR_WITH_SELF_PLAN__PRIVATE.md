# IMPLEMENTOR Private Context - doc-org (React Component Standards Review)

## Task: Review and Update React Component Standards

## Research Completed

### Project Context
- React 19.2.0 (package.json)
- Milkdown 7.18.0
- Current components: ThorgMarkdownEditor, DevBootstrapApp, DevVSCEditorEmulator

### React 19 New Features Reviewed

**Key hooks that may be relevant:**
1. `use()` - Read promises/context in render
2. `useOptimistic` - Optimistic UI updates
3. `useActionState` - Form action state management
4. `useTransition` - Non-blocking state updates
5. `useEffectEvent` (19.2) - Non-reactive logic in effects

### Current Component Patterns Observed

**ThorgMarkdownEditor.tsx:**
- Uses `useRef` for isProgrammaticUpdate flag (stable ref pattern)
- Uses `useRef` for callback ref (onUserEditRef) to avoid stale closures
- Uses `useEffect` to sync callback ref
- Uses `useInstance` and `useEditor` from Milkdown

**DevBootstrapApp.tsx:**
- Uses `useState` for local state
- Uses `useCallback` with dependency for callbacks

## Analysis of Current Doc

Current `2_react_component_standards.md` has 18 lines with 3 sections:
1. Component Design (4 bullet points - mostly generic)
2. State Management (3 bullet points - generic)
3. Milkdown/ProseMirror Patterns (3 bullet points - project-specific)

### Issues Identified

1. **Too Generic**: Bullet points like "Functional components only" and "Composition over inheritance" are covered in `1_core_principles.md` already (DRY violation)

2. **Missing React 19 Specifics**: No mention of:
   - `use()` for promise handling
   - `useEffectEvent` for the stable ref pattern (which the codebase uses manually!)
   - `useOptimistic` for optimistic updates (relevant for sync layer)

3. **Missing Milkdown Integration Patterns**: The codebase has specific patterns:
   - Stable callback refs with useRef + useEffect sync
   - isProgrammaticUpdate ref pattern for distinguishing user vs programmatic edits
   - queueMicrotask timing for flag resets

4. **Redundancy**: "Composition over inheritance" already in 1_core_principles.md

## Plan

1. Remove generic React advice already covered elsewhere
2. Add React 19 specific hooks that are relevant
3. Add Milkdown/editor-specific React patterns from actual codebase
4. Keep it SUCCINCT

## Estimated Changes
- Remove: Generic bullets covered in 1_core_principles.md
- Add: React 19 hooks relevant to this project
- Add: Editor-specific patterns from actual codebase

## Completion Status

**COMPLETED** - Commit 904d64f

Changes made:
- `2_react_component_standards.md`: Rewritten from 18 to 39 lines
- `CLAUDE.md`: Regenerated with updated content
- Commit: "Update 2_react_component_standards.md with React 19 and project-specific patterns"
