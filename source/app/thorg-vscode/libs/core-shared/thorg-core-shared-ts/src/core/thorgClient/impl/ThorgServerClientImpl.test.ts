import { describe, it, expect, beforeEach, vi } from 'vitest';
import { ThorgServerClientL1Impl } from './ThorgServerClientImpl';
import { Out, OutFactory } from '../../logging';

describe('ThorgServerClientL1Impl', () => {
  let client: ThorgServerClientL1Impl;
  let mockL0Client: any;
  let mockOut: Out;
  let mockOutFactory: OutFactory;

  beforeEach(() => {
    // Create mock Out instance
    mockOut = {
      debugNoWaiting: vi.fn(),
      infoNoWaiting: vi.fn(),
      errorNoWaiting: vi.fn(),
      warnNoWaiting: vi.fn(),
      dataErrorNoWaiting: vi.fn(),
    } as any;

    // Create mock OutFactory
    mockOutFactory = {
      getOutForClass: vi.fn().mockReturnValue(mockOut),
    } as any;

    // Create mock L0 client
    mockL0Client = {
      postCallWithRequest: vi.fn(),
      getCallWithRequest: vi.fn(),
      baseUrl: 'http://localhost:8080',
    } as any;

    // Create client instance
    client = new ThorgServerClientL1Impl(mockL0Client, mockOutFactory);
  });

  describe('constructor', () => {
    it('should initialize with OutFactory', () => {
      expect(mockOutFactory.getOutForClass).toHaveBeenCalledWith('ThorgServerClientL1');
    });

    it('should create vaultClient', () => {
      expect(client.vaultClient).toBeDefined();
    });
  });
});
