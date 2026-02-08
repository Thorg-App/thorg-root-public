/**
 * React NodeView component for Mermaid diagrams.
 *
 * Renders mermaid diagrams with toggle capability between:
 * - Diagram mode: Shows rendered SVG
 * - Code mode: Shows editable textarea
 *
 * State machine: loading -> rendered | error
 */

import { useState, useEffect, useRef, useCallback, type KeyboardEvent, type FocusEvent, type ChangeEvent, type MouseEvent } from 'react';
import { useNodeViewContext } from '@prosemirror-adapter/react';
import { Selection } from '@milkdown/prose/state';
import { renderDiagram, isRenderError, type RenderResult } from './mermaidRenderer';
import type { MermaidDiagramNodeAttrs } from './mermaidDiagramNode';
import { MERMAID_ENTER_EDIT_EVENT, type MermaidEnterEditDetail } from './mermaidNavigationPlugin';
import { smartScrollAfterExit } from './mermaidScrollUtils';
import { shouldExitOnArrowKey, type ExitDirection } from './mermaidTextareaUtils';

/** View mode for the mermaid diagram component */
type MermaidViewMode = 'diagram' | 'code';

/** Render state for diagram rendering */
type MermaidRenderState = 'loading' | 'rendered' | 'error';

/** Props for the render state display used in both diagram and code preview modes */
interface RenderStateDisplayProps {
  renderState: MermaidRenderState;
  loadingText: string;
  svgContent: string;
  errorMessage: string;
}

/**
 * Displays the current render state: loading indicator, rendered SVG, or error message.
 * Shared between diagram mode (full view) and code mode (preview pane).
 */
function RenderStateDisplay({ renderState, loadingText, svgContent, errorMessage }: RenderStateDisplayProps) {
  return (
    <>
      {renderState === 'loading' && (
        <div className="mermaidDiagramLoading">{loadingText}</div>
      )}
      {renderState === 'rendered' && (
        <div
          className="mermaidDiagramSvg"
          dangerouslySetInnerHTML={{ __html: svgContent }}
        />
      )}
      {renderState === 'error' && (
        <div className="mermaidDiagramError">
          <span className="mermaidDiagramErrorIcon">⚠</span>
          <span className="mermaidDiagramErrorMessage">{errorMessage}</span>
        </div>
      )}
    </>
  );
}

/** Debounce delay for rendering during code edits (ms) */
const RENDER_DEBOUNCE_MS = 300;

/**
 * Generates an ephemeral ID for mermaid rendering.
 * Mermaid requires unique IDs for each render call.
 */
function generateEphemeralId(): string {
  return `mermaid-${Date.now()}-${Math.random().toString(36).slice(2)}`;
}

/**
 * React component for rendering Mermaid diagrams with code editing capability.
 *
 * Features:
 * - Renders mermaid code to SVG using mermaidRenderer
 * - Toggle button switches between diagram and code modes
 * - Code mode allows editing with save on blur/Enter/Escape
 * - Debounced rendering during code edits
 * - Error state displays user-friendly message
 */
export function MermaidDiagramView() {
  const { node, setAttrs, view, getPos } = useNodeViewContext();
  const { code } = node.attrs as MermaidDiagramNodeAttrs;

  // State
  const [viewMode, setViewMode] = useState<MermaidViewMode>('diagram');
  const [renderState, setRenderState] = useState<MermaidRenderState>('loading');
  const [svgContent, setSvgContent] = useState<string>('');
  const [errorMessage, setErrorMessage] = useState<string>('');
  // editableCode is only used in code mode - initialized from prop when entering code mode
  const [editableCode, setEditableCode] = useState<string>('');

  // Refs
  const diagramIdRef = useRef<string>(generateEphemeralId());
  const debounceTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const textareaRef = useRef<HTMLTextAreaElement>(null);
  const containerRef = useRef<HTMLDivElement>(null);
  /** Tracks where to place the cursor when entering code mode via navigation */
  const cursorPlacementRef = useRef<'start' | 'end'>('end');
  /**
   * WHY: When exiting via keyboard navigation, view.focus() causes the textarea to blur,
   * which triggers handleBlur -> saveCode() a second time (double-save + extra render).
   * This flag skips the blur handler's save during intentional exit navigation.
   */
  const isExitingRef = useRef<boolean>(false);

  // Initial render and re-render when code changes from props
  useEffect(() => {
    let cancelled = false;

    async function doRender() {
      // Generate new ID for each render (mermaid requirement)
      const id = generateEphemeralId();
      diagramIdRef.current = id;

      setRenderState('loading');
      setErrorMessage('');

      const result: RenderResult = await renderDiagram(id, code);

      if (cancelled) return;

      if (isRenderError(result)) {
        setRenderState('error');
        setErrorMessage(result.error);
      } else {
        setRenderState('rendered');
        setSvgContent(result.svg);
      }
    }

    doRender();

    return () => { cancelled = true; };
  }, [code]);

  /**
   * Renders the diagram with the given code (for debounced preview).
   * Updates state based on render result.
   *
   * WHY no loading state: Setting renderState='loading' would briefly show
   * "Rendering..." text, replacing the current SVG. This causes a visual flash
   * even though the actual render completes quickly. By keeping the old SVG
   * visible until the new one is ready, we get a smooth transition.
   */
  const performRender = useCallback(async (codeToRender: string) => {
    // Generate new ID for each render (mermaid requirement)
    const id = generateEphemeralId();
    diagramIdRef.current = id;

    // Clear error state but keep SVG visible (no loading state = no flicker)
    setErrorMessage('');

    const result: RenderResult = await renderDiagram(id, codeToRender);

    if (isRenderError(result)) {
      setRenderState('error');
      setErrorMessage(result.error);
    } else {
      setRenderState('rendered');
      setSvgContent(result.svg);
    }
  }, []);

  /**
   * Debounced render function for code edits.
   */
  const debouncedRender = useCallback((codeToRender: string) => {
    if (debounceTimerRef.current !== null) {
      clearTimeout(debounceTimerRef.current);
    }

    debounceTimerRef.current = setTimeout(() => {
      void performRender(codeToRender);
      debounceTimerRef.current = null;
    }, RENDER_DEBOUNCE_MS);
  }, [performRender]);

  // Cleanup debounce timer on unmount
  useEffect(() => {
    return () => {
      if (debounceTimerRef.current !== null) {
        clearTimeout(debounceTimerRef.current);
      }
    };
  }, []);

  // Listen for navigation-triggered edit mode requests from mermaidNavigationPlugin.
  // WHY custom DOM event: The ProseMirror plugin (document-level keyboard handler)
  // needs to communicate with this React component (NodeView). Custom DOM events
  // provide a clean, decoupled bridge between the two worlds.
  useEffect(() => {
    const container = containerRef.current;
    if (!container) return;

    const handleEnterEdit = (e: Event) => {
      const detail = (e as CustomEvent<MermaidEnterEditDetail>).detail;
      cursorPlacementRef.current = detail.cursorPlacement;
      setEditableCode(code);
      setViewMode('code');
    };

    container.addEventListener(MERMAID_ENTER_EDIT_EVENT, handleEnterEdit);
    return () => {
      container.removeEventListener(MERMAID_ENTER_EDIT_EVENT, handleEnterEdit);
    };
  }, [code]);

  // Focus textarea and position cursor when entering code mode
  useEffect(() => {
    if (viewMode === 'code' && textareaRef.current) {
      const textarea = textareaRef.current;
      textarea.focus();
      const placement = cursorPlacementRef.current;
      if (placement === 'start') {
        textarea.setSelectionRange(0, 0);
      } else {
        const len = textarea.value.length;
        textarea.setSelectionRange(len, len);
      }
      // Reset to default for subsequent entries (e.g., via toggle button)
      cursorPlacementRef.current = 'end';
    }
  }, [viewMode]);

  /**
   * Saves the current editable code to the ProseMirror node.
   */
  const saveCode = useCallback(() => {
    setAttrs({ code: editableCode });
    setViewMode('diagram');
    void performRender(editableCode);
  }, [editableCode, setAttrs, performRender]);

  /**
   * Moves the ProseMirror cursor to the nearest valid position
   * above or below the mermaid node, then focuses the editor.
   *
   * Uses Selection.near() which safely finds the closest valid cursor position,
   * even when the mermaid node is at the start or end of the document.
   *
   * After focusing, applies smart scroll positioning to center the cursor
   * in the viewport (if not already within the 35%-65% "dead zone").
   */
  const moveProseMirrorCursor = useCallback((direction: ExitDirection) => {
    const pos = getPos();
    if (pos === undefined) return; // Node was removed from document

    const targetPos = direction === 'above'
      ? pos
      : pos + node.nodeSize;
    const bias = direction === 'above' ? -1 : 1;

    const $target = view.state.doc.resolve(targetPos);
    const selection = Selection.near($target, bias);
    view.dispatch(view.state.tr.setSelection(selection).scrollIntoView());
    view.focus();

    // Apply smart scroll positioning after focus to center cursor in viewport
    // Uses requestAnimationFrame to ensure DOM has finished updating
    requestAnimationFrame(() => {
      smartScrollAfterExit(view);
    });
  }, [view, getPos, node.nodeSize]);

  /**
   * Enters code edit mode from diagram mode.
   */
  const enterEditMode = useCallback(() => {
    setEditableCode(code);
    setViewMode('code');
  }, [code]);

  /**
   * Handles toggle button click.
   */
  const handleToggle = () => {
    if (viewMode === 'diagram') {
      enterEditMode();
    } else {
      saveCode();
    }
  };

  /**
   * Handles double-click on the diagram to enter edit mode.
   */
  const handleDiagramDoubleClick = (e: MouseEvent<HTMLDivElement>) => {
    e.preventDefault();
    enterEditMode();
  };

  /**
   * Handles code changes in textarea.
   */
  const handleCodeChange = (e: ChangeEvent<HTMLTextAreaElement>) => {
    const newCode = e.target.value;
    setEditableCode(newCode);
    debouncedRender(newCode);
  };

  /**
   * Inserts a newline at the current cursor position in the textarea.
   */
  const insertNewlineAtCursor = (textarea: HTMLTextAreaElement) => {
    const start = textarea.selectionStart;
    const end = textarea.selectionEnd;
    const value = textarea.value;
    const newValue = value.substring(0, start) + '\n' + value.substring(end);

    setEditableCode(newValue);
    debouncedRender(newValue);

    // Restore cursor position after the inserted newline
    requestAnimationFrame(() => {
      textarea.selectionStart = start + 1;
      textarea.selectionEnd = start + 1;
    });
  };

  /**
   * Saves code and moves the ProseMirror cursor in the given direction.
   * Sets isExitingRef to prevent the blur handler from double-saving.
   */
  const saveAndExitToDirection = useCallback((direction: ExitDirection) => {
    isExitingRef.current = true;
    saveCode();
    moveProseMirrorCursor(direction);
  }, [saveCode, moveProseMirrorCursor]);

  /**
   * Handles keyboard events in code mode.
   *
   * Exit shortcuts (save + close + move ProseMirror cursor):
   * - ArrowUp on first line (no modifiers): exit above
   * - ArrowDown on last line (no modifiers): exit below
   * - Enter (no modifiers): exit below
   *
   * Edit shortcuts:
   * - Escape: save and close (no cursor repositioning)
   * - Shift+Enter: insert newline (browser default)
   * - Ctrl+Enter / Cmd+Enter: insert newline (manual)
   */
  const handleKeyDown = (e: KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === 'Escape') {
      e.preventDefault();
      saveCode();
      return;
    }
    // Ctrl+Enter or Cmd+Enter: manually insert newline
    if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) {
      e.preventDefault();
      insertNewlineAtCursor(e.currentTarget);
      return;
    }
    // Enter without modifiers: save + exit below
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      saveAndExitToDirection('below');
      return;
    }
    // ArrowUp/ArrowDown: exit when on boundary line (no modifiers)
    const textarea = e.currentTarget;
    const exitDirection = shouldExitOnArrowKey(
      e.key,
      { shiftKey: e.shiftKey, ctrlKey: e.ctrlKey, metaKey: e.metaKey, altKey: e.altKey },
      textarea.value,
      textarea.selectionStart,
    );
    if (exitDirection !== null) {
      e.preventDefault();
      saveAndExitToDirection(exitDirection);
    }
  };

  /**
   * Handles blur event - saves code when focus leaves textarea.
   * Skips save during intentional exit navigation (isExitingRef)
   * since saveAndExitToDirection already called saveCode().
   */
  const handleBlur = (e: FocusEvent<HTMLTextAreaElement>) => {
    if (isExitingRef.current) {
      isExitingRef.current = false;
      return;
    }
    // Check if focus moved to toggle button - don't save in that case
    // as toggle button will handle the mode switch
    const relatedTarget = e.relatedTarget as HTMLElement | null;
    if (relatedTarget?.classList.contains('mermaidDiagramToggle')) {
      return;
    }
    saveCode();
  };

  return (
    <div
      ref={containerRef}
      className={`mermaidDiagram ${viewMode} ${renderState}`}
      contentEditable={false}
    >
      {/* Toggle button */}
      <button
        type="button"
        className="mermaidDiagramToggle"
        onClick={handleToggle}
        title={viewMode === 'diagram' ? 'Edit code' : 'View diagram'}
        aria-label={viewMode === 'diagram' ? 'Edit code' : 'View diagram'}
      >
        {viewMode === 'diagram' ? '✎' : '◉'}
      </button>

      {/* Diagram mode content */}
      {viewMode === 'diagram' && (
        <div className="mermaidDiagramContent" onDoubleClick={handleDiagramDoubleClick}>
          <RenderStateDisplay
            renderState={renderState}
            loadingText="Rendering diagram..."
            svgContent={svgContent}
            errorMessage={errorMessage}
          />
        </div>
      )}

      {/* Code mode content */}
      {viewMode === 'code' && (
        <div className="mermaidDiagramCodeEditor">
          <textarea
            ref={textareaRef}
            className="mermaidDiagramTextarea"
            value={editableCode}
            onChange={handleCodeChange}
            onKeyDown={handleKeyDown}
            onBlur={handleBlur}
            spellCheck={false}
            placeholder="Enter mermaid diagram code..."
          />
          <div className="mermaidDiagramCodePreview">
            <RenderStateDisplay
              renderState={renderState}
              loadingText="Rendering..."
              svgContent={svgContent}
              errorMessage={errorMessage}
            />
          </div>
        </div>
      )}
    </div>
  );
}
