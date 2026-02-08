/**
 * Tests for extended image node schema.
 *
 * Tests the parseMarkdown and toMarkdown handlers in isolation.
 *
 * @vitest-environment node
 */

import { describe, it, expect, vi, type Mock } from 'vitest';
import type { ExtendedImageMdastNode } from './remarkHtmlImg';

// Test the toMarkdown serialization logic in isolation
// We extract the logic to test it without needing full Milkdown setup

interface MockState {
  addNode: Mock;
}

interface MockAttrs {
  src: string;
  alt: string;
  title: string;
  width: number | null;
  height: number | null;
}

/**
 * Simulates the toMarkdown runner logic.
 */
function toMarkdownRunner(state: MockState, attrs: MockAttrs): void {
  const { src, alt, title, width, height } = attrs;

  if (width !== null || height !== null) {
    // Build HTML img tag
    let html = `<img src="${escapeHtmlAttr(src)}"`;
    html += ` alt="${escapeHtmlAttr(alt)}"`;
    if (title) {
      html += ` title="${escapeHtmlAttr(title)}"`;
    }
    if (width !== null) {
      html += ` width="${width}"`;
    }
    if (height !== null) {
      html += ` height="${height}"`;
    }
    html += ' />';

    state.addNode('html', undefined, undefined, { value: html });
  } else {
    state.addNode('image', undefined, undefined, {
      url: src,
      alt,
      title: title || null,
    });
  }
}

function escapeHtmlAttr(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/"/g, '&quot;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

/**
 * Simulates the parseMarkdown runner logic.
 */
function parseMarkdownRunner(mdastNode: ExtendedImageMdastNode): MockAttrs {
  return {
    src: mdastNode.url ?? '',
    alt: mdastNode.alt ?? '',
    title: mdastNode.title ?? '',
    width: mdastNode.width ?? null,
    height: mdastNode.height ?? null,
  };
}

describe('extendedImageSchema', () => {
  describe('parseMarkdown', () => {
    describe('GIVEN standard markdown image MDAST node', () => {
      it('WHEN node has basic properties THEN maps to PM attrs', () => {
        const mdastNode: ExtendedImageMdastNode = {
          type: 'image',
          url: 'photo.jpg',
          alt: 'A photo',
          title: 'My photo',
        };

        const attrs = parseMarkdownRunner(mdastNode);

        expect(attrs.src).toBe('photo.jpg');
        expect(attrs.alt).toBe('A photo');
        expect(attrs.title).toBe('My photo');
        expect(attrs.width).toBeNull();
        expect(attrs.height).toBeNull();
      });
    });

    describe('GIVEN HTML image with dimensions', () => {
      it('WHEN node has width and height THEN preserves dimensions', () => {
        const mdastNode: ExtendedImageMdastNode = {
          type: 'image',
          url: 'photo.jpg',
          alt: 'A photo',
          title: null,
          width: 300,
          height: 200,
        };

        const attrs = parseMarkdownRunner(mdastNode);

        expect(attrs.width).toBe(300);
        expect(attrs.height).toBe(200);
      });

      it('WHEN node has only width THEN height is null', () => {
        const mdastNode: ExtendedImageMdastNode = {
          type: 'image',
          url: 'photo.jpg',
          alt: '',
          title: null,
          width: 300,
        };

        const attrs = parseMarkdownRunner(mdastNode);

        expect(attrs.width).toBe(300);
        expect(attrs.height).toBeNull();
      });
    });
  });

  describe('toMarkdown', () => {
    describe('GIVEN image without dimensions', () => {
      it('WHEN serializing THEN outputs standard markdown image MDAST', () => {
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          src: 'photo.jpg',
          alt: 'Alt text',
          title: 'Title',
          width: null,
          height: null,
        };

        toMarkdownRunner(state, attrs);

        expect(state.addNode).toHaveBeenCalledWith('image', undefined, undefined, {
          url: 'photo.jpg',
          alt: 'Alt text',
          title: 'Title',
        });
      });

      it('WHEN title is empty THEN title is null in output', () => {
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          src: 'photo.jpg',
          alt: 'Alt text',
          title: '',
          width: null,
          height: null,
        };

        toMarkdownRunner(state, attrs);

        expect(state.addNode).toHaveBeenCalledWith('image', undefined, undefined, {
          url: 'photo.jpg',
          alt: 'Alt text',
          title: null,
        });
      });
    });

    describe('GIVEN image with dimensions', () => {
      it('WHEN width is set THEN outputs HTML img tag', () => {
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          src: 'photo.jpg',
          alt: 'Alt text',
          title: '',
          width: 300,
          height: null,
        };

        toMarkdownRunner(state, attrs);

        expect(state.addNode).toHaveBeenCalledWith('html', undefined, undefined, {
          value: '<img src="photo.jpg" alt="Alt text" width="300" />',
        });
      });

      it('WHEN height is set THEN outputs HTML img tag', () => {
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          src: 'photo.jpg',
          alt: '',
          title: '',
          width: null,
          height: 200,
        };

        toMarkdownRunner(state, attrs);

        expect(state.addNode).toHaveBeenCalledWith('html', undefined, undefined, {
          value: '<img src="photo.jpg" alt="" height="200" />',
        });
      });

      it('WHEN both dimensions set THEN outputs both in HTML', () => {
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          src: 'photo.jpg',
          alt: 'A photo',
          title: 'My photo',
          width: 300,
          height: 200,
        };

        toMarkdownRunner(state, attrs);

        expect(state.addNode).toHaveBeenCalledWith('html', undefined, undefined, {
          value: '<img src="photo.jpg" alt="A photo" title="My photo" width="300" height="200" />',
        });
      });
    });

    describe('GIVEN special characters in attributes', () => {
      it('WHEN src contains query params THEN escapes properly', () => {
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          src: 'photo.jpg?v=1&size=large',
          alt: '',
          title: '',
          width: 300,
          height: null,
        };

        toMarkdownRunner(state, attrs);

        const call = state.addNode.mock.calls[0];
        expect(call[3].value).toContain('photo.jpg?v=1&amp;size=large');
      });

      it('WHEN alt contains quotes THEN escapes them', () => {
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          src: 'photo.jpg',
          alt: 'A "quoted" photo',
          title: '',
          width: 300,
          height: null,
        };

        toMarkdownRunner(state, attrs);

        const call = state.addNode.mock.calls[0];
        expect(call[3].value).toContain('alt="A &quot;quoted&quot; photo"');
      });

      it('WHEN title contains HTML chars THEN escapes them', () => {
        const state: MockState = { addNode: vi.fn() };
        const attrs: MockAttrs = {
          src: 'photo.jpg',
          alt: '',
          title: '<script>alert(1)</script>',
          width: 300,
          height: null,
        };

        toMarkdownRunner(state, attrs);

        const call = state.addNode.mock.calls[0];
        expect(call[3].value).toContain('title="&lt;script&gt;alert(1)&lt;/script&gt;"');
      });
    });
  });
});
