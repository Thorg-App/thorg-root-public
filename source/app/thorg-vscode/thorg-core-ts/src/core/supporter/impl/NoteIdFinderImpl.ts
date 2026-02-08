import { ThorgClientProvider } from '@thorg/core-shared';
import { NoteIdFindResult } from '../data/NoteIdFindResult';
import { NoteIdFinder } from '../NoteIdFinder';

export class NoteIdFinderImpl implements NoteIdFinder {
  constructor(private readonly thorgClientProvider: ThorgClientProvider) {}

  async getNoteIdOrNullForPath(path: string | null): Promise<NoteIdFindResult> {
    if (!path) {
      return {
        id: null,
      };
    }

    // Quick check to limit the calls to server
    if (!path.endsWith('.md')) {
      return {
        id: null,
      };
    }

    const client = await this.thorgClientProvider.getClient();
    const response = await client.getNoteIdByPathOrNull(path);

    return {
      id: response.id,
    };
  }
}
