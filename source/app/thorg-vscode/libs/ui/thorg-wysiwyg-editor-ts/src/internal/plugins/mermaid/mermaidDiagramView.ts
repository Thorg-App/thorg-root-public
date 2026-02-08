/**
 * Milkdown $view plugin registration for Mermaid diagrams.
 *
 * Creates a React NodeView that replaces the static toDOM rendering
 * with the MermaidDiagramView component for diagram rendering and editing.
 */

import { $view, type $Node } from '@milkdown/utils';
import type { useNodeViewFactory } from '@prosemirror-adapter/react';
import { mermaidDiagramNode } from './mermaidDiagramNode';
import { MermaidDiagramView } from './MermaidDiagramView';

type MermaidDiagramNodeSchema = typeof mermaidDiagramNode;

/**
 * Determines whether ProseMirror should ignore an event originating inside the
 * mermaid NodeView, letting the textarea handle it natively.
 *
 * Blocks all event types that ProseMirror has dedicated handlers for
 * (keyboard, mouse, clipboard, drag, composition). Without this,
 * ProseMirror intercepts the event and processes it at document level.
 */
export function shouldStopEvent(event: Event): boolean {
  return (
    event instanceof KeyboardEvent ||
    event instanceof MouseEvent ||
    event instanceof ClipboardEvent ||
    event instanceof DragEvent ||
    event instanceof CompositionEvent
  );
}

/**
 * Creates the Milkdown $view plugin for Mermaid diagram nodes.
 *
 * Must be called inside MilkdownEditorCore with access to useNodeViewFactory.
 * The created view replaces the static toDOM rendering with a React component
 * that handles diagram rendering with mermaid.js.
 *
 * IMPORTANT: The nodeSchema parameter MUST be the same instance that was used
 * in the editor's plugin chain. Milkdown's $view matches by object identity,
 * not type name.
 *
 * @param nodeViewFactory - Factory from @prosemirror-adapter/react
 * @param nodeSchema - The mermaid node schema instance (optional, defaults to mermaidDiagramNode)
 * @returns Milkdown $view plugin
 */
export function createMermaidDiagramView(
  nodeViewFactory: ReturnType<typeof useNodeViewFactory>,
  nodeSchema: MermaidDiagramNodeSchema = mermaidDiagramNode
) {
  return $view(nodeSchema as $Node, () =>
    nodeViewFactory({
      component: MermaidDiagramView,
      // Block-level element for mermaid diagrams (code blocks are block-level)
      as: 'div',
      // Prevent ProseMirror from intercepting events when interacting with the component.
      // See shouldStopEvent for the full list of blocked event types and rationale.
      stopEvent: shouldStopEvent,
      // Prevent ProseMirror from reconstructing the NodeView when React updates the DOM.
      // Without this, DOM mutations (like SVG replacement during mermaid render) cause
      // ProseMirror to re-parse the node, triggering component remount and visible flicker.
      ignoreMutation: () => true,
    })
  );
}
