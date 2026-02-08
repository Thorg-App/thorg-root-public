/**
 * Mermaid diagram Milkdown plugin.
 *
 * Provides Mermaid diagram support for the Thorg WYSIWYG editor.
 * Mermaid is a JavaScript-based diagramming and charting tool that renders
 * Markdown-inspired text definitions to create diagrams dynamically.
 *
 * Components:
 * - remarkMermaid: Parses ```mermaid code blocks in Markdown to mermaidDiagram MDAST nodes
 * - mermaidDiagramNode: ProseMirror node schema for mermaid diagrams
 * - mermaidRenderer: Service for rendering diagram code to SVG
 * - MermaidDiagramView: React NodeView for diagram rendering with code editing
 * - createMermaidDiagramView: $view factory for Milkdown integration
 * - mermaidNavigationPlugin: ProseMirror plugin for ArrowDown/Up keyboard navigation into edit area
 * - createMermaidPlugin: Factory to create plugin bundle with consistent object identity
 *
 * Usage:
 *   import { createMermaidPlugin, createMermaidDiagramView } from '../internal/plugins/mermaid';
 *   // In MilkdownEditorCore:
 *   const nodeViewFactory = useNodeViewFactory();
 *   const mermaidPlugin = useMemo(() => createMermaidPlugin(), []);
 *   Editor.make()
 *     .use(mermaidPlugin.plugins)
 *     .use(createMermaidDiagramView(nodeViewFactory, mermaidPlugin.nodeSchema))
 */

import type { MilkdownPlugin } from '@milkdown/ctx';

// Internal imports for createMermaidPlugin factory
import { remarkMermaid } from './remarkMermaid';
import { mermaidDiagramNode } from './mermaidDiagramNode';

// Remark plugin exports
export {
  remarkMermaid,
  type MermaidDiagramMdastNode,
} from './remarkMermaid';

// ProseMirror node schema exports
export {
  mermaidDiagramNode,
  type MermaidDiagramNodeAttrs,
} from './mermaidDiagramNode';

// Renderer service exports
export {
  renderDiagram,
  isRenderError,
  type RenderResult,
  type RenderSuccess,
  type RenderError,
} from './mermaidRenderer';

// React NodeView exports
export { MermaidDiagramView } from './MermaidDiagramView';
export { createMermaidDiagramView } from './mermaidDiagramView';

// Navigation plugin exports
export { mermaidNavigationPlugin, mermaidNavigationPluginKey } from './mermaidNavigationPlugin';

// Plugin factory types and function
/**
 * Result of creating a mermaid plugin.
 */
export interface MermaidPluginResult {
  /** The plugin array to pass to editor.use() */
  readonly plugins: MilkdownPlugin[];
  /** The node schema instance - needed for view registration */
  readonly nodeSchema: typeof mermaidDiagramNode;
}

/**
 * Creates a mermaid plugin bundle with consistent object identity.
 *
 * Returns an object containing:
 * - `plugins`: Array of Milkdown plugins (remarkMermaid, mermaidDiagramNode)
 * - `nodeSchema`: The node schema instance for view registration
 *
 * IMPORTANT: The nodeSchema MUST be passed to createMermaidDiagramView for
 * Milkdown's $view to match by object identity.
 *
 * @example
 *   const mermaidPlugin = useMemo(() => createMermaidPlugin(), []);
 *   Editor.make()
 *     .use(mermaidPlugin.plugins)
 *     .use(createMermaidDiagramView(nodeViewFactory, mermaidPlugin.nodeSchema))
 */
export function createMermaidPlugin(): MermaidPluginResult {
  return {
    // $remark returns a tuple type, cast to MilkdownPlugin[] for compatibility
    plugins: [remarkMermaid, mermaidDiagramNode].flat() as MilkdownPlugin[],
    nodeSchema: mermaidDiagramNode,
  };
}
