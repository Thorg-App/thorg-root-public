import { waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, beforeEach } from 'vitest';
import { MERMAID_ENTER_EDIT_EVENT } from '../../internal/plugins/mermaid/mermaidNavigationPlugin';
import { renderEditorAndWaitForReady } from '../fixtures/renderEditorHelper';

/**
 * Integration tests for Mermaid diagram navigation.
 *
 * Tests verify that the mermaid navigation plugin is wired up correctly and that
 * the custom DOM event mechanism works for opening the mermaid edit area via
 * keyboard navigation.
 *
 * Note: Full keyboard interaction testing (ArrowDown triggering ProseMirror plugin)
 * requires Playwright because ProseMirror handles keyboard events differently from
 * simulated events in jsdom. These tests focus on verifiable DOM-level behavior.
 */

const MERMAID_ABOVE_MARKDOWN = `# Title

Some text above.

\`\`\`mermaid
graph TD
    A[Start] --> B[End]
\`\`\`

Some text below.
`;

/**
 * Waits for the mermaid diagram to fully render (after editor is ready).
 */
async function waitForMermaidDiagram(): Promise<HTMLElement> {
  let mermaidElement: HTMLElement | null = null;
  await waitFor(
    () => {
      mermaidElement = document.querySelector('.mermaidDiagram') as HTMLElement;
      expect(mermaidElement).toBeInTheDocument();
    },
    { timeout: 3000 }
  );

  return mermaidElement!;
}

/**
 * Dispatches the mermaid enter-edit custom event on the given element.
 */
function dispatchEnterEditEvent(
  element: HTMLElement,
  cursorPlacement: 'start' | 'end'
): void {
  const event = new CustomEvent(MERMAID_ENTER_EDIT_EVENT, {
    bubbles: false,
    detail: { cursorPlacement },
  });
  element.dispatchEvent(event);
}

describe('Mermaid Diagram Navigation', () => {
  describe('GIVEN markdown with a mermaid diagram', () => {
    let mermaidElement: HTMLElement;

    beforeEach(async () => {
      await renderEditorAndWaitForReady(MERMAID_ABOVE_MARKDOWN);
      mermaidElement = await waitForMermaidDiagram();
    });

    it('WHEN rendered THEN mermaid diagram is present in diagram mode', () => {
      expect(mermaidElement).toHaveClass('diagram');
    });

    it('WHEN mermaid-enter-edit event dispatched with end placement THEN edit area opens', async () => {
      dispatchEnterEditEvent(mermaidElement, 'end');

      await waitFor(
        () => {
          const textarea = document.querySelector('.mermaidDiagramTextarea');
          expect(textarea).toBeInTheDocument();
        },
        { timeout: 3000 }
      );
    });

    it('WHEN mermaid-enter-edit event dispatched with start placement THEN code editor appears', async () => {
      dispatchEnterEditEvent(mermaidElement, 'start');

      await waitFor(
        () => {
          const codeEditor = document.querySelector('.mermaidDiagramCodeEditor');
          expect(codeEditor).toBeInTheDocument();
        },
        { timeout: 3000 }
      );
    });

    it('WHEN toggle button clicked after entering edit mode THEN returns to diagram mode', async () => {
      dispatchEnterEditEvent(mermaidElement, 'end');

      // Wait for code mode
      await waitFor(
        () => {
          expect(document.querySelector('.mermaidDiagramTextarea')).toBeInTheDocument();
        },
        { timeout: 3000 }
      );

      // Click toggle button to return to diagram mode
      const user = userEvent.setup();
      const toggleButton = document.querySelector('.mermaidDiagramToggle')!;
      await user.click(toggleButton);

      // Should return to diagram mode
      await waitFor(
        () => {
          const mermaidEl = document.querySelector('.mermaidDiagram');
          expect(mermaidEl).toHaveClass('diagram');
        },
        { timeout: 3000 }
      );
    });
  });
});
