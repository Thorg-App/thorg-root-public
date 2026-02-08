import type { WikiLinkTarget, WikiLinkMetadata, TransclusionNote, WikiLinkResolver, NotePath } from '@thorg/core-data-only';
import { DEV_NOTES } from './DevNotes';
import type { DevNote } from './DevNotes';

// Re-export data layer for existing consumers
export { DEV_NOTES, DEV_CURRENT_NOTE_ID, findNoteById } from './DevNotes';
export type { DevNote } from './DevNotes';
export { HTML_ELEMENTS_TEST_CONTENT } from './DevNotes';

/**
 * Mock implementation of WikiLinkResolver for development testing.
 */
export class DevWikiResolver implements WikiLinkResolver {
  async getMetadataForWikiLink(wikiLinkTarget: WikiLinkTarget): Promise<readonly WikiLinkMetadata[]> {
    const notes = DEV_NOTES[wikiLinkTarget.target];
    if (!notes) return [];
    return notes.map(note => this.toMetadata(note));
  }

  async getTransclusionContent(wikiLinkTarget: WikiLinkTarget): Promise<readonly TransclusionNote[]> {
    const notes = DEV_NOTES[wikiLinkTarget.target];
    if (!notes) return [];
    return notes.map(note => ({
      metadata: this.toMetadata(note),
      content: {
        rawMarkdownWithoutFrontmatter: note.content,
        vaultName: note.vaultName,
      },
    }));
  }

  private toMetadata(note: DevNote): WikiLinkMetadata {
    return { title: note.title, id: note.id, vaultName: note.vaultName, path: note.path as NotePath };
  }
}
