import { describe, it, expect, beforeEach } from 'vitest';
import { PreInitializerServerIndependentCommandFactory } from './PreInitializerServerIndependentCommandFactory';
import { OutFactory } from '@thorg/core-shared';
import { InitializeWorkspaceCommand } from '../../commands/workspace';
import { PendingWalkthroughFlagManager } from '../walkthrough';

describe('PreInitializerServerIndependentCommandFactory', () => {
  let factory: PreInitializerServerIndependentCommandFactory;
  let mockOutFactory: OutFactory;
  let mockPendingWalkthroughFlagManager: PendingWalkthroughFlagManager;

  beforeEach(() => {
    mockOutFactory = {
      getOutForClass: () => ({
        infoNoWaiting: () => {},
        error: () => Promise.resolve(),
      }),
    } as unknown as OutFactory;

    mockPendingWalkthroughFlagManager = {
      setFlag: () => Promise.resolve(),
      consumeFlag: () => Promise.resolve(false),
    } as unknown as PendingWalkthroughFlagManager;

    factory = new PreInitializerServerIndependentCommandFactory(
      mockOutFactory,
      mockPendingWalkthroughFlagManager
    );
  });

  describe('getPreInitializerCommands', () => {
    it('should return an array of commands', () => {
      const commands = factory.getPreInitializerCommands();

      expect(Array.isArray(commands)).toBe(true);
      expect(commands.length).toBeGreaterThan(0);
    });

    it('should include InitializeWorkspaceCommand', () => {
      const commands = factory.getPreInitializerCommands();

      const initializeCommand = commands.find(
        (cmd) => cmd instanceof InitializeWorkspaceCommand
      );

      expect(initializeCommand).toBeDefined();
    });

    it('should return command with correct id', () => {
      const commands = factory.getPreInitializerCommands();

      const initializeCommand = commands.find(
        (cmd) => cmd.id === 'thorg.workspace.initialize'
      );

      expect(initializeCommand).toBeDefined();
    });
  });
});
