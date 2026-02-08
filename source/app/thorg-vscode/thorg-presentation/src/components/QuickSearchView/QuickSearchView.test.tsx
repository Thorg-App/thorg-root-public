import * as React from 'react';
import { render } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { QuickSearchView, QuickSearchViewProps } from './QuickSearchView';
import { mockLightTheme } from 'thorg_thorg-ui-test-tools';
import { EditorActions, MatchedNotePreview, ThorgLightClient } from '@thorg/core-shared';
import { QuickQueryView } from '../QuickQueryView';

// Mock QuickQueryView to simplify testing QuickSearchView's orchestration logic
vi.mock('../QuickQueryView', () => ({
  QuickQueryView: vi.fn(({ onQuerySubmit, editorActions, initialSearchQuery, placeholderText }) => (
    <div>
      <input
        data-testid="mock-quickquery-input"
        defaultValue={initialSearchQuery || ''}
        placeholder={placeholderText}
        onChange={(e) => {
          // Simulate onQuerySubmit being called, e.g., after a debounce
          // For direct testing, we might call onQuerySubmit from the test itself
        }}
      />
      <button data-testid="mock-submit-query" onClick={() => onQuerySubmit('test query from mock')}>
        Submit
      </button>
      <button
        data-testid="mock-select-result"
        onClick={() =>
          editorActions.openNoteInEditor({
            note: { name: 'mock-selected', vault: 'mock', title: 'Mock Selected', md: '' },
            matchScore: null,
          })
        }
      >
        Select Result
      </button>
      <div>Mocked QuickQueryView</div>
    </div>
  )),
}));

// Mock ThorgLightClient
const mockSearchNotes = vi.fn();
const mockThorgLightClient = {
  searchNotes: mockSearchNotes,
} as unknown as ThorgLightClient; // Cast to satisfy type, only mocking used method

const mockNote: MatchedNotePreview = {
  preview: {
    id: 'test-note-id',
    name: 'test-note',
    vault: 'test-vault',
    title: 'Test Note',
    truncatedMarkdown: 'Test md',
    description: 'A test note',
    parentIds: [],
  },
  matchScore: { score: 1, matchType: 'EXACT' },
};

describe('QuickSearchView', () => {
  let defaultProps: QuickSearchViewProps;
  let mockEditorActions: EditorActions;

  beforeEach(() => {
    vi.clearAllMocks();
    mockEditorActions = {
      openNoteInEditor: vi.fn(),
      openNote: vi.fn(),
    };
    defaultProps = {
      thorgLightClient: mockThorgLightClient,
      editorActions: mockEditorActions,
      theme: mockLightTheme,
      placeholderText: 'Search here...',
      maxResults: 20,
    };
    mockSearchNotes.mockResolvedValue([mockNote]); // Default mock response
  });

  it('renders QuickQueryView with initial props', () => {
    render(<QuickSearchView {...defaultProps} initialSearchQuery="initial" />);

    expect(QuickQueryView).toHaveBeenCalledWith(
      expect.objectContaining({
        theme: mockLightTheme,
        initialSearchQuery: 'initial',
        placeholderText: 'Search here...',
        editorActions: mockEditorActions,
        // onQuerySubmit is a function, harder to match directly
        // but we can check its behavior
      }),
      {} // Second argument for context, usually empty for functional components
    );
  });

  it('calls thorgLightClient.searchNotes when QuickQueryView submits a query', async () => {
    // To test the onQuerySubmit prop of QuickQueryView, we need to get a reference to it.
    // The mock for QuickQueryView calls onQuerySubmit when the "mock-submit-query" button is clicked.
    render(<QuickSearchView {...defaultProps} />);

    // Simulate QuickQueryView invoking its onQuerySubmit prop
    // Get the onQuerySubmit function passed to the mocked QuickQueryView
    const quickQueryViewProps = (QuickQueryView as ReturnType<typeof vi.fn>).mock.calls[0][0];

    const testQuery = 'my search';
    await quickQueryViewProps.onQuerySubmit(testQuery);

    expect(mockSearchNotes).toHaveBeenCalledWith({
      maxResultCount: 20,
      noteNameTruncationMaxLength: 50,
      searchString: 'my search',
    });
  });

  it('passes editorActions to QuickQueryView', () => {
    // Render with mock editor actions
    render(<QuickSearchView {...defaultProps} />);

    // Get the props passed to the mocked QuickQueryView
    const quickQueryViewProps = (QuickQueryView as ReturnType<typeof vi.fn>).mock.calls[0][0];

    // Simulate selection of a note
    const selectedNote: MatchedNotePreview = {
      preview: {
        id: 'selected-id',
        name: 'selected',
        vault: 'v',
        title: 'T',
        truncatedMarkdown: '',
        description: 'desc-val',
        parentIds: [],
      },
      matchScore: null,
    };
    quickQueryViewProps.editorActions.openNoteInEditor(selectedNote);

    // Verify the mock editor actions were used
    expect(mockEditorActions.openNoteInEditor).toHaveBeenCalledWith(selectedNote);
  });

  it('uses default debounce time and placeholder if not provided', () => {
    const { searchDebounceTimeInMs, placeholderText, ...restProps } = defaultProps;
    render(<QuickSearchView {...restProps} />);
    expect(QuickQueryView).toHaveBeenCalledWith(
      expect.objectContaining({
        searchDebounceTimeInMs: expect.any(Number), // Check that it gets a default
        placeholderText: 'Search notes...', // Default from QuickSearchView
      }),
      {}
    );
  });
});
