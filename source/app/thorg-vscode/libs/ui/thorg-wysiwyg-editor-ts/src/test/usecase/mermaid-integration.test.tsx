import { screen, waitFor } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import { renderEditorAndWaitForReady } from '../fixtures/renderEditorHelper';

/**
 * Integration tests for Mermaid diagram support in ThorgMarkdownEditor.
 *
 * Tests verify:
 * - Mermaid code blocks are parsed and rendered as diagram nodes
 * - Multiple diagrams render correctly
 * - Mixed content with other features (wiki-links, transclusion) renders correctly
 * - Non-mermaid code blocks are not converted to mermaid diagrams
 *
 * Note: Round-trip tests (editing and verifying markdown output) are limited in jsdom
 * because triggering proper ProseMirror transactions requires complex DOM manipulation.
 * Visual verification with Playwright is the primary method for confirming round-trip
 * behavior and editing functionality.
 */

const SIMPLE_MERMAID_MARKDOWN = `# Test Document

\`\`\`mermaid
graph TD
    A[Start] --> B[End]
\`\`\`

Some text after.
`;

const MULTI_DIAGRAM_MARKDOWN = `# Two Diagrams

\`\`\`mermaid
graph LR
    A --> B
\`\`\`

Middle paragraph.

\`\`\`mermaid
sequenceDiagram
    Alice->>Bob: Hello
\`\`\`

End.
`;

const MIXED_CONTENT_MARKDOWN = `# Mixed Content

Here is a [[wiki-link]] in text.

\`\`\`mermaid
graph TD
    X --> Y
\`\`\`

More text with ![[transclusion]].
`;

describe('Mermaid Diagram Integration', () => {
  describe('GIVEN markdown with mermaid code block', () => {
    it('WHEN rendered THEN mermaid diagram container appears', async () => {
      await renderEditorAndWaitForReady(SIMPLE_MERMAID_MARKDOWN);

      await waitFor(
        () => {
          const mermaidElement = document.querySelector('.mermaidDiagram');
          expect(mermaidElement).toBeInTheDocument();
        },
        { timeout: 3000 }
      );
    });

    it('WHEN rendered THEN diagram shows toggle button', async () => {
      await renderEditorAndWaitForReady(SIMPLE_MERMAID_MARKDOWN);

      await waitFor(
        () => {
          const toggleButton = document.querySelector('.mermaidDiagramToggle');
          expect(toggleButton).toBeInTheDocument();
        },
        { timeout: 3000 }
      );
    });
  });

  describe('GIVEN markdown with multiple mermaid diagrams', () => {
    it('WHEN rendered THEN all diagram containers appear', async () => {
      await renderEditorAndWaitForReady(MULTI_DIAGRAM_MARKDOWN);

      await waitFor(
        () => {
          const mermaidElements = document.querySelectorAll('.mermaidDiagram');
          expect(mermaidElements.length).toBe(2);
        },
        { timeout: 3000 }
      );
    });
  });

  describe('GIVEN markdown with mermaid and wiki-links', () => {
    it('WHEN rendered THEN both mermaid and wiki-link nodes appear', async () => {
      await renderEditorAndWaitForReady(MIXED_CONTENT_MARKDOWN);

      await waitFor(
        () => {
          const mermaidElement = document.querySelector('.mermaidDiagram');
          const wikiLinkElement = document.querySelector('.wikiLink');
          expect(mermaidElement).toBeInTheDocument();
          expect(wikiLinkElement).toBeInTheDocument();
        },
        { timeout: 3000 }
      );
    });

    it('WHEN rendered THEN transclusion node also appears', async () => {
      await renderEditorAndWaitForReady(MIXED_CONTENT_MARKDOWN);

      await waitFor(
        () => {
          const transclusionElement = document.querySelector('.standardTransclusion');
          expect(transclusionElement).toBeInTheDocument();
        },
        { timeout: 3000 }
      );
    });
  });

  describe('GIVEN markdown without mermaid', () => {
    it('WHEN rendered THEN no mermaid container appears', async () => {
      const plainMarkdown = '# Simple Header\n\nJust some text.';
      await renderEditorAndWaitForReady(plainMarkdown);

      const mermaidElement = document.querySelector('.mermaidDiagram');
      expect(mermaidElement).not.toBeInTheDocument();
    });
  });

  describe('GIVEN non-mermaid code block', () => {
    it('WHEN rendered THEN no mermaid diagram appears', async () => {
      const jsCodeMarkdown = '# Code Example\n\n```javascript\nconsole.log("hello");\n```\n';
      await renderEditorAndWaitForReady(jsCodeMarkdown);

      const mermaidElement = document.querySelector('.mermaidDiagram');
      expect(mermaidElement).not.toBeInTheDocument();
    });

    it('WHEN rendered THEN code block content is visible', async () => {
      const jsCodeMarkdown = '# Code Example\n\n```javascript\nconsole.log("hello");\n```\n';
      await renderEditorAndWaitForReady(jsCodeMarkdown);

      await waitFor(
        () => {
          expect(screen.getByText(/console\.log/)).toBeInTheDocument();
        },
        { timeout: 3000 }
      );
    });
  });
});
