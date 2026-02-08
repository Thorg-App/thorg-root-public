import { render, screen, fireEvent } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import { DevVSCEditorEmulator } from './DevVSCEditorEmulator';

describe('DevVSCEditorEmulator', () => {
  describe('GIVEN markdown and onMarkdownChange props', () => {
    it('WHEN rendered THEN displays the textarea with provided markdown', () => {
      const markdown = '# Test Content';
      const handleChange = vi.fn();

      render(
        <DevVSCEditorEmulator
          markdown={markdown}
          onMarkdownChange={handleChange}
        />
      );

      const textarea = screen.getByRole('textbox', { name: /vscode editor emulator/i });
      expect(textarea).toBeInTheDocument();
      expect(textarea).toHaveValue('# Test Content');
    });

    it('WHEN rendered THEN displays the header with title', () => {
      render(
        <DevVSCEditorEmulator
          markdown=""
          onMarkdownChange={vi.fn()}
        />
      );

      expect(screen.getByText('VSCode Emulator (Source of Truth)')).toBeInTheDocument();
    });
  });

  describe('GIVEN user types in textarea', () => {
    it('WHEN text is entered THEN calls onMarkdownChange with new value', () => {
      const handleChange = vi.fn();

      render(
        <DevVSCEditorEmulator
          markdown=""
          onMarkdownChange={handleChange}
        />
      );

      const textarea = screen.getByRole('textbox', { name: /vscode editor emulator/i });
      fireEvent.change(textarea, { target: { value: '# New Content' } });

      expect(handleChange).toHaveBeenCalledTimes(1);
      expect(handleChange).toHaveBeenCalledWith('# New Content');
    });
  });
});
