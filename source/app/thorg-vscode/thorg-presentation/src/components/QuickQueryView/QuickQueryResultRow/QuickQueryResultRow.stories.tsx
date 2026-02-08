import type { Meta, StoryObj } from '@storybook/react';
import { QuickQueryResultRow } from './QuickQueryResultRow';
import { MatchedNotePreview } from '@thorg/core-shared';
import { mockLightTheme, mockDarkTheme } from 'thorg_thorg-ui-test-tools';

const md = '# Heading\n\n- Item 1\n- Item 2\n\nThis is a paragraph with **bold** text.';

const sampleNote: MatchedNotePreview = {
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
};

const sampleNoteNoDescription: MatchedNotePreview = {
  preview: {
    id: 'note-2',
    name: 'task-list',
    vault: 'personal',
    description: null,
    title: 'Tasks for Today',
    truncatedMarkdown: md,
    parentIds: [],
  },
  matchScore: { score: 0.85, matchType: 'SEARCH_KEYWORD' },
};

const meta: Meta<typeof QuickQueryResultRow> = {
  title: 'ThorgPresentation/Components/QuickQueryView/QuickQueryResultRow',
  component: QuickQueryResultRow,
  parameters: {
    layout: 'centered',
  },
  tags: ['autodocs'],
  argTypes: {
    onSelect: { action: 'row selected' },
  },
};

export default meta;

type Story = StoryObj<typeof QuickQueryResultRow>;

export const Default: Story = {
  args: {
    matched: sampleNote,
    isHighlighted: false,
    theme: mockLightTheme,
    onSelect: () => console.log('Row selected'),
  },
};

export const Highlighted: Story = {
  args: {
    matched: sampleNote,
    isHighlighted: true,
    theme: mockLightTheme,
    onSelect: () => console.log('Row selected'),
  },
};

export const NoDescription: Story = {
  args: {
    matched: sampleNoteNoDescription,
    isHighlighted: false,
    theme: mockLightTheme,
    onSelect: () => console.log('Row selected'),
  },
};

export const DarkTheme: Story = {
  args: {
    matched: sampleNote,
    isHighlighted: false,
    theme: mockDarkTheme,
    onSelect: () => console.log('Row selected'),
  },
};

export const DarkThemeHighlighted: Story = {
  args: {
    matched: sampleNote,
    isHighlighted: true,
    theme: mockDarkTheme,
    onSelect: () => console.log('Row selected'),
  },
};
