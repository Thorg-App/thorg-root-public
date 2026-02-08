import { useState, useCallback, useMemo } from 'react';
import type { NoteFrontmatter } from '@thorg/core-data-only';
import { useApplyThemeVariables, PreSetThemes } from 'thorg_thorg-react-primitives';
import { ThorgMarkdownEditor, type UserEdit } from '../../external/ThorgMarkdownEditor';
import { DevVSCEditorEmulator } from './DevVSCEditorEmulator';
import { DevWikiResolver, DEV_NOTES, DEV_CURRENT_NOTE_ID, findNoteById } from './DevWikiResolver';
import type { WikiLinkTarget } from '@thorg/core-data-only';
import './DevBootstrapApp.css';

const DEFAULT_MARKDOWN = `# Wiki Link Test Document

## Table

| Heading 1 | Heading 2 |
| --- | --- |
| line-1 | wiki-link: [[welcome]] and another link: [[getting-started]].  |
| ![[welcome]]  | and something else with \`code here\` |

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

## Multi-Vault Wiki Links

This link resolves to notes in multiple vaults: [[shared-concept]]

## Multi-Vault Transclusion

![[shared-concept]]

## Multi-Vault with Loop (one tab loops, one doesn't)

![[multi-with-loop]]

## Quick Links

- [[html-elements-test]] - Test HTML elements (images, breaks, marks, sub/sup)
- [[welcome]] - Welcome note
- [[getting-started]] - Getting started guide

## Basic Links

Here's a link to [[welcome]] and another to [[getting-started]].

This link [[does-not-exist]] should show as broken.

## Aliased Links

Check out [[features|the features page]] for more info.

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
`;

/**
 * Props for DevBootstrapApp.
 */
export interface DevBootstrapAppProps {
  /**
   * Initial markdown content.
   * Defaults to DEFAULT_MARKDOWN if not provided.
   * Used by E2E tests to load focused content via URL query params.
   */
  initialMarkdown?: string;
}

/**
 * Development testing app for bidirectional sync between
 * an emulated VSCode editor and the ThorgMarkdownEditor.
 *
 * Implements focus-based sync guards to demonstrate the production VSCode
 * integration pattern (based on `_panel.active` pattern from reference).
 * Note: ThorgMarkdownEditor already has internal loop prevention via
 * isProgrammaticUpdate - these guards demonstrate the external pattern.
 */
export function DevBootstrapApp({ initialMarkdown }: DevBootstrapAppProps) {
  const [markdown, setMarkdown] = useState(initialMarkdown ?? DEFAULT_MARKDOWN);
  const [isVscodeActive, setIsVscodeActive] = useState(false);
  const [currentFrontmatter, setCurrentFrontmatter] = useState<NoteFrontmatter>({
    id: DEV_CURRENT_NOTE_ID,
    title: 'Dev Document',
  });

  // Apply all theme CSS variables (replaces the old editor-only useEditorThemeVariables)
  useApplyThemeVariables(PreSetThemes.Craft);

  // Memoized resolver instance (stable reference)
  const devWikiResolver = useMemo(() => new DevWikiResolver(), []);

  // Handle edits from VSCode emulator (left side)
  // Guard: Only sync when VSCode is focused
  const handleVSCChange = useCallback((newMarkdown: string) => {
    if (!isVscodeActive) return;
    setMarkdown(newMarkdown);
  }, [isVscodeActive]);

  // Handle edits from ThorgMarkdownEditor (right side)
  // Guard: Only sync when VSCode is NOT focused (i.e., WYSIWYG is active)
  const handleWysiwygEdit = useCallback((edit: UserEdit) => {
    if (isVscodeActive) return;
    setMarkdown(edit.outMarkdown);
  }, [isVscodeActive]);

  // Wiki link click handler - logs navigation and updates state.
  // When selectedNoteId is present (user picked from multi-note dropdown), navigate by ID.
  // Otherwise fall back to the first note matching the target.
  const handleWikiLinkClick = useCallback((wikiLinkTarget: WikiLinkTarget) => {
    const { target, selectedNoteId } = wikiLinkTarget;

    const note = selectedNoteId
      ? findNoteById(selectedNoteId)
      : DEV_NOTES[target]?.[0];

    if (!note) {
      console.log(`Wiki link clicked: [[${target}]] - note does not exist`);
      alert(`Note "${target}" does not exist. In production, this would offer to create it.`);
      return;
    }

    console.log(`Navigating to: [[${target}]] -> ${note.title} (vault: ${note.vaultName})`);
    setCurrentFrontmatter({ id: note.id, title: note.title });
    setMarkdown(note.content);
  }, []);

  return (
    <div className="dev-bootstrap-app">
      <header className="dev-bootstrap-app__header">
        <h1>Dev Bootstrap App - Bidirectional Sync Test</h1>
        <div className="dev-bootstrap-app__note-indicator">
          Current Note: {currentFrontmatter.title ?? 'Untitled'}
        </div>
      </header>

      <main className="dev-bootstrap-app__content">
        <section
          className={`dev-bootstrap-app__panel dev-bootstrap-app__panel--left${isVscodeActive ? ' dev-bootstrap-app__panel--active' : ''}`}
          onFocus={() => setIsVscodeActive(true)}
        >
          <DevVSCEditorEmulator
            markdown={markdown}
            onMarkdownChange={handleVSCChange}
          />
        </section>

        <section
          className={`dev-bootstrap-app__panel dev-bootstrap-app__panel--right${!isVscodeActive ? ' dev-bootstrap-app__panel--active' : ''}`}
          onFocus={() => setIsVscodeActive(false)}
        >
          <div className="dev-bootstrap-app__wysiwyg-header">
            <span className="dev-bootstrap-app__wysiwyg-title">ThorgMarkdownEditor (WYSIWYG)</span>
          </div>
          <div className="dev-bootstrap-app__wysiwyg-container">
            <ThorgMarkdownEditor
              inMarkdown={markdown}
              inFrontmatter={currentFrontmatter}
              onUserEdit={handleWysiwygEdit}
              wikiLinkResolver={devWikiResolver}
              onWikiLinkClick={handleWikiLinkClick}
            />
          </div>
        </section>
      </main>
    </div>
  );
}
