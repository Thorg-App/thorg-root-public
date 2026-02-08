import React, { useRef, useEffect } from 'react';
import type { ThemeProperties } from '@thorg/core-data-only';
import { QuickQueryResultRow } from '../QuickQueryResultRow/QuickQueryResultRow';
import { MatchedNotePreview } from '@thorg/core-shared'; // Import directly from thorg-core-shared-ts
import styles from './QuickQueryResultsList.module.css';

export interface QuickQueryResultsListProps {
  results: MatchedNotePreview[];
  highlightedIndex: number;
  onResultSelect: (note: MatchedNotePreview) => void;
  theme: ThemeProperties;
}

/**
 * Component that renders a list of search results
 */
export const QuickQueryResultsList: React.FC<QuickQueryResultsListProps> = ({
  results,
  highlightedIndex,
  onResultSelect,
  theme,
}) => {
  const listRef = useRef<HTMLDivElement>(null);
  const highlightedRef = useRef<HTMLDivElement>(null);

  // Scroll the highlighted item into view when it changes
  useEffect(() => {
    if (highlightedRef.current && listRef.current) {
      highlightedRef.current.scrollIntoView({
        behavior: 'smooth',
        block: 'nearest',
      });
    }
  }, [highlightedIndex]);

  return (
    <div
      className={styles.list}
      style={{
        backgroundColor: theme.core.backgroundColor,
        borderColor: theme.core.borderColor,
        borderWidth: theme.borders.widthDefault,
        borderStyle: 'solid',
        borderRadius: theme.borders.radiusDefault,
        maxHeight: theme.input.resultsListMaxHeight,
      }}
      ref={listRef}
      id="quick-search-results-list"
      role="listbox"
    >
      {results.length === 0 ? (
        <div
          className={styles.noResults}
          style={{
            padding: theme.spacing.xLarge,
            opacity: theme.core.textOpacity.secondary,
            color: theme.core.textColor,
            fontFamily: theme.typography.fontFamily,
          }}
        >
          No results found
        </div>
      ) : (
        results.map((note, index) => (
          <div
            key={`${note.preview.vault}-${note.preview.name}`}
            ref={index === highlightedIndex ? highlightedRef : null}
            id={`quick-search-result-${index}`}
          >
            <QuickQueryResultRow
              matched={note}
              isHighlighted={index === highlightedIndex}
              theme={theme}
              onSelect={() => onResultSelect(note)}
            />
          </div>
        ))
      )}
    </div>
  );
};
