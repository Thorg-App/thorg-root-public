/**
 * Tests for mermaidRenderer service.
 *
 * Verifies lazy initialization, rendering behavior, and error handling.
 *
 * Uses happy-dom environment (project default) because renderDiagram
 * requires DOM APIs for offscreen container management.
 */

import { describe, it, expect, vi, beforeEach } from 'vitest';
import {
  renderDiagram,
  isRenderError,
  _resetMermaidInstance,
} from './mermaidRenderer';

// Mock the mermaid module
vi.mock('mermaid', () => ({
  default: {
    initialize: vi.fn(),
    render: vi.fn(),
  },
}));

describe('mermaidRenderer', () => {
  // Get reference to the mocked mermaid module
  let mockMermaid: {
    initialize: ReturnType<typeof vi.fn>;
    render: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    // Reset module state before each test
    _resetMermaidInstance();
    vi.clearAllMocks();

    // Get fresh reference to mock
    const mermaidModule = await import('mermaid');
    mockMermaid = mermaidModule.default as unknown as typeof mockMermaid;
  });

  describe('GIVEN mermaid initialization', () => {
    it('WHEN renderDiagram called first time THEN initializes mermaid with correct config', async () => {
      mockMermaid.render.mockResolvedValue({ svg: '<svg></svg>' });

      await renderDiagram('test-1', 'graph TD');

      expect(mockMermaid.initialize).toHaveBeenCalledTimes(1);
      expect(mockMermaid.initialize).toHaveBeenCalledWith({
        startOnLoad: false,
        securityLevel: 'strict',
        theme: 'dark',
        suppressErrorRendering: true,
      });
    });

    it('WHEN renderDiagram called multiple times THEN initializes only once', async () => {
      mockMermaid.render.mockResolvedValue({ svg: '<svg></svg>' });

      await renderDiagram('test-1', 'graph TD');
      await renderDiagram('test-2', 'graph LR');
      await renderDiagram('test-3', 'sequenceDiagram');

      expect(mockMermaid.initialize).toHaveBeenCalledTimes(1);
    });

    it('WHEN multiple concurrent renderDiagram calls THEN initializes only once', async () => {
      mockMermaid.render.mockResolvedValue({ svg: '<svg></svg>' });

      // Fire multiple calls simultaneously
      await Promise.all([
        renderDiagram('test-1', 'graph TD'),
        renderDiagram('test-2', 'graph LR'),
        renderDiagram('test-3', 'sequenceDiagram'),
      ]);

      expect(mockMermaid.initialize).toHaveBeenCalledTimes(1);
    });
  });

  describe('GIVEN valid mermaid code', () => {
    it('WHEN rendering graph diagram THEN returns svg result', async () => {
      const expectedSvg = '<svg id="test-id"><g>diagram content</g></svg>';
      mockMermaid.render.mockResolvedValue({ svg: expectedSvg });

      const result = await renderDiagram('test-id', 'graph TD\n  A --> B');

      expect(result).toEqual({ svg: expectedSvg });
    });

    it('WHEN rendering THEN passes id, code, and container to mermaid.render', async () => {
      mockMermaid.render.mockResolvedValue({ svg: '<svg></svg>' });
      const diagramCode = 'sequenceDiagram\n  Alice ->> Bob: Hello';

      await renderDiagram('unique-id', diagramCode);

      // Verify render called with id, code, and an offscreen container element
      expect(mockMermaid.render).toHaveBeenCalledWith(
        'unique-id',
        diagramCode,
        expect.any(HTMLDivElement)
      );
    });
  });

  describe('GIVEN invalid mermaid code', () => {
    it('WHEN mermaid.render throws Error THEN returns error structure', async () => {
      mockMermaid.render.mockRejectedValue(new Error('Parse error: Invalid syntax'));

      const result = await renderDiagram('test-id', 'invalid diagram code');

      expect(result).toEqual({ error: 'Parse error: Invalid syntax' });
    });

    it('WHEN mermaid.render throws string THEN returns error structure', async () => {
      mockMermaid.render.mockRejectedValue('String error message');

      const result = await renderDiagram('test-id', 'bad code');

      expect(result).toEqual({ error: 'String error message' });
    });

    it('WHEN mermaid.render throws unknown type THEN returns generic error', async () => {
      mockMermaid.render.mockRejectedValue({ unexpected: 'object' });

      const result = await renderDiagram('test-id', 'bad code');

      expect(result).toEqual({ error: 'Unknown rendering error' });
    });
  });

  describe('GIVEN empty code', () => {
    it('WHEN code is empty string THEN returns error without calling mermaid', async () => {
      const result = await renderDiagram('test-id', '');

      expect(result).toEqual({ error: 'Empty diagram code' });
      expect(mockMermaid.render).not.toHaveBeenCalled();
    });

    it('WHEN code is only whitespace THEN returns error without calling mermaid', async () => {
      const result = await renderDiagram('test-id', '   \n\t  ');

      expect(result).toEqual({ error: 'Empty diagram code' });
      expect(mockMermaid.render).not.toHaveBeenCalled();
    });
  });

  describe('GIVEN isRenderError type guard', () => {
    it('WHEN result has error property THEN returns true', () => {
      const result = { error: 'Some error' };

      expect(isRenderError(result)).toBe(true);
    });

    it('WHEN result has svg property THEN returns false', () => {
      const result = { svg: '<svg></svg>' };

      expect(isRenderError(result)).toBe(false);
    });
  });
});
