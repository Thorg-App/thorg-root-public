/**
 * Mock for mermaidRenderer for testing MermaidDiagramView.
 *
 * Provides vi.fn() mocks that can be configured in tests.
 */

import { vi } from 'vitest';
import type { RenderResult, RenderError } from '../mermaidRenderer';

/**
 * Mock renderDiagram function.
 * Default implementation returns a success with placeholder SVG.
 */
export const renderDiagram = vi.fn<(id: string, code: string) => Promise<RenderResult>>(
  async () => ({
    svg: '<svg data-testid="mock-svg"><text>Mock Diagram</text></svg>',
  })
);

/**
 * Mock isRenderError type guard.
 * Default implementation checks for 'error' property.
 */
export const isRenderError = vi.fn(
  (result: RenderResult): result is RenderError => 'error' in result
);

/**
 * Helper to configure renderDiagram to return an error.
 */
export function mockRenderError(errorMessage: string): void {
  renderDiagram.mockResolvedValueOnce({ error: errorMessage });
}

/**
 * Helper to configure renderDiagram to return success.
 */
export function mockRenderSuccess(svg: string): void {
  renderDiagram.mockResolvedValueOnce({ svg });
}

/**
 * Helper to reset all mocks to default state.
 */
export function resetMocks(): void {
  renderDiagram.mockReset();
  renderDiagram.mockImplementation(async () => ({
    svg: '<svg data-testid="mock-svg"><text>Mock Diagram</text></svg>',
  }));

  isRenderError.mockReset();
  isRenderError.mockImplementation((result): result is RenderError => 'error' in result);
}
