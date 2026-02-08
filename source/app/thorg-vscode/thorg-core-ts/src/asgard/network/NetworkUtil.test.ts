import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import net from 'net';
import { NetworkUtil } from './NetworkUtil';

describe('NetworkUtil', () => {
  describe('isLocalhostPortReachable', () => {
    let mockSocket: any;

    beforeEach(() => {
      mockSocket = {
        setTimeout: vi.fn(),
        once: vi.fn(),
        connect: vi.fn(),
        destroy: vi.fn(),
        end: vi.fn(),
      };

      vi.spyOn(net, 'Socket').mockImplementation(() => mockSocket);
    });

    afterEach(() => {
      vi.restoreAllMocks();
    });

    it('should return true when port is reachable', async () => {
      // Arrange: Mock successful connection
      mockSocket.connect.mockImplementation((port: number, host: string, callback: () => void) => {
        callback();
      });

      // Act
      const result = await NetworkUtil.isLocalhostPortReachable(8080);

      // Assert
      expect(result).toBe(true);
      expect(mockSocket.setTimeout).toHaveBeenCalledWith(200);
      expect(mockSocket.connect).toHaveBeenCalledWith(8080, 'localhost', expect.any(Function));
      expect(mockSocket.end).toHaveBeenCalled();
    });

    it('should return false when port is not reachable (error)', async () => {
      // Arrange: Capture error handler and trigger it
      let errorHandler: (() => void) | undefined;
      mockSocket.once.mockImplementation((event: string, handler: () => void) => {
        if (event === 'error') {
          errorHandler = handler;
        }
      });

      mockSocket.connect.mockImplementation(() => {
        if (errorHandler) {
          errorHandler();
        }
      });

      // Act
      const result = await NetworkUtil.isLocalhostPortReachable(8080);

      // Assert
      expect(result).toBe(false);
      expect(mockSocket.destroy).toHaveBeenCalled();
    });

    it('should return false when connection times out', async () => {
      // Arrange: Capture timeout handler and trigger it
      let timeoutHandler: (() => void) | undefined;
      mockSocket.once.mockImplementation((event: string, handler: () => void) => {
        if (event === 'timeout') {
          timeoutHandler = handler;
        }
      });

      mockSocket.connect.mockImplementation(() => {
        if (timeoutHandler) {
          timeoutHandler();
        }
      });

      // Act
      const result = await NetworkUtil.isLocalhostPortReachable(8080);

      // Assert
      expect(result).toBe(false);
      expect(mockSocket.destroy).toHaveBeenCalled();
    });

    it('should use custom timeout when provided', async () => {
      // Arrange
      mockSocket.connect.mockImplementation((port: number, host: string, callback: () => void) => {
        callback();
      });

      // Act
      await NetworkUtil.isLocalhostPortReachable(8080, 2000);

      // Assert
      expect(mockSocket.setTimeout).toHaveBeenCalledWith(2000);
    });

    it('should use default values when no options provided', async () => {
      // Arrange
      mockSocket.connect.mockImplementation((port: number, host: string, callback: () => void) => {
        callback();
      });

      // Act
      await NetworkUtil.isLocalhostPortReachable(8080);

      // Assert
      expect(mockSocket.setTimeout).toHaveBeenCalledWith(200);
      expect(mockSocket.connect).toHaveBeenCalledWith(8080, 'localhost', expect.any(Function));
    });
  });
});
