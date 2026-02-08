import { DevThorgServerClient } from '../DevThorgServerClient';
import { SseTriggerTestEventRequest, SseTriggerTestEventResponse } from '../data';
import { ThorgServerClientL0 } from './ThorgServerClientImpl';

/** Implementation of development operations client. */
export class DevThorgServerClientImpl implements DevThorgServerClient {
  constructor(private readonly l0Client: ThorgServerClientL0) {}

  async benchmarkTurnaround(charCount: number): Promise<string> {
    return await this.l0Client.getCallWithRequest<string>(
      `dev/benchmark-turnaround?charCount=${encodeURIComponent(charCount.toString())}`
    );
  }

  async triggerTestEvent(request: SseTriggerTestEventRequest): Promise<SseTriggerTestEventResponse> {
    return await this.l0Client.postCallWithRequest<SseTriggerTestEventResponse>(
      'dev/sse-trigger-test-event',
      request
    );
  }
}
