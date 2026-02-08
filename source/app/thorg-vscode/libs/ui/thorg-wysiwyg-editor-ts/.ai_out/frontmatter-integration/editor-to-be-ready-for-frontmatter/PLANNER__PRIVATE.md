# Frontmatter Integration Plan - Planner Private Notes

## Iteration 1 Summary

### Feedback Review

Reviewed 4 feedback points from PLAN_REVIEWER:

1. **Incomplete test file inventory** - ACCEPTED
   - Verified via grep: 6 test files use ThorgMarkdownEditor, not 4
   - Added Phase 4.6 to cover the missing files

2. **Remove NoteFrontmatter re-export** - PARTIAL
   - Accepted removing re-export (DRY violation)
   - Added JSDoc documentation for import guidance instead

3. **Merge Phases 2-4** - PARTIAL
   - Merged Phases 2 and 3 (both interface changes)
   - Kept Phase 4 (internal wiring) separate for clarity

4. **Single testHelpers.ts** - REJECTED
   - fixtures/ pattern is more scalable and follows SRP

### Analysis Summary (from Iteration 0)

#### Files Analyzed

| File | Path | Role |
|------|------|------|
| ThorgMarkdownEditor.tsx | `src/external/` | Main component - props interface, listener emission |
| ThorgMarkdownEditor.test.tsx | `src/external/` | Tests - need frontmatter + resolver |
| DevBootstrapApp.tsx | `src/internal/dev/` | Dev harness - uses currentNoteId state |
| DevBootstrapApp.test.tsx | `src/internal/dev/` | Dev tests - should work after app update |
| WikiLinkContext.tsx | `src/internal/context/` | Internal context - keep currentNoteId internally |
| WikiLinkContext.test.tsx | `src/internal/context/` | Tests internal logic - no changes needed |
| NestedMilkdownEditor.tsx | `src/internal/plugins/standard-transclusion/` | Uses WikiLinkContext - no changes needed |
| index.ts | `src/external/` | Barrel - NO re-export (changed in iteration 1) |
| package.json | root | Add @thorg/core-data-only dependency |
| NoteFrontmatter.ts | `thorg-core-data-only-ts/` | Type definition - already exists |

#### Additional Test Files (discovered in iteration 1)

| File | Path | Needs Update |
|------|------|--------------|
| bracket-escaping.test.tsx | `src/test/usecase/` | YES - renders ThorgMarkdownEditor directly |
| mermaid-integration.test.tsx | `src/test/usecase/` | YES - renders ThorgMarkdownEditor directly |
| mermaid-navigation.test.tsx | `src/test/usecase/` | YES - renders ThorgMarkdownEditor directly |
| htmlElements.integration.test.tsx | `src/internal/plugins/html-elements/` | YES - renders ThorgMarkdownEditor directly |
| WikiLinkView.test.tsx | `src/internal/plugins/wiki-link/` | NO - doesn't render ThorgMarkdownEditor |
| MermaidDiagramView.test.tsx | `src/internal/plugins/mermaid/` | NO - doesn't render ThorgMarkdownEditor |
| DevVSCEditorEmulator.test.tsx | `src/internal/dev/` | NO - doesn't render ThorgMarkdownEditor |
| App.test.tsx | `src/` | NO - doesn't render ThorgMarkdownEditor |

### Key Observations

1. **WikiLinkContextProvider keeps `currentNoteId` prop**
   - It's an internal API, not exposed to consumers
   - ThorgMarkdownEditor passes `inFrontmatter.id` to it
   - No need to change internal context interface

2. **Tests use different patterns**
   - ThorgMarkdownEditor.test.tsx uses `renderEditorAndWaitForReady()` helper
   - Other test files render directly - need individual updates

3. **DevBootstrapApp manages state locally**
   - Currently: `useState<string>(DEV_CURRENT_NOTE_ID)`
   - Change to: `useState<NoteFrontmatter>({ id: DEV_CURRENT_NOTE_ID, title: 'Dev Document' })`

4. **The listener callback needs frontmatter**
   - Use ref pattern consistent with onUserEdit

### Design Decision: Frontmatter Threading

**Decision:** Use ref pattern consistent with onUserEdit:
```typescript
const inFrontmatterRef = useRef(inFrontmatter);
useEffect(() => {
  inFrontmatterRef.current = inFrontmatter;
}, [inFrontmatter]);
```

Then in listener:
```typescript
onUserEditRef.current({
  outMarkdown: markdown,
  outFrontmatter: inFrontmatterRef.current,
  timestampMillis: Date.now(),
});
```

### Risks Identified

1. **Breaking change impact** - Consumers must update
   - Mitigation: Clear documentation in plan
   - This is expected/requested by requirements

2. **Test fixtures location** - Creating new directory
   - Risk: Could conflict with existing patterns
   - Mitigation: Place in `src/test/fixtures/` (standard pattern)
   - Decision: Keeping fixtures/ structure per iteration 1 review

### Complexity Assessment

**Low complexity** - This is primarily an interface change:
- Adding a prop
- Making a prop required
- Removing a prop
- Updating tests

No algorithmic changes, no new features, no complex state management.

## State for Next Session

If this plan is continued:
1. All phases are documented in `implementation_plan.md` (v1.1)
2. Ready for final review
3. No blockers identified
4. Addressed all reviewer feedback with clear rationale
