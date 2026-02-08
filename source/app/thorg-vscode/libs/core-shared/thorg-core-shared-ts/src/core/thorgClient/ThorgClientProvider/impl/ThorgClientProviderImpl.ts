import { ThorgServerClient } from '../../ThorgServerClient';
import { ThorgClientProvider } from '../ThorgClientProvider';

export class ThorgClientProviderImpl implements ThorgClientProvider {
  private readonly clientPromise: Promise<ThorgServerClient>;
  private client: ThorgServerClient | null = null;
  private resolveClient?: (client: ThorgServerClient) => void;

  constructor() {
    // Create the deferred promise
    this.clientPromise = new Promise<ThorgServerClient>((resolve) => {
      this.resolveClient = resolve;
    });
  }

  isClientReady(): boolean {
    return Boolean(this.client);
  }

  getClientOrThrow(): ThorgServerClient {
    if (this.client) {
      return this.client;
    } else {
      throw Error('Thorg client is not set yet.');
    }
  }

  getClient(): Promise<ThorgServerClient> {
    return this.clientPromise;
  }

  setServerClient(thorgServerClient: ThorgServerClient): void {
    if (this.isClientReady()) {
      throw new Error('Server client has already been set');
    }
    if (!this.resolveClient) {
      throw new Error('Resolver not initialized - this should never happen');
    }
    this.client = thorgServerClient;
    this.resolveClient(thorgServerClient);
  }
}
