# Implementation Plan: Task 06 - Visual Testing and Polish

## Problem Understanding

### Goal
Validate the Mermaid diagram implementation (Tasks 01-05) through visual testing in the DevBootstrapApp, ensuring quality across common diagram types, edge cases, and maintaining consistency with the Nord theme.

### Context
- Tasks 01-05 completed: Core infrastructure, ProseMirror node schema, mermaid renderer service, React NodeView component, and plugin registration are all integrated
- The project uses Playwright MCP for visual testing (no dedicated e2e test framework)
- Existing screenshots in `.playwright-mcp/` show the visual testing approach
- The mermaid renderer uses `theme: 'dark'` which matches Nord aesthetic

### Constraints
- Visual testing is manual via Playwright MCP browser tool (not automated CI tests)
- Must preserve existing wiki-link/transclusion examples in DEFAULT_MARKDOWN
- Follow 80/20 principle - focus on common diagram types and scenarios

### Assumptions
- Visual verification via Playwright MCP screenshots is the primary validation method
- Performance testing is observational (no precise benchmarks required)
- "Polish" means verifying existing implementation works correctly, not adding new features

---

## Implementation Phases

### Phase 1: Update DEFAULT_MARKDOWN with Mermaid Examples

**Goal**: Add comprehensive mermaid diagram examples to the dev bootstrap for visual testing.

**Files to Modify**:
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-1/src/dev/DevBootstrapApp.tsx`

**Key Steps**:

1. Add a new "Mermaid Diagrams" section to `DEFAULT_MARKDOWN` BEFORE the wiki-link examples
2. Include examples for all required diagram types:
   - Flowchart (graph TD and graph LR)
   - Sequence diagram
   - Class diagram
   - State diagram
   - Gantt chart
   - Pie chart
3. Include edge case examples:
   - Empty mermaid block
   - Invalid syntax (error display test)
4. Keep examples concise but representative (3-5 nodes per diagram)

**Content to Add** (insert at line ~8, after `const DEFAULT_MARKDOWN`):

```markdown
## Mermaid Diagrams

### Flowchart (Top-Down)

\`\`\`mermaid
graph TD
    A[Start] --> B{Is it working?}
    B -->|Yes| C[Great!]
    B -->|No| D[Debug]
    D --> B
\`\`\`

### Flowchart (Left-Right)

\`\`\`mermaid
graph LR
    Input --> Process --> Output
\`\`\`

### Sequence Diagram

\`\`\`mermaid
sequenceDiagram
    participant A as Alice
    participant B as Bob
    A->>B: Hello Bob!
    B-->>A: Hi Alice!
    A->>B: How are you?
    B-->>A: Great, thanks!
\`\`\`

### Class Diagram

\`\`\`mermaid
classDiagram
    Animal <|-- Duck
    Animal <|-- Fish
    Animal: +int age
    Animal: +String gender
    Animal: +isMammal()
    Duck: +String beakColor
    Duck: +swim()
\`\`\`

### State Diagram

\`\`\`mermaid
stateDiagram-v2
    [*] --> Still
    Still --> Moving : start
    Moving --> Still : stop
    Moving --> Crash : collision
    Crash --> [*]
\`\`\`

### Gantt Chart

\`\`\`mermaid
gantt
    title Project Timeline
    dateFormat  YYYY-MM-DD
    section Planning
    Research       :a1, 2024-01-01, 7d
    Design         :a2, after a1, 5d
    section Development
    Implementation :a3, after a2, 14d
    Testing        :a4, after a3, 7d
\`\`\`

### Pie Chart

\`\`\`mermaid
pie title Code Distribution
    "JavaScript" : 45
    "TypeScript" : 35
    "CSS" : 15
    "Other" : 5
\`\`\`

### Error Case (Invalid Syntax)

\`\`\`mermaid
this is invalid mermaid syntax
that should show an error message
\`\`\`

### Empty Block (Edge Case)

\`\`\`mermaid

\`\`\`

```

**Dependencies**: None

**Verification**:
- `npm run dev` starts without errors
- DevBootstrapApp displays new mermaid section
- All diagram examples render or show appropriate errors

---

### Phase 2: Visual Testing with Playwright MCP

**Goal**: Systematically verify all diagram types render correctly using Playwright screenshots.

**Testing Protocol**:

1. **Start Development Server**
   ```bash
   npm run dev
   ```

2. **Navigate to DevBootstrapApp**
   - URL: `http://localhost:5173` (or configured port)

3. **Capture Screenshots for Each Section**

   Use Playwright MCP to capture and verify:

   | Test | What to Verify |
   |------|----------------|
   | Full Page | All diagrams visible, no layout breaks |
   | Flowchart TD | Nodes connected, arrows visible, decision diamond shape |
   | Flowchart LR | Horizontal layout, flow direction correct |
   | Sequence Diagram | Participant boxes, message arrows, activation bars (if any) |
   | Class Diagram | Class boxes, inheritance arrows, method signatures visible |
   | State Diagram | States as circles/boxes, transitions with labels |
   | Gantt Chart | Timeline axis, task bars, section headers |
   | Pie Chart | Slices with labels, legend, percentages |
   | Error State | Error icon visible, message readable, red border |
   | Empty Block | Shows "Empty diagram code" error gracefully |
   | Code Edit Mode | Textarea visible, preview pane shows diagram |

4. **Screenshot Naming Convention**
   - `mermaid-06-flowchart-td.png`
   - `mermaid-06-sequence-diagram.png`
   - `mermaid-06-error-state.png`
   - etc.

**Dependencies**: Phase 1 (content added to DevBootstrapApp)

**Verification Checklist**:
- [ ] All 6 diagram types render as SVG (not placeholder text)
- [ ] Error states show error message with warning icon
- [ ] Toggle buttons visible (edit pencil icon)
- [ ] Diagrams use dark theme (matches Nord aesthetic)

---

### Phase 3: Test Toggle and Code Edit Mode

**Goal**: Verify the code editing functionality works correctly.

**Testing Protocol**:

1. **Toggle to Code Mode**
   - Click the toggle button (pencil icon) on any diagram
   - Screenshot: Shows textarea on left, preview on right

2. **Edit Code**
   - Modify the mermaid code in textarea
   - Verify debounced preview updates (300ms)

3. **Exit Code Mode**
   - Test blur (click outside)
   - Test Escape key
   - Test Enter key (without Shift)
   - All should save and return to diagram view

4. **Verify Changes Persist**
   - After exiting code mode, diagram should reflect edits
   - Check VSCode emulator (left panel) shows updated markdown

**Dependencies**: Phase 2

**Verification Checklist**:
- [ ] Toggle button switches view modes
- [ ] Textarea shows current mermaid code
- [ ] Preview updates while editing (debounced)
- [ ] Blur/Escape/Enter all save and exit
- [ ] Changes propagate to markdown output

---

### Phase 4: Edge Case Testing

**Goal**: Verify graceful handling of edge cases.

**Test Cases**:

| Edge Case | Expected Behavior |
|-----------|-------------------|
| Empty mermaid block | Shows error: "Empty diagram code" |
| Whitespace-only block | Shows error: "Empty diagram code" |
| Invalid syntax | Shows error with mermaid's error message |
| Unknown diagram type | Shows mermaid's "Unknown diagram type" error |
| Very long diagram | Renders with scroll if needed |
| Wide diagram | Respects `max-width: 100%` constraint |
| Multiple diagrams (8+) | All render without lag |

**Specific Tests**:

1. **Test whitespace-only block**: Temporarily replace empty block with `   \n   `
2. **Test wide diagram**: Create a flowchart with 10+ horizontal nodes
3. **Test performance**: Observe if 8+ diagrams cause any visible lag on initial load

**Dependencies**: Phases 1-3

**Verification Checklist**:
- [ ] Empty blocks show appropriate error
- [ ] Invalid syntax shows helpful error message
- [ ] Large diagrams don't break layout
- [ ] 8+ diagrams render without noticeable delay

---

### Phase 5: Theme Consistency Check

**Goal**: Verify mermaid diagrams match the Nord theme aesthetic.

**Items to Verify**:

| Element | Expected Styling |
|---------|------------------|
| Container border | `#4c566a` (transclusion-border) |
| Container background | Nord dark background |
| Toggle button | Matches header background |
| Error icon/text | Uses `--thorg-editor-error-color` |
| Diagram SVG | Dark theme (dark background, light text/lines) |
| Code textarea | Matches editor background |

**Visual Comparison**:
- Compare mermaid container styling to existing transclusion blocks
- Both should use similar visual language (border, background, spacing)

**Dependencies**: Phases 1-4

**Verification Checklist**:
- [ ] Container styling matches transclusion blocks
- [ ] Toggle button fits editor aesthetic (not jarring)
- [ ] Error state uses consistent error colors
- [ ] Diagram SVG uses dark theme colors

---

### Phase 6: Documentation and Final Report

**Goal**: Document test results and any issues found.

**Deliverables**:

1. **Test Results Summary** (in PLANNER__PUBLIC.md)
   - List of all diagram types tested with pass/fail
   - Any issues discovered
   - Recommended fixes (if any)

2. **Screenshots Archive** (in .playwright-mcp/)
   - Save key screenshots for future reference

3. **Known Limitations** (if any discovered)
   - Document in task completion notes

**Dependencies**: Phases 1-5

---

## Technical Considerations

### CSS Selector Reference for Testing

```css
/* Diagram container */
.mermaidDiagram

/* State classes */
.mermaidDiagram.diagram  /* diagram view mode */
.mermaidDiagram.code     /* code edit mode */
.mermaidDiagram.loading
.mermaidDiagram.rendered
.mermaidDiagram.error

/* Sub-components */
.mermaidDiagramToggle    /* toggle button */
.mermaidDiagramContent   /* main content area */
.mermaidDiagramSvg       /* SVG container */
.mermaidDiagramError     /* error display */
.mermaidDiagramCodeEditor /* code mode container */
.mermaidDiagramTextarea  /* code textarea */
.mermaidDiagramCodePreview /* preview in code mode */
```

### Performance Expectations

- Initial render: Diagrams should appear within 1-2 seconds
- Code mode preview: Debounced at 300ms, should update smoothly
- 8+ diagrams: No visible lag during scroll or interaction

### Mermaid Theme Configuration

Current configuration in `mermaidRenderer.ts`:
```typescript
mermaid.initialize({
  startOnLoad: false,
  securityLevel: 'strict',
  theme: 'dark',  // Matches Nord aesthetic
});
```

If diagram colors don't match Nord well, this is a known limitation (mermaid's dark theme is not Nord-specific). Future enhancement could use mermaid's themeVariables for closer Nord matching.

---

## Testing Strategy Summary

| Test Type | Method | Tools |
|-----------|--------|-------|
| Visual Rendering | Manual + Screenshots | Playwright MCP |
| Interaction (Toggle) | Manual Testing | Browser DevTools |
| Edge Cases | Manual Testing | DevBootstrapApp |
| Theme Consistency | Visual Comparison | Screenshots |
| Performance | Observational | Browser DevTools Performance tab |

---

## Acceptance Criteria Summary

### Must Pass (P0)
- [ ] All 6 diagram types render correctly
- [ ] Error states display helpful messages
- [ ] Toggle between diagram/code mode works
- [ ] Code edits persist correctly

### Should Pass (P1)
- [ ] Styling matches Nord theme
- [ ] Edge cases handled gracefully
- [ ] No visual regressions in wiki-link/transclusion

### Nice to Have (P2)
- [ ] Performance metrics documented
- [ ] All screenshots archived

---

## Files Summary

| File | Action |
|------|--------|
| `src/dev/DevBootstrapApp.tsx` | MODIFY - Add mermaid examples to DEFAULT_MARKDOWN |
| `.playwright-mcp/*.png` | CREATE - Screenshot archives |
| `.ai_out/.../PLANNER__PUBLIC.md` | CREATE - Test results summary |

---

## Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Mermaid rendering fails for some diagram types | Low | Medium | Test each type individually, document any failures |
| Performance issues with many diagrams | Low | Low | Test with 8+ diagrams, document if issues found |
| Nord theme mismatch | Medium | Low | Document as known limitation if mermaid dark theme differs |
| DevBootstrapApp layout issues with new content | Low | Medium | Test scrolling, verify existing features unaffected |

---

## Open Questions / Decisions

None - this is a testing/validation task with clear acceptance criteria from the task spec.

---

## Implementation Notes for Executor

1. **Start with Phase 1** - The code change is minimal and well-defined
2. **Use Playwright MCP systematically** - Navigate to each section, take screenshots
3. **Document as you go** - Note any issues immediately
4. **Fix minor issues inline** - If CSS tweaks are needed for spacing/alignment, they're in scope
5. **Major issues require escalation** - If a diagram type completely fails, document and note for separate fix

This is a validation task, not a feature task. The goal is to confirm the implementation works, not to add new functionality.
