/**
 * Integration tests for HTML elements plugin.
 *
 * These tests verify that HTML elements render correctly in the editor.
 * Full round-trip testing is done via Playwright (see manual verification).
 *
 * Note: Testing serialization with fireEvent is unreliable for ProseMirror editors.
 * Playwright tests in the browser provide more reliable round-trip verification.
 */

import { describe, it, expect } from 'vitest';
import { waitFor } from '@testing-library/react';
import { renderEditorAndWaitForReady } from '../../../test/fixtures/renderEditorHelper';

describe('HTML Elements Integration - Rendering', () => {
  describe('GIVEN inline <br> tags in markdown', () => {
    it('WHEN editor renders THEN <br> elements appear in DOM', async () => {
      const inputMarkdown = 'Line1<br>Line2<br>Line3';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const brElements = container.querySelectorAll('br[data-type="hardbreak"]');
        expect(brElements.length).toBe(2);
      });
    });

    it('WHEN single <br> in text THEN br element appears', async () => {
      const inputMarkdown = 'before<br>after';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const brElements = container.querySelectorAll('br[data-type="hardbreak"]');
        expect(brElements.length).toBe(1);
      });
    });
  });

  describe('GIVEN <img> with dimensions', () => {
    it('WHEN editor renders THEN img has width/height attributes', async () => {
      // Note: Image needs surrounding text content to parse correctly
      const inputMarkdown = 'Photo: <img src="photo.jpg" width="300" height="200">';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const img = container.querySelector('img[src="photo.jpg"]');
        expect(img).toBeInTheDocument();
        expect(img).toHaveAttribute('width', '300');
        expect(img).toHaveAttribute('height', '200');
      });
    });

    it('WHEN img has only width THEN width is preserved', async () => {
      // Note: Image needs surrounding text content to parse correctly
      const inputMarkdown = 'Image: <img src="test.jpg" width="500">';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const img = container.querySelector('img[src="test.jpg"]');
        expect(img).toBeInTheDocument();
        expect(img).toHaveAttribute('width', '500');
      });
    });
  });

  describe('GIVEN mixed HTML elements', () => {
    it('WHEN <img> and <br> are combined THEN both render correctly', async () => {
      const inputMarkdown = '<img src="photo.jpg" width="300"> caption<br>description';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const img = container.querySelector('img[src="photo.jpg"]');
        const br = container.querySelector('br[data-type="hardbreak"]');
        expect(img).toBeInTheDocument();
        expect(img).toHaveAttribute('width', '300');
        expect(br).toBeInTheDocument();
      });
    });
  });

  describe('GIVEN standard markdown image', () => {
    it('WHEN markdown image has no dimensions THEN renders as img', async () => {
      const inputMarkdown = '![Alt text](image.png)';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const img = container.querySelector('img[src="image.png"]');
        expect(img).toBeInTheDocument();
        expect(img).toHaveAttribute('alt', 'Alt text');
        // Standard markdown image should not have width attribute
        expect(img).not.toHaveAttribute('width');
      });
    });
  });

  // Phase 2: Mark Elements
  describe('GIVEN <mark> element', () => {
    it('WHEN editor renders THEN mark element appears in DOM', async () => {
      const inputMarkdown = 'This is <mark>highlighted</mark> text.';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const markElement = container.querySelector('mark');
        expect(markElement).toBeInTheDocument();
        expect(markElement?.textContent).toBe('highlighted');
      });
    });
  });

  describe('GIVEN <ins> element', () => {
    it('WHEN editor renders THEN ins element appears in DOM', async () => {
      const inputMarkdown = 'This is <ins>inserted</ins> text.';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const insElement = container.querySelector('ins');
        expect(insElement).toBeInTheDocument();
        expect(insElement?.textContent).toBe('inserted');
      });
    });
  });

  describe('GIVEN <u> element', () => {
    it('WHEN editor renders THEN underline renders as ins element', async () => {
      const inputMarkdown = 'This is <u>underlined</u> text.';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        // <u> is rendered as <ins> in the DOM
        const insElement = container.querySelector('ins');
        expect(insElement).toBeInTheDocument();
        expect(insElement?.textContent).toBe('underlined');
      });
    });
  });

  describe('GIVEN <kbd> element', () => {
    it('WHEN editor renders THEN kbd element appears in DOM', async () => {
      const inputMarkdown = 'Press <kbd>Ctrl</kbd>+<kbd>C</kbd> to copy.';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const kbdElements = container.querySelectorAll('kbd');
        expect(kbdElements.length).toBe(2);
        expect(kbdElements[0]?.textContent).toBe('Ctrl');
        expect(kbdElements[1]?.textContent).toBe('C');
      });
    });
  });

  describe('GIVEN nested marks', () => {
    it('WHEN <mark><ins>text</ins></mark> renders THEN both elements appear nested', async () => {
      const inputMarkdown = 'This is <mark><ins>both styles</ins></mark> text.';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const markElement = container.querySelector('mark');
        const insElement = container.querySelector('ins');
        expect(markElement).toBeInTheDocument();
        expect(insElement).toBeInTheDocument();
        // Both should contain the text
        expect(markElement?.textContent).toBe('both styles');
        expect(insElement?.textContent).toBe('both styles');
      });
    });
  });

  describe('GIVEN markdown formatting preserved', () => {
    it('WHEN bold and italic are used THEN they still render correctly', async () => {
      const inputMarkdown = '**bold** and *italic* text';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const strongElement = container.querySelector('strong');
        const emElement = container.querySelector('em');
        expect(strongElement).toBeInTheDocument();
        expect(emElement).toBeInTheDocument();
        expect(strongElement?.textContent).toBe('bold');
        expect(emElement?.textContent).toBe('italic');
      });
    });
  });

  // Phase 3: Subscript and Superscript
  describe('GIVEN <sub> element', () => {
    it('WHEN editor renders THEN sub element appears in DOM', async () => {
      const inputMarkdown = 'H<sub>2</sub>O is water.';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const subElement = container.querySelector('sub');
        expect(subElement).toBeInTheDocument();
        expect(subElement?.textContent).toBe('2');
      });
    });
  });

  describe('GIVEN <sup> element', () => {
    it('WHEN editor renders THEN sup element appears in DOM', async () => {
      const inputMarkdown = '10<sup>3</sup> equals 1000.';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const supElement = container.querySelector('sup');
        expect(supElement).toBeInTheDocument();
        expect(supElement?.textContent).toBe('3');
      });
    });
  });

  describe('GIVEN sub/sup with other marks', () => {
    it('WHEN <sub> and <strong> are combined THEN both render correctly', async () => {
      // Note: Markdown parsing order means strong wraps sub in DOM output
      const inputMarkdown = 'H<sub>**2**</sub>O is water.';
      const { renderResult: { container } } = await renderEditorAndWaitForReady(inputMarkdown);

      await waitFor(() => {
        const subElement = container.querySelector('sub');
        const strongElement = container.querySelector('strong');
        expect(subElement).toBeInTheDocument();
        expect(strongElement).toBeInTheDocument();
        // Both marks apply to the "2" text
        expect(subElement?.textContent).toBe('2');
        expect(strongElement?.textContent).toBe('2');
      });
    });
  });
});
