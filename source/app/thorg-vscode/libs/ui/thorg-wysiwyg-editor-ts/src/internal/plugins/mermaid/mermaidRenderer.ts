/**
 * Mermaid diagram renderer service.
 *
 * Wraps mermaid.js library for rendering diagram code to SVG.
 * Uses lazy initialization for efficient loading.
 *
 * Configuration:
 * - startOnLoad: false (explicit rendering control)
 * - securityLevel: 'strict' (DOMPurify sanitization)
 * - theme: 'dark' (matches Nord editor theme)
 */

/** Result of a successful diagram render */
export interface RenderSuccess {
  svg: string;
}

/** Result of a failed diagram render */
export interface RenderError {
  error: string;
}

/** Return type for renderDiagram function */
export type RenderResult = RenderSuccess | RenderError;

/** Type guard to check if result is an error */
export function isRenderError(result: RenderResult): result is RenderError {
  return 'error' in result;
}

// Lazy-loaded mermaid instance
let mermaidInstance: typeof import('mermaid').default | null = null;
let initializationPromise: Promise<typeof import('mermaid').default> | null = null;

/**
 * Initializes mermaid library on first use.
 * Subsequent calls return cached instance.
 */
async function ensureInitialized(): Promise<typeof import('mermaid').default> {
  // Return cached instance if available
  if (mermaidInstance !== null) {
    return mermaidInstance;
  }

  // Return existing initialization promise if in progress
  if (initializationPromise !== null) {
    return initializationPromise;
  }

  // Start new initialization
  initializationPromise = (async () => {
    const mermaid = (await import('mermaid')).default;

    mermaid.initialize({
      startOnLoad: false,
      securityLevel: 'strict',
      theme: 'dark',
      suppressErrorRendering: true, // We handle errors in our own UI
    });

    mermaidInstance = mermaid;
    return mermaid;
  })();

  return initializationPromise;
}

/**
 * Creates an offscreen container for mermaid rendering.
 *
 * WHY: Mermaid.js internally creates temporary DOM elements in document.body
 * during rendering to calculate layout via getBBox(). These temporary elements
 * cause visible scrollbar flicker as they briefly increase page content height.
 *
 * SOLUTION: Render inside a container that is:
 * - visibility:hidden (NOT display:none) - keeps element in render tree so
 *   getBBox() returns valid measurements
 * - position:absolute - removes from document flow, so it cannot affect
 *   page layout or cause scrollbar changes
 */
function createOffscreenContainer(): HTMLDivElement {
  const container = document.createElement('div');
  container.style.cssText =
    'visibility: hidden; position: absolute; top: 0; left: 0; ' +
    'padding: 0; margin: 0; width: auto; height: auto; overflow: hidden;';
  return container;
}

/**
 * Renders mermaid diagram code to SVG.
 *
 * @param id - Unique identifier for the diagram (used by mermaid internally)
 * @param code - Mermaid diagram source code
 * @returns Object with `svg` on success, or `error` on failure
 *
 * @example
 * const result = await renderDiagram('diagram-1', 'graph TD\\n  A --> B');
 * if ('svg' in result) {
 *   // Use result.svg
 * } else {
 *   // Handle result.error
 * }
 */
export async function renderDiagram(
  id: string,
  code: string
): Promise<RenderResult> {
  // Handle empty code gracefully
  if (code.trim() === '') {
    return { error: 'Empty diagram code' };
  }

  // Render in offscreen container to prevent scrollbar flicker.
  // See createOffscreenContainer() for detailed explanation.
  const offscreenContainer = createOffscreenContainer();
  document.body.appendChild(offscreenContainer);

  try {
    const mermaid = await ensureInitialized();
    const { svg } = await mermaid.render(id, code, offscreenContainer);
    return { svg };
  } catch (err: unknown) {
    // Extract error message, handling various error shapes
    const message =
      err instanceof Error
        ? err.message
        : typeof err === 'string'
          ? err
          : 'Unknown rendering error';

    return { error: message };
  } finally {
    // Always clean up the offscreen container
    offscreenContainer.remove();
  }
}

/**
 * Resets the mermaid instance for testing purposes.
 * @internal
 */
export function _resetMermaidInstance(): void {
  mermaidInstance = null;
  initializationPromise = null;
}
