import type { Meta, StoryObj } from '@storybook/react';
import { QuickQueryView } from './QuickQueryView';
import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';
import { EditorActions, MatchedNotePreview } from '@thorg/core-shared';

// Mock data for search results
const mockNotes: MatchedNotePreview[] = [
  {
    preview: {
      id: 'note-1',
      name: 'note.name',
      vault: 'vault-name',
      title: 'Note Title',
      truncatedMarkdown: 'Markdown content',
      description: 'Description Value',
      parentIds: [],
    },
    matchScore: { score: 0.95, matchType: 'SEARCH_KEYWORD' },
  },
  {
    preview: {
      id: 'note-2',
      name: 'meeting-notes',
      vault: 'work',
      title: 'Team Meeting Notes',
      truncatedMarkdown: 'markdown content here',
      description: 'Notes from our weekly team sync discussing project roadmap and upcoming features.',
      parentIds: [],
    },
    matchScore: { score: 0.95, matchType: 'SEARCH_KEYWORD' },
  },
  {
    preview: {
      id: 'note-3',
      name: 'some-much-longer-name.it-has-an-ancestor.and-great-grandparent.and-grandparent.and-parent.finally-the-note-name-project-ideas',
      vault: 'personal',
      title: 'Project Ideas for 2023',
      truncatedMarkdown: 'markdown content here',
      description: 'A collection of project ideas I want to work on this year.',
      parentIds: [],
    },
    matchScore: { score: 0.85, matchType: 'SEARCH_KEYWORD' },
  },
  {
    preview: {
      id: 'note-4',
      name: 'reading-list',
      vault: 'personal',
      title: 'Books to Read',
      truncatedMarkdown: 'markdown content here',
      description: 'My reading list for the next few months, including technical books and fiction.',
      parentIds: [],
    },
    matchScore: { score: 0.75, matchType: 'SEARCH_KEYWORD' },
  },
];

// Mock search function
const mockSearchFunction = async (query: string): Promise<MatchedNotePreview[]> => {
  // Simulate API delay
  await new Promise((resolve) => setTimeout(resolve, 500));

  if (!query.trim()) {
    return [];
  }

  // Filter mock notes based on query
  return mockNotes.filter(
    (note) =>
      note.preview.title.toLowerCase().includes(query.toLowerCase()) ||
      note.preview.name.toLowerCase().includes(query.toLowerCase()) ||
      note.preview.description?.toLowerCase().includes(query.toLowerCase())
  );
};

const mockEditorActions: EditorActions = {
  openNoteInEditor: (note) => {
    console.log('Storybook Mock (QuickQueryView): openNoteInEditor called for', note.preview.name);
    // import { action } from '@storybook/addon-actions'; // If you want to use addon
    // action('openNoteInEditor')(note);
  },
  openNote: (note) => {
    console.log('Storybook Mock (QuickQueryView): openNote called for', note.name);
  },
};

const meta: Meta<typeof QuickQueryView> = {
  title: 'ThorgPresentation/Components/QuickQueryView',
  component: QuickQueryView,
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component:
          'This component is meant to power quick query views such as quick search and quick look up. [QuickQueryView](thorg://notes/1ik7uzrefhheh8n3n6dorxp)',
      },
    },
  },
  tags: ['autodocs'],
  argTypes: {
    onQuerySubmit: { action: 'querySubmitted' },
    editorActions: { control: false }, // It's an object, so no direct control
  },
};

export default meta;

type Story = StoryObj<typeof QuickQueryView>;

/**
 * Default story with light theme
 */
export const Default: Story = {
  args: {
    theme: mockLightTheme,
    onQuerySubmit: mockSearchFunction,
    editorActions: mockEditorActions,
    placeholderText: 'Search for notes...',
  },
};

/**
 * Dark theme version
 */
export const DarkTheme: Story = {
  args: {
    theme: mockDarkTheme,
    onQuerySubmit: mockSearchFunction,
    editorActions: mockEditorActions,
    placeholderText: 'Search for notes...',
  },
};

/**
 * Dark theme version
 */
export const DarkThemeWithQuery: Story = {
  args: {
    theme: mockDarkTheme,
    initialSearchQuery: 'project',
    onQuerySubmit: mockSearchFunction,
    editorActions: mockEditorActions,
    placeholderText: 'Search for notes...',
  },
};

/**
 * With initial search query
 */
export const WithInitialQuery: Story = {
  args: {
    theme: mockLightTheme,
    initialSearchQuery: 'project',
    onQuerySubmit: mockSearchFunction,
    editorActions: mockEditorActions,
  },
};
