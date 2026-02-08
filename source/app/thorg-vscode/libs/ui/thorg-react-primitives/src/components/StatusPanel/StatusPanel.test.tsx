import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import { StatusPanel } from './StatusPanel';

describe('StatusPanel', () => {
  describe('GIVEN a StatusPanel component', () => {
    it('WHEN rendered with children THEN displays the children', () => {
      render(<StatusPanel>Loading...</StatusPanel>);

      expect(screen.getByText('Loading...')).toBeInTheDocument();
    });

    it('WHEN variant is not specified THEN uses default styling (no error class)', () => {
      render(<StatusPanel>Waiting</StatusPanel>);

      const panel = screen.getByText('Waiting');
      expect(panel).toHaveClass('status-panel');
      expect(panel).not.toHaveClass('status-panel--error');
    });
  });

  describe('GIVEN a StatusPanel with variant prop', () => {
    it('WHEN variant is "default" THEN does not apply error class', () => {
      render(<StatusPanel variant="default">Info message</StatusPanel>);

      const panel = screen.getByText('Info message');
      expect(panel).toHaveClass('status-panel');
      expect(panel).not.toHaveClass('status-panel--error');
    });

    it('WHEN variant is "error" THEN applies error class', () => {
      render(<StatusPanel variant="error">Something went wrong</StatusPanel>);

      const panel = screen.getByText('Something went wrong');
      expect(panel).toHaveClass('status-panel');
      expect(panel).toHaveClass('status-panel--error');
    });
  });
});
