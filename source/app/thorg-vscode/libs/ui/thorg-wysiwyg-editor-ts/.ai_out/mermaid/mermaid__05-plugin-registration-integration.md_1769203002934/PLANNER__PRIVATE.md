# PLANNER Private Context: Task 05 - Plugin Registration and Integration

## Revision History

- **Iteration 1**: Added `createMermaidPlugin()` factory and `MermaidPluginResult` type per reviewer feedback. The task requirements explicitly call for this pattern, and while a simpler direct-import approach could work, consistency with wiki-link pattern and meeting acceptance criteria takes priority.

## Key Files Analyzed

### Source Files
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/components/ThorgMarkdownEditor.tsx` - Main integration point (203 lines)
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/index.ts` - Plugin exports (all components ready)
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/mermaidDiagramView.ts` - View factory
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/plugins/mermaid/mermaidDiagram.css` - Styles (uses CSS variables)

### Test Pattern Files
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/test/usecase/bracket-escaping.test.tsx` - Integration test pattern to follow
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/components/ThorgMarkdownEditor.test.tsx` - Basic editor test

## Exact Code Changes Needed

### 1. src/plugins/mermaid/index.ts Changes

**Add import at top (after existing imports):**
```typescript
import type { MilkdownPlugin } from '@milkdown/ctx';
```

**Add before the final exports block:**
```typescript
/**
 * Result of creating a mermaid plugin.
 */
export interface MermaidPluginResult {
  /** The plugin array to pass to editor.use() */
  readonly plugins: MilkdownPlugin[];
  /** The node schema instance - needed for view registration */
  readonly nodeSchema: typeof mermaidDiagramNode;
}

/**
 * Creates a mermaid plugin for the editor.
 *
 * @returns Object with plugins array and nodeSchema for view registration
 *
 * @example
 *   const mermaidPlugin = useMemo(() => createMermaidPlugin(), []);
 *   Editor.make()
 *     .use(mermaidPlugin.plugins)
 *     .use(createMermaidDiagramView(nodeViewFactory, mermaidPlugin.nodeSchema))
 */
export function createMermaidPlugin(): MermaidPluginResult {
  return {
    plugins: [remarkMermaid, mermaidDiagramNode],
    nodeSchema: mermaidDiagramNode,
  };
}
```

### 2. ThorgMarkdownEditor.tsx Changes

**Line ~13 (after wiki-link imports):**
```typescript
import {
  createMermaidPlugin,
  createMermaidDiagramView
} from '../plugins/mermaid';
import '../plugins/mermaid/mermaidDiagram.css';
```

**In MilkdownEditorCore component body (before useEditor):**
```typescript
// Mermaid plugin - always enabled
const mermaidPlugin = useMemo(() => createMermaidPlugin(), []);
```

**Line ~131 (after wiki-link view registration):**
```typescript
// Mermaid diagram support - always enabled
.use(mermaidPlugin.plugins)
.use(createMermaidDiagramView(nodeViewFactory, mermaidPlugin.nodeSchema))
```

## Potential Issues Identified

### 1. Plugin Order Matters
remarkMermaid must come after commonmark (which creates code nodes).
Position after wiki features is safe.

### 2. Object Identity for $view
The view factory defaults to the imported mermaidDiagramNode.
Since we use the same import in both places, object identity is preserved.

### 3. CSS Variables
mermaidDiagram.css uses CSS variables from editor-variables.css.
These are already loaded via styling/index.css in the app.

## Test File Structure

```
src/test/usecase/mermaid-integration.test.tsx
```

Test structure:
```typescript
import { render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import { ThorgMarkdownEditor, type UserEdit } from '../../components/ThorgMarkdownEditor';

describe('Mermaid Diagram Integration', () => {
  describe('GIVEN markdown with mermaid code block', () => {
    const mermaidMarkdown = `# Test

\`\`\`mermaid
graph TD
  A --> B
\`\`\`
`;

    it('WHEN rendered THEN editor loads successfully', async () => {
      // Test editor renders
    });

    it('WHEN user makes edit THEN mermaid block round-trips correctly', async () => {
      // Test round-trip
    });
  });
});
```

## Complexity Assessment

This is a SIMPLE integration task:
- All components exist and are tested
- Pattern is established (wiki-link integration)
- No configuration needed
- No conditional logic needed

Estimated implementation: 1 hour or less.

## Risk Mitigation

1. **If NodeView doesn't render**: Check object identity - pass mermaidDiagramNode explicitly
2. **If CSS doesn't apply**: Verify CSS import is before component renders
3. **If tests fail**: Check async timing - mermaid rendering is async

## Notes for IMPLEMENTER

1. **Phase 1 first**: Add factory to index.ts before modifying ThorgMarkdownEditor
2. The CSS import should go after the theme import but before any component code
3. The plugin chain order: mermaidPlugin.plugins (contains remarkMermaid + mermaidDiagramNode) -> createMermaidDiagramView
4. Unlike wiki-link, mermaid has NO conditional loading - it's always enabled
5. The existing mock in `__mocks__/mermaidRenderer.ts` should handle tests
6. Use `useMemo` for the factory call to avoid recreating the plugin object on every render

## Reviewer Feedback Response

The reviewer correctly identified that:
1. Task requirements explicitly require `createMermaidPlugin()` factory
2. `MermaidPluginResult` type must be exported
3. `createMermaidDiagramView` already exists (from Task 04) - plan should clarify this is just wiring

All feedback was valid and has been incorporated into the revised plan.
