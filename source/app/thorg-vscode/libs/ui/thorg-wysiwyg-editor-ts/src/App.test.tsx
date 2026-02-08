import { render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import App from './App';

describe('App', () => {
  describe('GIVEN the app is rendered', () => {
    it('WHEN displayed THEN shows the DevBootstrapApp header', () => {
      render(<App />);

      expect(screen.getByRole('heading', { name: /dev bootstrap app/i })).toBeInTheDocument();
    });

    it('WHEN displayed THEN contains both editors', async () => {
      render(<App />);

      // VSCode emulator textarea
      expect(screen.getByRole('textbox', { name: /vscode editor emulator/i })).toBeInTheDocument();

      // Wait for Milkdown editor to load
      await waitFor(
        () => {
          const textboxes = screen.getAllByRole('textbox');
          expect(textboxes.length).toBeGreaterThanOrEqual(2);
        },
        { timeout: 3000 }
      );
    });
  });
});
