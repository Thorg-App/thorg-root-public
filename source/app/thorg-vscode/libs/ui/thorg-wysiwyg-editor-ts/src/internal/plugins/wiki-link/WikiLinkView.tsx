/**
 * React NodeView component for wiki-links.
 *
 * Handles async resolution of note metadata, visual state display,
 * and click event handling for navigation.
 *
 * State machine: loading -> resolved | broken | error
 *
 * Multi-note support: when a wiki-link resolves to multiple notes
 * (e.g., same name in different vaults), a count badge is shown and
 * clicking opens a selector dropdown instead of navigating directly.
 */

import { useState, useEffect, useRef, useCallback, type MouseEvent } from 'react';
import { useNodeViewContext } from '@prosemirror-adapter/react';
import { WikiLinkHasMultipleTargetNotesIcon } from 'thorg_thorg-react-primitives';
import { useWikiLinkContext } from '../../context';
import type { WikiLinkNodeAttrs } from './wikiLinkNode';
import type { WikiLinkMetadata, WikiLinkTarget } from '@thorg/core-data-only';

/**
 * Visual state for the wiki-link component.
 */
type WikiLinkState = 'loading' | 'resolved' | 'broken' | 'error';

/**
 * React component for rendering wiki-links with async resolution.
 *
 * Uses context to access resolver and click callback.
 * Displays different visual states based on resolution result.
 *
 * When multiple notes resolve for the same target, shows a superscript
 * count badge and presents a selection dropdown on click.
 */
export function WikiLinkView() {
  const { resolver, onWikiLinkClick } = useWikiLinkContext();
  const { node } = useNodeViewContext();
  const { target, alias } = node.attrs as WikiLinkNodeAttrs;

  const [state, setState] = useState<WikiLinkState>('loading');
  const [metadata, setMetadata] = useState<readonly WikiLinkMetadata[]>([]);
  const [showSelector, setShowSelector] = useState(false);

  const containerRef = useRef<HTMLSpanElement>(null);

  // Resolve metadata on mount or when target/alias changes
  useEffect(() => {
    // Guard: resolver should always be present (view only loads when resolver provided)
    // If somehow it's missing, we remain in 'loading' state (initial state)
    if (!resolver) {
      return;
    }

    let cancelled = false;

    // Start async resolution
    resolver.getMetadataForWikiLink({ target, alias: alias || undefined })
      .then(result => {
        if (cancelled) return;
        if (result.length === 0) {
          setState('broken');
        } else {
          setMetadata(result);
          setState('resolved');
        }
      })
      .catch(() => {
        if (cancelled) return;
        setState('error');
      });

    return () => { cancelled = true; };
  }, [resolver, target, alias]);

  // Close selector on click-outside
  useEffect(() => {
    if (!showSelector) return;

    const handleMouseDown = (e: globalThis.MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setShowSelector(false);
      }
    };

    document.addEventListener('mousedown', handleMouseDown);
    return () => { document.removeEventListener('mousedown', handleMouseDown); };
  }, [showSelector]);

  // Close selector on Escape
  useEffect(() => {
    if (!showSelector) return;

    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setShowSelector(false);
      }
    };

    document.addEventListener('keydown', handleKeyDown);
    return () => { document.removeEventListener('keydown', handleKeyDown); };
  }, [showSelector]);

  // Display text priority: alias > first resolved title > target
  const displayText = alias || metadata[0]?.title || target;

  const isMultiNote = metadata.length > 1;

  /** Builds WikiLinkTarget from this component's props. */
  const buildClickTarget = useCallback(
    (selectedNoteId?: string): WikiLinkTarget => ({ target, alias: alias || undefined, selectedNoteId }),
    [target, alias]
  );

  // Click handler: single note = navigate, multi-note = toggle selector
  const handleClick = useCallback((e: MouseEvent<HTMLSpanElement>) => {
    e.preventDefault();
    if (!onWikiLinkClick) return;

    if (isMultiNote) {
      setShowSelector(prev => !prev);
    } else if (metadata.length === 1) {
      onWikiLinkClick(buildClickTarget(metadata[0].id));
    } else {
      // broken or loading: still fire click without selectedNoteId
      onWikiLinkClick(buildClickTarget());
    }
  }, [onWikiLinkClick, isMultiNote, metadata, buildClickTarget]);

  // Selector item click handler
  const handleSelectorItemClick = useCallback((item: WikiLinkMetadata) => {
    if (onWikiLinkClick) {
      onWikiLinkClick(buildClickTarget(item.id));
    }
    setShowSelector(false);
  }, [onWikiLinkClick, buildClickTarget]);

  return (
    <span
      ref={containerRef}
      className={`wikiLink ${state}`}
      onClick={handleClick}
      contentEditable={false}
    >
      {displayText}
      {state === 'broken' && ' (create)'}
      {isMultiNote && state === 'resolved' && (
        <WikiLinkHasMultipleTargetNotesIcon
          targetCount={metadata.length}
          size={14}
          className="wikiLinkMultiIcon"
        />
      )}
      {showSelector && isMultiNote && (
        <span className="wikiLinkSelector">
          {metadata.map(item => (
            <span
              key={item.id}
              className="wikiLinkSelectorItem"
              onClick={(e) => {
                e.stopPropagation();
                handleSelectorItemClick(item);
              }}
            >
              {item.title} ({item.vaultName})
            </span>
          ))}
        </span>
      )}
    </span>
  );
}
