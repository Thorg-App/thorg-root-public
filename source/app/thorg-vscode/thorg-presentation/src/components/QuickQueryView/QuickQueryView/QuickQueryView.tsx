import React, { useState, useCallback } from 'react'; // Import useCallback
import type { ThemeProperties } from '@thorg/core-data-only';
import { QuickQueryTextInput } from '../QuickQueryTextInput';
import { QuickQueryResultsList } from '../QuickQueryResultsList';
import { EditorActions, MatchedNotePreview } from '@thorg/core-shared';
import styles from './QuickQueryView.module.css';
import { QuickQueryViewConstants } from '../QuickQueryViewConstants';

export interface QuickQueryViewProps {
  onQuerySubmit: (query: string) => Promise<MatchedNotePreview[]>;
  editorActions: EditorActions;
  theme: ThemeProperties;
  initialSearchQuery?: string;
  searchDebounceTimeInMs?: number;
  placeholderText?: string;
}

/**
 * @AnchorPoint("anchor_point.CxRQ74Nat3jVPoaxyXTisj6p")
 *  */
export const QuickQueryView: React.FC<QuickQueryViewProps> = ({
  onQuerySubmit,
  editorActions,
  theme,
  initialSearchQuery = '',
  searchDebounceTimeInMs = QuickQueryViewConstants.DEBOUNCE_TIME_QUICK_QUERY_INPUT_MILLIS,
  placeholderText = 'Search for notes...',
}) => {
  const [searchQuery, setSearchQuery] = useState(initialSearchQuery);
  const [searchResults, setSearchResults] = useState<MatchedNotePreview[]>([]);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<Error | null>(null);
  const [highlightedIndex, setHighlightedIndex] = useState(-1);

  const activeDescendantId =
    highlightedIndex >= 0 && searchResults[highlightedIndex]
      ? `quick-search-result-${highlightedIndex}`
      : undefined;

  const handleSearchSubmit = useCallback(
    async (query: string) => {
      if (!query.trim()) {
        setSearchResults([]);
        setIsLoading(false);
        setError(null);
        setHighlightedIndex(-1);
        return;
      }

      setIsLoading(true);
      setError(null);

      try {
        const results = await onQuerySubmit(query);
        setSearchResults(results);
        setHighlightedIndex(results.length > 0 ? 0 : -1);
      } catch (err) {
        setError(err instanceof Error ? err : new Error('An unknown error occurred'));
        setSearchResults([]);
        setHighlightedIndex(-1);
      } finally {
        setIsLoading(false);
      }
    },
    [onQuerySubmit]
  ); // Dependency: onQuerySubmit prop

  const handleArrowDown = useCallback(() => {
    setHighlightedIndex((prevIndex) => {
      // Access searchResults from the closure of useCallback.
      // This means searchResults needs to be in the dependency array.
      if (searchResults.length === 0) {
        return -1;
      } // Or prevIndex if no change desired
      const nextIndex = prevIndex + 1;
      return nextIndex >= searchResults.length ? 0 : nextIndex;
    });
  }, [searchResults]); // Dependency: searchResults state

  const handleArrowUp = useCallback(() => {
    setHighlightedIndex((prevIndex) => {
      if (searchResults.length === 0) {
        return -1;
      } // Or prevIndex
      const nextIndex = prevIndex - 1;
      return nextIndex < 0 ? searchResults.length - 1 : nextIndex;
    });
  }, [searchResults]); // Dependency: searchResults state

  const handleEnterPress = useCallback(() => {
    if (highlightedIndex >= 0 && highlightedIndex < searchResults.length) {
      editorActions.openNoteInEditor(searchResults[highlightedIndex]);
    }
  }, [highlightedIndex, searchResults, editorActions]); // Dependencies

  // Effect to handle initial search query if provided
  // This ensures that if QuickQueryTextInput doesn't trigger onDebouncedChange on mount
  // for an initial value, the search still happens.
  // If QuickQueryTextInput *does* trigger it, this might be redundant but should be safe
  // if handleSearchSubmit is idempotent for the same query.
  // Using a flag to ensure it only runs once for the initial query.
  const [initialQueryProcessed, setInitialQueryProcessed] = useState(false);
  React.useEffect(() => {
    if (initialSearchQuery && !initialQueryProcessed && searchQuery === initialSearchQuery) {
      // Check searchQuery === initialSearchQuery to ensure it hasn't been changed by user yet
      handleSearchSubmit(initialSearchQuery);
      setInitialQueryProcessed(true);
    }
  }, [initialSearchQuery, searchQuery, handleSearchSubmit, initialQueryProcessed]);

  return (
    <div
      className={styles.container}
      style={{
        backgroundColor: theme.core.backgroundColor,
        color: theme.core.textColor,
        fontFamily: theme.typography.fontFamily,
        padding: theme.spacing.xLarge,
        gap: theme.spacing.medium,
      }}
    >
      <QuickQueryTextInput
        value={searchQuery}
        onChange={setSearchQuery} // setSearchQuery from useState is stable
        onDebouncedChange={handleSearchSubmit} // Now memoized
        onEnterPress={handleEnterPress} // Now memoized
        onArrowUp={handleArrowUp} // Now memoized
        onArrowDown={handleArrowDown} // Now memoized
        placeholder={placeholderText}
        autoFocus={true}
        debounceTimeInMs={searchDebounceTimeInMs}
        theme={theme}
        activeDescendantId={activeDescendantId}
      />

      {isLoading && (
        <div
          className={styles.status}
          style={{
            padding: theme.spacing.xLarge,
            opacity: theme.core.textOpacity.secondary,
          }}
        >
          Loading...
        </div>
      )}

      {error && (
        <div
          className={styles.error}
          style={{
            color: theme.error.color,
            borderColor: theme.error.borderColor,
            borderWidth: theme.borders.widthDefault,
            borderStyle: 'solid',
            borderRadius: theme.borders.radiusDefault,
            padding: theme.spacing.xLarge,
            marginTop: theme.spacing.medium,
          }}
        >
          Error: {error.message}
        </div>
      )}

      {!isLoading && !error && searchResults.length > 0 && (
        <QuickQueryResultsList
          results={searchResults}
          highlightedIndex={highlightedIndex}
          onResultSelect={(note) => editorActions.openNoteInEditor(note)}
          theme={theme}
        />
      )}

      {/* Optional: Display messages for no results or initial state */}
      {!isLoading && !error && searchQuery.trim() && searchResults.length === 0 && (
        <div
          className={styles.status}
          style={{
            padding: theme.spacing.xLarge,
            opacity: theme.core.textOpacity.secondary,
          }}
        >
          No results found for "{searchQuery}".
        </div>
      )}
      {!isLoading &&
        !error &&
        !searchQuery.trim() &&
        searchResults.length === 0 &&
        !initialSearchQuery && ( // Show only if no initial query was there
          <div
            className={styles.status}
            style={{
              padding: theme.spacing.xLarge,
              opacity: theme.core.textOpacity.secondary,
            }}
          >
            Type to search for notes.
          </div>
        )}
    </div>
  );
};
