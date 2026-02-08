import { render, screen, waitFor, fireEvent } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import { DevBootstrapApp } from './DevBootstrapApp';

// Helper to get the VSCode panel section
function getVSCodePanelSection() {
  return screen.getByRole('textbox', { name: /vscode editor emulator/i }).closest('section');
}

// Helper to get the WYSIWYG panel section
function getWYSIWYGPanelSection() {
  return screen.getByText('ThorgMarkdownEditor (WYSIWYG)').closest('section');
}

describe('DevBootstrapApp', () => {
  describe('GIVEN the app is rendered', () => {
    it('WHEN displayed THEN shows the header', () => {
      render(<DevBootstrapApp />);

      expect(
        screen.getByRole('heading', { name: /dev bootstrap app/i })
      ).toBeInTheDocument();
    });

    it('WHEN displayed THEN shows the VSCode emulator panel', () => {
      render(<DevBootstrapApp />);

      expect(
        screen.getByText('VSCode Emulator (Source of Truth)')
      ).toBeInTheDocument();
    });

    it('WHEN displayed THEN shows the WYSIWYG panel header', () => {
      render(<DevBootstrapApp />);

      expect(
        screen.getByText('ThorgMarkdownEditor (WYSIWYG)')
      ).toBeInTheDocument();
    });

    it('WHEN displayed THEN contains both editors', async () => {
      render(<DevBootstrapApp />);

      // VSCode emulator textarea
      const vscTextarea = screen.getByRole('textbox', { name: /vscode editor emulator/i });
      expect(vscTextarea).toBeInTheDocument();

      // Milkdown editor (role="textbox" without specific label)
      await waitFor(
        () => {
          const textboxes = screen.getAllByRole('textbox');
          // Should have at least 2 textboxes: VSCode emulator + Milkdown
          expect(textboxes.length).toBeGreaterThanOrEqual(2);
        },
        { timeout: 3000 }
      );
    });
  });

  describe('GIVEN both editors are displayed', () => {
    it('WHEN VSCode emulator content changes with focus on VSCode THEN both editors have the same content', async () => {
      render(<DevBootstrapApp />);

      const vscTextarea = screen.getByRole('textbox', { name: /vscode editor emulator/i });
      const vscPanelSection = getVSCodePanelSection();

      // Focus the VSCode panel first (required for sync to work)
      fireEvent.focus(vscPanelSection!);

      // Change content in VSCode emulator
      fireEvent.change(vscTextarea, { target: { value: '# Updated Title\n\nNew paragraph.' } });

      // Verify VSCode emulator has the new content
      expect(vscTextarea).toHaveValue('# Updated Title\n\nNew paragraph.');

      // Verify Milkdown editor updates (wait for it to render)
      await waitFor(
        () => {
          expect(screen.getByText('Updated Title')).toBeInTheDocument();
        },
        { timeout: 3000 }
      );
    });
  });

  describe('Sync Guard Behavior', () => {
    describe('GIVEN VSCode panel is focused', () => {
      it('WHEN VSCode textarea changes THEN markdown updates', async () => {
        render(<DevBootstrapApp />);

        const vscTextarea = screen.getByRole('textbox', { name: /vscode editor emulator/i });
        const vscPanelSection = getVSCodePanelSection();

        // Focus VSCode panel
        fireEvent.focus(vscPanelSection!);

        // Change content
        fireEvent.change(vscTextarea, { target: { value: '# VSCode Focused Edit' } });

        // Verify content updated in WYSIWYG
        await waitFor(
          () => {
            expect(screen.getByText('VSCode Focused Edit')).toBeInTheDocument();
          },
          { timeout: 3000 }
        );
      });

      it('WHEN VSCode panel is focused THEN it has the active class', () => {
        render(<DevBootstrapApp />);

        const vscPanelSection = getVSCodePanelSection();

        // Focus VSCode panel
        fireEvent.focus(vscPanelSection!);

        // Verify it has the active class
        expect(vscPanelSection).toHaveClass('dev-bootstrap-app__panel--active');
      });
    });

    describe('GIVEN WYSIWYG panel is focused', () => {
      it('WHEN WYSIWYG panel is focused THEN it has the active class', async () => {
        render(<DevBootstrapApp />);

        // Wait for WYSIWYG editor to mount
        await waitFor(
          () => {
            const textboxes = screen.getAllByRole('textbox');
            expect(textboxes.length).toBeGreaterThanOrEqual(2);
          },
          { timeout: 3000 }
        );

        const wysiwygPanelSection = getWYSIWYGPanelSection();

        // Focus WYSIWYG panel
        fireEvent.focus(wysiwygPanelSection!);

        // Verify it has the active class
        expect(wysiwygPanelSection).toHaveClass('dev-bootstrap-app__panel--active');
      });

      it('WHEN VSCode textarea changes THEN markdown does NOT update (blocked by guard)', async () => {
        render(<DevBootstrapApp />);

        // Wait for WYSIWYG editor to mount
        await waitFor(
          () => {
            const textboxes = screen.getAllByRole('textbox');
            expect(textboxes.length).toBeGreaterThanOrEqual(2);
          },
          { timeout: 3000 }
        );

        const vscTextarea = screen.getByRole('textbox', { name: /vscode editor emulator/i });
        const wysiwygPanelSection = getWYSIWYGPanelSection();

        // Focus WYSIWYG panel (this blocks VSCode->WYSIWYG sync)
        fireEvent.focus(wysiwygPanelSection!);

        // Try to change content in VSCode textarea
        fireEvent.change(vscTextarea, { target: { value: '# This Should Be Blocked' } });

        // Since WYSIWYG is focused, the guard should block VSCode changes.
        // The VSCode textarea shows the local value but the markdown state did NOT update.
        // Therefore the WYSIWYG should NOT display the blocked text.
        // Use waitFor to ensure Milkdown has had time to process (if it were to receive the update)
        await waitFor(
          () => {
            expect(screen.queryByText('This Should Be Blocked')).not.toBeInTheDocument();
          },
          { timeout: 500 }
        );
      });
    });

    describe('GIVEN initial state (VSCode not focused)', () => {
      it('WHEN VSCode textarea changes THEN markdown does NOT update (blocked by guard)', async () => {
        render(<DevBootstrapApp />);

        const vscTextarea = screen.getByRole('textbox', { name: /vscode editor emulator/i });

        // No focus set - isVscodeActive is false initially
        // Change content directly without focusing any panel
        fireEvent.change(vscTextarea, { target: { value: '# Unfocused Edit' } });

        // Since VSCode is not focused, the guard should block VSCode changes.
        // The WYSIWYG should NOT display the blocked text.
        await waitFor(
          () => {
            expect(screen.queryByText('Unfocused Edit')).not.toBeInTheDocument();
          },
          { timeout: 500 }
        );
      });

      it('WHEN initial state THEN WYSIWYG panel has the active class', async () => {
        render(<DevBootstrapApp />);

        // Wait for WYSIWYG editor to mount
        await waitFor(
          () => {
            const textboxes = screen.getAllByRole('textbox');
            expect(textboxes.length).toBeGreaterThanOrEqual(2);
          },
          { timeout: 3000 }
        );

        const wysiwygPanelSection = getWYSIWYGPanelSection();

        // WYSIWYG should be active by default (isVscodeActive = false)
        expect(wysiwygPanelSection).toHaveClass('dev-bootstrap-app__panel--active');
      });
    });

    describe('GIVEN focus switches between panels', () => {
      it('WHEN focus switches from VSCode to WYSIWYG THEN active class moves', async () => {
        render(<DevBootstrapApp />);

        // Wait for WYSIWYG editor to mount
        await waitFor(
          () => {
            const textboxes = screen.getAllByRole('textbox');
            expect(textboxes.length).toBeGreaterThanOrEqual(2);
          },
          { timeout: 3000 }
        );

        const vscPanelSection = getVSCodePanelSection();
        const wysiwygPanelSection = getWYSIWYGPanelSection();

        // Focus VSCode first
        fireEvent.focus(vscPanelSection!);
        expect(vscPanelSection).toHaveClass('dev-bootstrap-app__panel--active');
        expect(wysiwygPanelSection).not.toHaveClass('dev-bootstrap-app__panel--active');

        // Switch to WYSIWYG
        fireEvent.focus(wysiwygPanelSection!);
        expect(wysiwygPanelSection).toHaveClass('dev-bootstrap-app__panel--active');
        expect(vscPanelSection).not.toHaveClass('dev-bootstrap-app__panel--active');
      });
    });
  });
});
