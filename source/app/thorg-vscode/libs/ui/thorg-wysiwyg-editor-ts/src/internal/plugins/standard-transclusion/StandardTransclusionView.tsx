/**
 * React NodeView component for standard transclusion.
 *
 * Handles async content fetching, per-note loop detection, and nested Milkdown rendering.
 * Supports multi-note resolution with a tabbed interface.
 *
 * State machine: loading -> resolved | notFound | error
 * Per-tab loop detection is handled via the TabNote discriminated union (not a top-level state).
 */

import { useState, useEffect, type MouseEvent } from 'react';
import { useNodeViewContext } from '@prosemirror-adapter/react';
import { useWikiLinkContext } from '../../context';
import { buildTabNotes } from './buildTabNotes';
import { getNestingLevelClass } from './getNestingLevelClass';
import { NestedMilkdownEditor } from './NestedMilkdownEditor';
import { TransclusionErrorBoundary } from './TransclusionErrorBoundary';
import type { StandardTransclusionNodeAttrs } from './standardTransclusionNode';
import type { TabNote } from './TabNote';

/**
 * Visual state for the transclusion component.
 * Loop detection is now per-tab (via TabNote.kind), not a top-level state.
 */
type TransclusionState = 'loading' | 'resolved' | 'notFound' | 'error';

/**
 * React component for rendering standard transclusions with async content loading.
 *
 * Uses context to access resolver and click callback.
 * Performs per-note loop detection via buildTabNotes.
 * Single note: renders content directly (no tab bar).
 * Multiple notes: renders a tabbed interface with vault names as tab labels.
 */
export function StandardTransclusionView() {
  const { resolver, onWikiLinkClick, ancestorPath } = useWikiLinkContext();
  const { node } = useNodeViewContext();
  const { target, alias } = node.attrs as StandardTransclusionNodeAttrs;

  const [state, setState] = useState<TransclusionState>('loading');
  const [tabNotes, setTabNotes] = useState<readonly TabNote[]>([]);
  const [activeTabIndex, setActiveTabIndex] = useState(0);

  // Resolve transclusion content on mount or when dependencies change.
  // activeTabIndex resets to 0 on every re-resolution (set inside the effect).
  useEffect(() => {
    if (!resolver) {
      return;
    }

    const currentResolver = resolver;
    let cancelled = false;

    async function loadContent() {
      try {
        const result = await currentResolver.getTransclusionContent({ target, alias: alias || undefined });

        if (cancelled) return;

        if (result.length === 0) {
          setState('notFound');
          return;
        }

        const built = buildTabNotes(result, ancestorPath);
        setTabNotes(built);
        setActiveTabIndex(0);
        setState('resolved');
      } catch {
        if (!cancelled) {
          setState('error');
        }
      }
    }

    loadContent();

    return () => { cancelled = true; };
  }, [resolver, target, alias, ancestorPath]);

  const activeTab: TabNote | undefined = tabNotes[activeTabIndex];
  const isMultiNote = tabNotes.length > 1;

  // Display title priority: alias > active tab's title > target
  const displayTitle = alias || activeTab?.metadata.title || target;

  const nestingLevelClass = getNestingLevelClass(ancestorPath);

  // Click handler for header link - navigates to the active tab's note
  const handleHeaderClick = (e: MouseEvent<HTMLAnchorElement>) => {
    e.preventDefault();
    if (onWikiLinkClick && activeTab) {
      onWikiLinkClick({
        target,
        alias: alias || undefined,
        selectedNoteId: activeTab.metadata.id,
      });
    }
  };

  return (
    <div
      className={['standardTransclusion', state, nestingLevelClass].filter(Boolean).join(' ')}
      contentEditable={false}
    >
      {/* Header - always visible */}
      <div className="standardTransclusionHeader">
        <div className="standardTransclusionLineLeft" />
        <a
          href="#"
          className="standardTransclusionSourcePill"
          onClick={handleHeaderClick}
        >
          {displayTitle}
        </a>
        <div className="standardTransclusionHeaderLine" />
      </div>

      {/* Tab bar - only for multi-note transclusions */}
      {state === 'resolved' && isMultiNote && (
        <div className="standardTransclusionTabBar">
          {tabNotes.map((tab, index) => {
            const isActive = index === activeTabIndex;
            const isLoop = tab.kind === 'loopDetected';
            const classNames = [
              'standardTransclusionTab',
              isActive ? 'active' : '',
              isLoop ? 'loopDetected' : '',
            ].filter(Boolean).join(' ');

            return (
              <button
                key={tab.metadata.id}
                className={classNames}
                onClick={() => setActiveTabIndex(index)}
                type="button"
              >
                {tab.metadata.vaultName}
              </button>
            );
          })}
        </div>
      )}

      {/* Content area - varies by state */}
      <div className="standardTransclusionContent">
        {state === 'loading' && (
          <div className="standardTransclusionStatusMessage">Loading...</div>
        )}

        {state === 'notFound' && (
          <div className="standardTransclusionStatusMessage standardTransclusionNotFound">
            Note not found: {target}
          </div>
        )}

        {state === 'error' && (
          <div className="standardTransclusionStatusMessage standardTransclusionError">
            Failed to load: {target}
          </div>
        )}

        {state === 'resolved' && activeTab && (
          <TabContent key={activeTab.metadata.id} tabNote={activeTab} />
        )}
      </div>
    </div>
  );
}

// ---------------------------------------------------------------------------
// Tab content rendering (extracted for clarity)
// ---------------------------------------------------------------------------

/**
 * Renders content for a single tab note.
 * Loop-detected tabs show an error message; resolved tabs render a nested editor.
 */
function TabContent({ tabNote }: { readonly tabNote: TabNote }) {
  if (tabNote.kind === 'loopDetected') {
    return (
      <div className="standardTransclusionStatusMessage standardTransclusionLoopMessage">
        Transclusion loop detected: {tabNote.loopPath}
      </div>
    );
  }

  return (
    <TransclusionErrorBoundary
      fallback={
        <div className="standardTransclusionStatusMessage standardTransclusionError">
          Error rendering content
        </div>
      }
    >
      <NestedMilkdownEditor
        content={tabNote.content.rawMarkdownWithoutFrontmatter}
        noteId={tabNote.metadata.id}
      />
    </TransclusionErrorBoundary>
  );
}
