import * as React from 'react';
import { EditorActions, MatchedNotePreview, ThorgLightClient } from '@thorg/core-shared';
import { QuickQueryView } from '../QuickQueryView';
import { QuickQueryViewConstants } from '../QuickQueryView/QuickQueryViewConstants';
import type { ThemeProperties } from '@thorg/core-data-only';
import { ThorgPresentationConstants } from '../../ThorgPresentationConstants';

export interface QuickSearchViewProps {
  /**
   * An instance of ThorgLightClient to perform search operations.
   * This is injected from a higher level.
   */
  readonly thorgLightClient: ThorgLightClient;

  /**
   * Editor actions interface used to open notes in the editor when selected.
   */
  readonly editorActions: EditorActions;

  /**
   * The theme properties to style the component and its children.
   */
  readonly theme: ThemeProperties;

  /**
   * Optional initial search query to populate the input and trigger an initial search.
   */
  readonly initialSearchQuery?: string;

  /**
   * Optional debounce time in milliseconds for the search input.
   * Defaults to QuickQueryViewConstants.DEBOUNCE_TIME_QUICK_QUERY_INPUT_MILLIS.
   */
  readonly searchDebounceTimeInMs?: number;

  /**
   * Optional placeholder text for the search input.
   */
  readonly placeholderText?: string;

  /**
   * Optional maximum number of results to fetch.
   *
   * Defaults to {@link ThorgPresentationConstants.QUICK_SEARCH_DEFAULT_MAX_RESULTS}.
   */
  readonly maxResults?: number;
}

/**
 * @AnchorPoint("anchor_point.BTAKfUbvaZmsIqpAN4MHu8w4")
 *  */
export const QuickSearchView: React.FC<QuickSearchViewProps> = ({
  thorgLightClient,
  editorActions,
  theme,
  initialSearchQuery,
  searchDebounceTimeInMs = QuickQueryViewConstants.DEBOUNCE_TIME_QUICK_QUERY_INPUT_MILLIS,
  placeholderText = 'Search notes...',
  maxResults = ThorgPresentationConstants.QUICK_SEARCH_DEFAULT_MAX_RESULTS,
}) => {
  /**
   * Handles the search query submission.
   * This function is passed to QuickQueryView's onQuerySubmit prop.
   * It uses the injected thorgLightClient to fetch search results.
   * @param query The search query string.
   * @returns A promise that resolves to an array of MatchedNote.
   */
  const handleQuerySubmit = async (query: string): Promise<MatchedNotePreview[]> => {
    // Note: The current QuickSearchProvider in the VSCode layer uses
    // ThorgLightClient.searchNotes with an optional hoursAgoUpdatedDateFilter.
    // This generic QuickSearchView will not include that filter by default.
    // If specific filtered views are needed, they could wrap this component, or
    // this component could be extended with more filter props in the future.
    const response = await thorgLightClient.searchNotes({
      searchString: query,
      maxResultCount: maxResults,
      // TODO: for now setting some value that will make it obvious things are being truncated.
      // This should be configurable in the future, if this component is used.
      noteNameTruncationMaxLength: 50,
    });
    return response.previews;
  };

  return (
    <QuickQueryView
      onQuerySubmit={handleQuerySubmit}
      editorActions={editorActions}
      theme={theme}
      initialSearchQuery={initialSearchQuery}
      searchDebounceTimeInMs={searchDebounceTimeInMs}
      placeholderText={placeholderText}
    />
  );
};
