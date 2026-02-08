import { describe, it, expect, beforeEach, vi } from 'vitest';
import { DevThorgServerClientImpl } from './DevThorgServerClientImpl';
import { ThorgServerClientL0 } from './ThorgServerClientImpl';

describe('DevThorgServerClientImpl', () => {
  let client: DevThorgServerClientImpl;
  let mockL0Client: {
    getCallWithRequest: ReturnType<typeof vi.fn>;
    postCallWithRequest: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    mockL0Client = {
      postCallWithRequest: vi.fn(),
      getCallWithRequest: vi.fn(),
    };
    client = new DevThorgServerClientImpl(mockL0Client as unknown as ThorgServerClientL0);
  });

  describe('benchmarkTurnaround', () => {
    it('GIVEN a char count WHEN benchmarkTurnaround is called THEN should call GET with correct URL', async () => {
      // GIVEN
      const charCount = 1000;
      const expectedResponse = 'x'.repeat(1000);
      mockL0Client.getCallWithRequest.mockResolvedValue(expectedResponse);

      // WHEN
      const result = await client.benchmarkTurnaround(charCount);

      // THEN
      expect(mockL0Client.getCallWithRequest).toHaveBeenCalledWith(
        'dev/benchmark-turnaround?charCount=1000'
      );
      expect(result).toEqual(expectedResponse);
    });

    it('GIVEN a large char count WHEN benchmarkTurnaround is called THEN should encode parameter correctly', async () => {
      // GIVEN
      const charCount = 500000;
      mockL0Client.getCallWithRequest.mockResolvedValue('x'.repeat(500000));

      // WHEN
      await client.benchmarkTurnaround(charCount);

      // THEN
      expect(mockL0Client.getCallWithRequest).toHaveBeenCalledWith(
        'dev/benchmark-turnaround?charCount=500000'
      );
    });
  });
});
