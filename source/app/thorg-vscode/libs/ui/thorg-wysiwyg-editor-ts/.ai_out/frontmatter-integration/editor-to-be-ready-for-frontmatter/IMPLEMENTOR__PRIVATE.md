# Implementor Private Notes - Frontmatter Integration

## Implementation State: COMPLETE (Review Iteration 1 Addressed)

## Context for Next Iteration

### What Was Done

1. Added `@thorg/core-data-only` dependency to `package.json`
2. Updated `ThorgMarkdownEditor` interfaces:
   - Added `inFrontmatter: NoteFrontmatter` prop (required)
   - Added `outFrontmatter: NoteFrontmatter` to `UserEdit`
   - Made `wikiLinkResolver` required
   - Removed `currentNoteId` prop
   - Removed `outFactory` prop
3. Created test fixtures in `src/test/fixtures/`
4. Updated all test files to provide required props

### Key Implementation Details

**Frontmatter Ref Pattern:**
The `inFrontmatterRef` pattern is used to access the current frontmatter in the listener callback without causing re-renders:
```typescript
const inFrontmatterRef = useRef(inFrontmatter);
useEffect(() => {
  inFrontmatterRef.current = inFrontmatter;
}, [inFrontmatter]);
```

**WikiLinkContextProvider:**
Still uses internal `currentNoteId` prop name, but now receives `inFrontmatter.id`:
```typescript
<WikiLinkContextProvider
  resolver={wikiLinkResolver}
  currentNoteId={inFrontmatter.id}
  ...
>
```

### Known Issues

**DevBootstrapApp.test.tsx Pre-existing Failures:**
- 5 tests fail due to React version mismatch errors
- These failures exist on master branch
- Error: "A React Element from an older version of React was rendered"
- Likely caused by mermaid library bundling an older React version
- Not related to frontmatter changes

### Files Not Modified (Per Plan)

- `WikiLinkContext.tsx` - No changes needed (internal API)
- `WikiLinkContext.test.tsx` - No changes needed (tests internal logic)

### Verification Commands

```bash
# Run all tests (excluding pre-existing failures)
npm run test:unit:run -- --exclude='**/DevBootstrapApp.test.tsx'

# Run specific test files
npx vitest run src/external/ThorgMarkdownEditor.test.tsx
npx vitest run src/test/usecase/bracket-escaping.test.tsx
```

### Next Steps for Review

1. Verify interface changes meet consumer needs
2. Consider if `outFactory` removal is acceptable (was only used for dev warning)
3. Decide if `DevBootstrapApp.test.tsx` failures need separate fix

## Review Iteration 1

### Feedback Received

1. **Empty ID edge case test** - REJECTED (PARETO/YAGNI)
2. **outFactory removal underdocumented** - Already addressed in PUBLIC.md
3. **Test helper inflexibility** - REJECTED (YAGNI)
4. **outFrontmatter JSDoc** - ACCEPTED and implemented

### Changes Made

- Added JSDoc comments to `UserEdit` interface in `ThorgMarkdownEditor.tsx`:
  - `outMarkdown`: "Markdown content after user edit"
  - `outFrontmatter`: Documents passthrough behavior from `inFrontmatter`
  - `timestampMillis`: "When the edit occurred (Date.now())"

### Rationale for Rejections

- **Empty ID test**: The `NoteFrontmatter.id` is typed as `string`. Any string (including empty) is valid. Loop detection behavior with empty ID is the responsibility of the transclusion plugin, not this component. Adding tests for every string permutation violates PARETO.

- **Test helper flexibility**: No current tests need custom frontmatter. Adding optional parameters for hypothetical future needs adds complexity now. Easy to refactor when actually needed.
