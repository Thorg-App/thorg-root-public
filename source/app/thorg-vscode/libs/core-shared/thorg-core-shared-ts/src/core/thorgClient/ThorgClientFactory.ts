import { OutFactory } from '../logging';
import { ThorgServerClient } from './ThorgServerClient';
import { ThorgServerClientL0Impl, ThorgServerClientL1Impl } from './impl';
import { ServerBaseUrl } from '../util';

/** Responsible for creation of {@link ThorgServerClient} */
export class ThorgClientFactory {
  constructor(private readonly outFactory: OutFactory) {}

  public createClientForLocal(port: number): ThorgServerClient {
    const baseUrl = `http://localhost:${port}/` as ServerBaseUrl;

    const l0Client = new ThorgServerClientL0Impl(baseUrl, this.outFactory);
    return new ThorgServerClientL1Impl(l0Client, this.outFactory);
  }

  public createClientWithBaseUrl(baseUrl: ServerBaseUrl): ThorgServerClient {
    const l0Client = new ThorgServerClientL0Impl(baseUrl, this.outFactory);
    return new ThorgServerClientL1Impl(l0Client, this.outFactory);
  }
}
