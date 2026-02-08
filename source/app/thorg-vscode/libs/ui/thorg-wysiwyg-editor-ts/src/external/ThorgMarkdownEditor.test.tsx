import { screen, waitFor } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import { ThorgMarkdownEditor } from './ThorgMarkdownEditor.tsx';
import { TEST_FRONTMATTER } from '../test/fixtures/testFrontmatter';
import { NO_OP_WIKI_LINK_RESOLVER } from '../test/fixtures/mockWikiLinkResolver';
import { renderEditorAndWaitForReady } from '../test/fixtures/renderEditorHelper';

const TEST_CONTENT = `# Welcome to Milkdown

Start typing...
`;

// -- Tests --

describe('ThorgMarkdownEditor', () => {
  describe('GIVEN inMarkdown and onUserEdit props', () => {
    it('WHEN rendered THEN displays the editor with provided content', async () => {
      await renderEditorAndWaitForReady(TEST_CONTENT);

      expect(screen.getByText('Welcome to Milkdown')).toBeInTheDocument();
    });
  });

  describe('GIVEN custom inMarkdown', () => {
    it('WHEN rendered THEN displays the custom content', async () => {
      const customContent = `# Custom Title

Custom paragraph.
`;
      await renderEditorAndWaitForReady(customContent);

      expect(screen.getByText('Custom Title')).toBeInTheDocument();
      expect(screen.getByText('Custom paragraph.')).toBeInTheDocument();
    });
  });

  describe('GIVEN editor rendered with initial content', () => {
    const INITIAL_CONTENT = `# Hello

World.
`;

    it('WHEN inMarkdown changes to semantically-equivalent content (trailing whitespace) THEN onUserEdit is NOT called', async () => {
      const { onUserEdit, renderResult: { rerender } } = await renderEditorAndWaitForReady(INITIAL_CONTENT);

      // Trailing spaces produce a structurally identical ProseMirror document
      const equivalentContent = '# Hello\n\nWorld. \n';
      rerender(
        <ThorgMarkdownEditor
          inMarkdown={equivalentContent}
          inFrontmatter={TEST_FRONTMATTER}
          wikiLinkResolver={NO_OP_WIKI_LINK_RESOLVER}
          onUserEdit={onUserEdit}
        />
      );

      // Wait for any potential async effects to settle
      await waitFor(
        () => {
          expect(screen.getByText('World.')).toBeInTheDocument();
        },
        { timeout: 1000 }
      );

      expect(onUserEdit).not.toHaveBeenCalled();
    });

    it('WHEN inMarkdown changes to genuinely different content THEN the editor updates', async () => {
      const { onUserEdit, renderResult: { rerender } } = await renderEditorAndWaitForReady(INITIAL_CONTENT);

      const differentContent = `# Hello

Changed content.
`;
      rerender(
        <ThorgMarkdownEditor
          inMarkdown={differentContent}
          inFrontmatter={TEST_FRONTMATTER}
          wikiLinkResolver={NO_OP_WIKI_LINK_RESOLVER}
          onUserEdit={onUserEdit}
        />
      );

      await waitFor(
        () => {
          expect(screen.getByText('Changed content.')).toBeInTheDocument();
        },
        { timeout: 3000 }
      );

      // onUserEdit should NOT be called because this is a programmatic update (via inMarkdown prop)
      expect(onUserEdit).not.toHaveBeenCalled();
    });
  });
});
