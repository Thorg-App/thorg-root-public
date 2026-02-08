import type { Meta, StoryObj } from '@storybook/react';
import { QuickQueryResultsList } from './QuickQueryResultsList';
import { MatchedNotePreview } from '@thorg/core-shared';
import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';

// Sample search results
const md = '# Heading\n\n- Item 1\n- Item 2\n\nThis is a paragraph with **bold** text.';
const mockNotes: MatchedNotePreview[] = [
  {
    preview: {
      id: 'note-1',
      name: 'meeting-notes',
      vault: 'work',
      title: 'Team Meeting Notes',
      description: 'Notes from our weekly team sync discussing project roadmap and upcoming features.',
      truncatedMarkdown: md,
      parentIds: [],
    },
    matchScore: { score: 0.95, matchType: 'SEARCH_KEYWORD' },
  },
  {
    preview: {
      id: 'note-2',
      name: 'project-ideas',
      vault: 'personal',
      title: 'Project Ideas for 2023',
      description: 'A collection of project ideas I want to work on this year.',
      truncatedMarkdown: md,
      parentIds: [],
    },
    matchScore: { score: 0.85, matchType: 'SEARCH_KEYWORD' },
  },
  {
    preview: {
      id: 'note-3',
      name: 'reading-list',
      vault: 'personal',
      title: 'Books to Read',
      description: 'My reading list for the next few months, including technical books and fiction.',
      truncatedMarkdown: md,
      parentIds: [],
    },
    matchScore: { score: 0.75, matchType: 'SEARCH_KEYWORD' },
  },
  {
    preview: {
      id: 'note-4',
      name: 'recipes',
      vault: 'personal',
      title: 'Favorite Recipes',
      description: 'Collection of my favorite recipes for quick reference.',
      truncatedMarkdown: md,
      parentIds: [],
    },
    matchScore: { score: 0.65, matchType: 'SEARCH_KEYWORD' },
  },
  {
    preview: {
      id: 'note-5',
      name: 'journal',
      vault: 'personal',
      title: 'Daily Journal',
      description: 'My personal journal entries and reflections.',
      truncatedMarkdown: md,
      parentIds: [],
    },
    matchScore: { score: 0.55, matchType: 'SEARCH_KEYWORD' },
  },
];

const meta: Meta<typeof QuickQueryResultsList> = {
  title: 'ThorgPresentation/Components/QuickQueryView/QuickQueryResultsList',
  component: QuickQueryResultsList,
  parameters: {
    layout: 'centered',
  },
  tags: ['autodocs'],
  argTypes: {
    onResultSelect: { action: 'result selected' },
  },
};

export default meta;

type Story = StoryObj<typeof QuickQueryResultsList>;

export const WithResults: Story = {
  args: {
    results: mockNotes,
    highlightedIndex: 1, // Second item highlighted
    onResultSelect: (note) => console.log('Selected note:', note),
    theme: mockLightTheme,
  },
};

export const NoHighlight: Story = {
  args: {
    results: mockNotes,
    highlightedIndex: -1, // No item highlighted
    onResultSelect: (note) => console.log('Selected note:', note),
    theme: mockLightTheme,
  },
};

export const EmptyResults: Story = {
  args: {
    results: [],
    highlightedIndex: -1,
    onResultSelect: (note) => console.log('Selected note:', note),
    theme: mockLightTheme,
  },
};

export const DarkTheme: Story = {
  args: {
    results: mockNotes,
    highlightedIndex: 0, // First item highlighted
    onResultSelect: (note) => console.log('Selected note:', note),
    theme: mockDarkTheme,
  },
};
