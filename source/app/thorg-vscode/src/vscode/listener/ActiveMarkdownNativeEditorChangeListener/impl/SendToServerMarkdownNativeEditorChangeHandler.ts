import {
  MarkdownNativeEditorChangeApiRequest,
  Out,
  OutFactory,
  ThorgClientProvider,
  ValError,
} from '@thorg/core-shared';
import { ActiveMarkdownNativeEditorChangeHandler } from '../ActiveMarkdownNativeEditorChangeHandler';

/**
 * Handler that sends native editor changes to the thorg server.
 *
 * Uses fire-and-forget pattern - errors are logged but not propagated
 * to avoid disrupting the editing experience.
 */
export class SendToServerMarkdownNativeEditorChangeHandler
  implements ActiveMarkdownNativeEditorChangeHandler
{
  readonly handlerName: string = 'SendToServerMarkdownNativeEditorChangeHandler';
  private readonly out: Out;

  constructor(
    private readonly thorgClientProvider: ThorgClientProvider,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass(this.handlerName);
  }

  dispose(): void {
    // No resources to clean up
  }

  async handleChange(
    filePath: string,
    fullDocument: string,
    timestampMillis: number
  ): Promise<void> {
    try {
      const client = await this.thorgClientProvider.getClient();
      // The Kotlin type has additional methods (copy, hashCode, equals) but
      // the server only needs the data properties which are serialized to JSON.
      const request = {
        filePath,
        fullDocument,
        timestampMillis,
      } as unknown as MarkdownNativeEditorChangeApiRequest;
      await client.activeMarkdownEditorClient.sendChangeFromNative(request);
      // Fire-and-forget: no logging on success to reduce noise
    } catch (error) {
      // Fire-and-forget: log error but don't propagate
      this.out.errorNoWaiting('send_change_from_native_failed', new ValError(error));
    }
  }
}
