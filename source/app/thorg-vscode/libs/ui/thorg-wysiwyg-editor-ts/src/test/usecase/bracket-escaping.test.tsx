import { screen, waitFor, fireEvent } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import { type UserEdit } from '../../external/ThorgMarkdownEditor';
import { renderEditorAndWaitForReady } from '../fixtures/renderEditorHelper';

/**
 * Integration tests for bracket escaping behavior in ThorgMarkdownEditor.
 *
 * The editor should NOT escape brackets in text nodes during markdown serialization.
 * This is important for:
 * - Wiki-links: [[page-name]]
 * - Empty link syntax: []()
 * - Other bracket patterns in plain text
 */
describe('Bracket Escaping in Markdown Serialization', () => {
  describe('GIVEN editor with content containing brackets', () => {
    describe('Wiki-link syntax [[...]]', () => {
      it('WHEN user types wiki-link THEN markdown output preserves double brackets', async () => {
        const userEdits: UserEdit[] = [];
        const handleUserEdit = vi.fn((edit: UserEdit) => {
          userEdits.push(edit);
        });

        await renderEditorAndWaitForReady('', { onUserEdit: handleUserEdit });

        const editor = screen.getByRole('textbox');

        // Type wiki-link content
        fireEvent.focus(editor);
        // ProseMirror requires input event for text entry
        editor.textContent = '[[my-wiki-link]]';
        fireEvent.input(editor, { target: { textContent: '[[my-wiki-link]]' } });

        // Wait for the editor to emit the markdown
        await waitFor(
          () => {
            expect(handleUserEdit).toHaveBeenCalled();
          },
          { timeout: 3000 }
        );

        // Verify the last emitted markdown does NOT have escaped brackets
        const lastEdit = userEdits[userEdits.length - 1];
        expect(lastEdit.outMarkdown).not.toContain('\\[');
        expect(lastEdit.outMarkdown).not.toContain('\\]');
      });
    });

    describe('Empty link syntax []()', () => {
      it('WHEN inMarkdown contains []() THEN editor preserves it without escaping', async () => {
        const userEdits: UserEdit[] = [];
        const handleUserEdit = vi.fn((edit: UserEdit) => {
          userEdits.push(edit);
        });

        // Start with markdown containing empty link pattern
        const inputMarkdown = 'text with []() pattern\n';
        await renderEditorAndWaitForReady(inputMarkdown, { onUserEdit: handleUserEdit });

        const editor = screen.getByRole('textbox');

        // Make a small edit to trigger markdown serialization
        fireEvent.focus(editor);
        fireEvent.keyDown(editor, { key: 'End' });
        fireEvent.input(editor, { target: { textContent: editor.textContent + ' ' } });

        await waitFor(
          () => {
            expect(handleUserEdit).toHaveBeenCalled();
          },
          { timeout: 3000 }
        );

        // Verify brackets are not escaped
        const lastEdit = userEdits[userEdits.length - 1];
        expect(lastEdit.outMarkdown).not.toContain('\\[');
        expect(lastEdit.outMarkdown).not.toContain('\\]');
        expect(lastEdit.outMarkdown).not.toContain('\\(');
        expect(lastEdit.outMarkdown).not.toContain('\\)');
      });
    });

    describe('Mixed bracket content', () => {
      it('WHEN inMarkdown contains various brackets THEN none are escaped in output', async () => {
        const userEdits: UserEdit[] = [];
        const handleUserEdit = vi.fn((edit: UserEdit) => {
          userEdits.push(edit);
        });

        // Content with various bracket patterns
        const inputMarkdown = 'Regular text with [brackets] and (parentheses)\n';
        await renderEditorAndWaitForReady(inputMarkdown, { onUserEdit: handleUserEdit });

        const editor = screen.getByRole('textbox');

        // Trigger edit
        fireEvent.focus(editor);
        fireEvent.input(editor, { target: { textContent: editor.textContent + '!' } });

        await waitFor(
          () => {
            expect(handleUserEdit).toHaveBeenCalled();
          },
          { timeout: 3000 }
        );

        // Verify no escaped brackets
        const lastEdit = userEdits[userEdits.length - 1];
        expect(lastEdit.outMarkdown).not.toContain('\\[');
        expect(lastEdit.outMarkdown).not.toContain('\\]');
        expect(lastEdit.outMarkdown).not.toContain('\\(');
        expect(lastEdit.outMarkdown).not.toContain('\\)');
      });
    });
  });
});
