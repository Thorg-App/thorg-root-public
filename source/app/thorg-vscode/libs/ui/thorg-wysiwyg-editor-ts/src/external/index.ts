/**
 * Public API barrel for thorg-wysiwyg-editor-ts.
 *
 * This is the single entry point for library consumers. Everything
 * exported here is the public contract; everything else is internal.
 */

// Main component
export { ThorgMarkdownEditor } from './ThorgMarkdownEditor.tsx';
export type { ThorgEditorProps, UserEdit } from './ThorgMarkdownEditor.tsx';

// Consumer-facing types and configuration (re-exported from thorg-core-data-only-ts)
export type {
  AliasPosition,
  EditorTheme,
  WikiLinkConfig,
  WikiLinkTarget,
  WikiLinkMetadata,
  NoteContent,
  TransclusionNote,
  WikiLinkResolver,
} from '@thorg/core-data-only';

export { DEFAULT_WIKI_LINK_CONFIG } from '@thorg/core-data-only';
