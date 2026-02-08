import type { Meta, StoryObj } from '@storybook/react';
import { QuickSearchView, QuickSearchViewProps } from './QuickSearchView';
import { mockDarkTheme, mockLightTheme } from 'thorg_thorg-ui-test-tools';
import { EditorActions, MatchedNotePreview } from '@thorg/core-shared';
import { MockThorgLightClient } from '../../storybookUtil'; // Added OutFactory, VSCodeOutFactory

// --- Mock Data and Mocks ---
const mockNotes: MatchedNotePreview[] = [
  {
    preview: {
      id: 'note-1',
      name: 'story-note-1',
      vault: 'stories',
      title: 'First Storybook Note',
      truncatedMarkdown: 'Content 1',
      description: 'A note for testing stories.',
      parentIds: [],
    },
    matchScore: { score: 0.9, matchType: 'SEARCH_KEYWORD' },
  },
  {
    preview: {
      id: 'note-2',
      name: 'story-note-2',
      vault: 'stories',
      title: 'Second Note for Stories',
      truncatedMarkdown: 'Content 2',
      description: 'Another note, with more details for filtering.',
      parentIds: [],
    },
    matchScore: { score: 0.8, matchType: 'SEARCH_KEYWORD' },
  },
  {
    preview: {
      id: 'note-3',
      name: 'project-alpha',
      vault: 'work',
      title: 'Project Alpha Planning',
      truncatedMarkdown: 'Content 3',
      description: 'Initial planning for Project Alpha.',
      parentIds: [],
    },
    matchScore: { score: 0.7, matchType: 'SEARCH_KEYWORD' },
  },
];

const mockEditorActions: EditorActions = {
  openNoteInEditor: (note) => {
    console.log('Storybook Mock (QuickSearchView): openNoteInEditor called for', note.preview.name);
    // import { action } from '@storybook/addon-actions'; // If you want to use addon
    // action('openNoteInEditor')(note);
  },
  openNote: (note) => {
    console.log('Storybook Mock (QuickSearchView): openNote called for', note.name);
  },
};

const meta: Meta<typeof QuickSearchView> = {
  title: 'ThorgPresentation/Components/QuickSearchView',
  component: QuickSearchView,
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component:
          'This component is meant to power quick search view. [QuickSearchView](thorg://notes/j0xhhf2p66bhgxnxhh3ndmg)',
      },
    },
  },
  tags: ['autodocs'],
  argTypes: {
    editorActions: { control: false }, // It's an object
    initialSearchQuery: { control: 'text' },
    placeholderText: { control: 'text' },
    maxResults: { control: 'number' },
    searchDebounceTimeInMs: { control: 'number' },
    // thorgLightClient is complex, will be provided directly in args
  },
};

export default meta;

type Story = StoryObj<typeof QuickSearchView>;

const defaultArgs: Partial<QuickSearchViewProps> = {
  editorActions: mockEditorActions,
  placeholderText: 'Search your Thorg notes...',
  maxResults: 10,
};

export const DefaultLightTheme: Story = {
  args: {
    ...defaultArgs,
    theme: mockLightTheme,
    thorgLightClient: new MockThorgLightClient(mockNotes),
  },
};

export const DefaultDarkTheme: Story = {
  args: {
    ...defaultArgs,
    theme: mockDarkTheme,
    thorgLightClient: new MockThorgLightClient(mockNotes),
  },
};

export const WithInitialQuery: Story = {
  args: {
    ...defaultArgs,
    theme: mockLightTheme,
    thorgLightClient: new MockThorgLightClient(mockNotes),
    initialSearchQuery: 'second',
  },
};

export const EmptyResults: Story = {
  args: {
    ...defaultArgs,
    theme: mockLightTheme,
    thorgLightClient: new MockThorgLightClient([]), // Client returns no notes
    initialSearchQuery: 'nonexistent',
  },
};

export const ErrorState: Story = {
  args: {
    ...defaultArgs,
    theme: mockLightTheme,
    thorgLightClient: new MockThorgLightClient(mockNotes, true), // Simulate error
    initialSearchQuery: 'trysearch',
  },
};
