import { describe, it, expect, beforeEach, vi } from 'vitest';
import * as vscode from 'vscode';
import { QuickSearchTabCompletionHandler } from './QuickSearchTabCompletionHandler';
import { Out, OutFactory } from '@thorg/core-shared';

// Mock vscode module to include commands
vi.mock('vscode', () => ({
  commands: {
    registerCommand: vi.fn(),
    executeCommand: vi.fn(),
  },
  EventEmitter: class EventEmitter {
    private listeners: Array<(...args: any[]) => any> = [];

    event = (listener: (...args: any[]) => any) => {
      this.listeners.push(listener);
      return { dispose: () => {} };
    };

    fire(...args: any[]) {
      this.listeners.forEach((listener) => listener(...args));
    }
  },
}));

let mockOut: Out;
let mockOutFactory: OutFactory;
let mockContext: vscode.ExtensionContext;

describe('QuickSearchTabCompletionHandler', () => {
  let handler: QuickSearchTabCompletionHandler;
  let registeredCommands: Map<string, () => void>;

  beforeEach(() => {
    vi.clearAllMocks();
    registeredCommands = new Map();

    mockOut = {
      debugNoWaiting: vi.fn(),
    } as any as Out;

    mockOutFactory = {
      getOutForClass: vi.fn(() => mockOut),
    } as any as OutFactory;

    mockContext = {
      subscriptions: [],
    } as any as vscode.ExtensionContext;

    // Mock vscode.commands.registerCommand to capture registered commands
    vi.mocked(vscode.commands.registerCommand).mockImplementation((commandId: string, callback: any) => {
      registeredCommands.set(commandId, callback);
      return { dispose: vi.fn() } as any as vscode.Disposable;
    });

    handler = new QuickSearchTabCompletionHandler(mockContext, mockOutFactory);
  });

  it('should register the tab completion command', () => {
    expect(vscode.commands.registerCommand).toHaveBeenCalledWith(
      QuickSearchTabCompletionHandler.COMMAND_ID,
      expect.any(Function)
    );
  });

  it('should add command disposable to context subscriptions', () => {
    expect(mockContext.subscriptions.length).toBeGreaterThan(0);
  });

  it('should expose onTabComplete event', () => {
    expect(handler.onTabComplete).toBeDefined();
    expect(typeof handler.onTabComplete).toBe('function');
  });

  it('should fire event when command is executed', () => {
    const mockListener = vi.fn();
    handler.onTabComplete(mockListener);

    const commandCallback = registeredCommands.get(QuickSearchTabCompletionHandler.COMMAND_ID);
    expect(commandCallback).toBeDefined();

    commandCallback?.();

    expect(mockListener).toHaveBeenCalledTimes(1);
  });

  it('should log debug message when command fires', () => {
    const commandCallback = registeredCommands.get(QuickSearchTabCompletionHandler.COMMAND_ID);
    expect(commandCallback).toBeDefined();

    commandCallback?.();

    expect(mockOut.debugNoWaiting).toHaveBeenCalledWith('tab_completion_command_fired');
  });

  it('should notify multiple listeners when command is executed', () => {
    const mockListener1 = vi.fn();
    const mockListener2 = vi.fn();

    handler.onTabComplete(mockListener1);
    handler.onTabComplete(mockListener2);

    const commandCallback = registeredCommands.get(QuickSearchTabCompletionHandler.COMMAND_ID);
    commandCallback?.();

    expect(mockListener1).toHaveBeenCalledTimes(1);
    expect(mockListener2).toHaveBeenCalledTimes(1);
  });
});
