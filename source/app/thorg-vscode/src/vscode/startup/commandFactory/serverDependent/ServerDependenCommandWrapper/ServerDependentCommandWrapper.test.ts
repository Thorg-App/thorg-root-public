import { describe, it, expect, beforeEach, vi, Mock } from 'vitest';
import { ServerDependentCommandWrapper } from './ServerDependentCommandWrapper';
import { NamedCommand } from '../../../NamedCommand';
import { ThorgClientProvider } from '@thorg/core-shared';
import { UserNotifierL1 } from '@thorg/core';

describe('ServerDependentCommandWrapper', () => {
  let wrappedCommand: NamedCommand;
  let thorgClientProvider: ThorgClientProvider;
  let userNotifierL1: UserNotifierL1;
  let wrapper: ServerDependentCommandWrapper;
  let mockFunc: Mock;

  beforeEach(() => {
    // Create mock for the wrapped command's func
    mockFunc = vi.fn().mockResolvedValue(undefined);

    // Mock the wrapped command
    wrappedCommand = {
      id: 'test-command-id',
      isDevOnly: true,
      func: mockFunc,
    };

    // Mock ThorgClientProvider
    thorgClientProvider = {
      isClientReady: vi.fn(),
    } as unknown as ThorgClientProvider;

    // Mock UserNotifierL1
    userNotifierL1 = {
      serverDependentCommandCalledWhileServerIsNotReady: vi.fn(),
    } as unknown as UserNotifierL1;

    // Create the wrapper instance
    wrapper = new ServerDependentCommandWrapper(wrappedCommand, thorgClientProvider, userNotifierL1);
  });

  describe('constructor', () => {
    it('should correctly expose wrapped command id', () => {
      expect(wrapper.id).toBe('test-command-id');
    });

    it('should correctly expose wrapped command isDevOnly property', () => {
      expect(wrapper.isDevOnly).toBe(true);
    });

    it('should handle undefined isDevOnly property', () => {
      const commandWithoutDevOnly: NamedCommand = {
        id: 'another-command',
        func: vi.fn(),
      };

      const wrapperWithoutDevOnly = new ServerDependentCommandWrapper(
        commandWithoutDevOnly,
        thorgClientProvider,
        userNotifierL1
      );

      expect(wrapperWithoutDevOnly.isDevOnly).toBeUndefined();
    });
  });

  describe('func', () => {
    describe('when client is ready', () => {
      beforeEach(() => {
        (thorgClientProvider.isClientReady as Mock).mockReturnValue(true);
      });

      it('should execute the wrapped command function', async () => {
        await wrapper.func();

        expect(mockFunc).toHaveBeenCalledTimes(1);
        expect(mockFunc).toHaveBeenCalledWith();
      });

      it('should return the wrapped command result', async () => {
        const expectedResult = { data: 'test-result' };
        mockFunc.mockResolvedValue(expectedResult);

        const result = await wrapper.func();

        expect(result).toBe(expectedResult);
      });

      it('should not notify the user', async () => {
        await wrapper.func();

        expect(userNotifierL1.serverDependentCommandCalledWhileServerIsNotReady).not.toHaveBeenCalled();
      });

      it('should propagate errors from wrapped command', async () => {
        const error = new Error('Command execution failed');
        mockFunc.mockRejectedValue(error);

        await expect(wrapper.func()).rejects.toThrow('Command execution failed');
      });
    });

    describe('when client is not ready', () => {
      beforeEach(() => {
        (thorgClientProvider.isClientReady as Mock).mockReturnValue(false);
      });

      it('should not execute the wrapped command function', async () => {
        await wrapper.func();

        expect(mockFunc).not.toHaveBeenCalled();
      });

      it('should notify the user with correct command id', async () => {
        await wrapper.func();

        expect(userNotifierL1.serverDependentCommandCalledWhileServerIsNotReady).toHaveBeenCalledTimes(1);
        expect(userNotifierL1.serverDependentCommandCalledWhileServerIsNotReady).toHaveBeenCalledWith({
          commandId: 'test-command-id',
        });
      });

      it('should return undefined', async () => {
        const result = await wrapper.func();

        expect(result).toBeUndefined();
      });

      it('should handle notification even with different command id', async () => {
        const differentCommand: NamedCommand = {
          id: 'different-command-id',
          func: vi.fn(),
        };

        const differentWrapper = new ServerDependentCommandWrapper(
          differentCommand,
          thorgClientProvider,
          userNotifierL1
        );

        await differentWrapper.func();

        expect(userNotifierL1.serverDependentCommandCalledWhileServerIsNotReady).toHaveBeenCalledWith({
          commandId: 'different-command-id',
        });
      });
    });

    describe('client state transitions', () => {
      it('should handle multiple calls with changing client state', async () => {
        const isClientReadyMock = thorgClientProvider.isClientReady as Mock;

        // First call - client not ready
        isClientReadyMock.mockReturnValue(false);
        await wrapper.func();
        expect(mockFunc).not.toHaveBeenCalled();
        expect(userNotifierL1.serverDependentCommandCalledWhileServerIsNotReady).toHaveBeenCalledTimes(1);

        // Second call - client ready
        isClientReadyMock.mockReturnValue(true);
        await wrapper.func();
        expect(mockFunc).toHaveBeenCalledTimes(1);

        // Third call - client not ready again
        isClientReadyMock.mockReturnValue(false);
        await wrapper.func();
        expect(mockFunc).toHaveBeenCalledTimes(1); // Still only 1 call
        expect(userNotifierL1.serverDependentCommandCalledWhileServerIsNotReady).toHaveBeenCalledTimes(2);
      });
    });
  });

  describe('edge cases', () => {
    it('should handle wrapped command that returns void', async () => {
      mockFunc.mockResolvedValue(undefined);
      (thorgClientProvider.isClientReady as Mock).mockReturnValue(true);

      const result = await wrapper.func();

      expect(result).toBeUndefined();
      expect(mockFunc).toHaveBeenCalled();
    });

    it('should handle wrapped command with sync function', async () => {
      const syncFunc = vi.fn().mockReturnValue('sync-result');
      wrappedCommand.func = syncFunc;
      (thorgClientProvider.isClientReady as Mock).mockReturnValue(true);

      const result = await wrapper.func();

      expect(result).toBe('sync-result');
      expect(syncFunc).toHaveBeenCalled();
    });
  });
});
