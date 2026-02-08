import { describe, it, expect, beforeEach, vi } from 'vitest';
import * as vscode from 'vscode';
import { OpenWalkthroughCommand } from './OpenWalkthroughCommand';

// Mock vscode module
vi.mock('vscode', () => ({
  commands: {
    executeCommand: vi.fn().mockResolvedValue(undefined),
  },
}));

describe('OpenWalkthroughCommand', () => {
  let command: OpenWalkthroughCommand;

  beforeEach(() => {
    vi.clearAllMocks();
    command = new OpenWalkthroughCommand();
  });

  describe('GIVEN OpenWalkthroughCommand', () => {
    it('THEN has correct command ID', () => {
      expect(command.id).toBe('thorg.walkthrough.open');
    });

    it('THEN exposes correct walkthrough ID constant', () => {
      expect(OpenWalkthroughCommand.WALKTHROUGH_ID).toBe('thorg.thorg-vscode#thorg.walkthrough.gettingStarted');
    });
  });

  describe('WHEN func() is called', () => {
    it('THEN executes openWalkthrough with correct walkthrough ID', async () => {
      // WHEN
      await command.func();

      // THEN
      expect(vscode.commands.executeCommand).toHaveBeenCalledWith(
        'workbench.action.openWalkthrough',
        'thorg.thorg-vscode#thorg.walkthrough.gettingStarted',
        false
      );
    });

    it('THEN executes openWalkthrough with openToSide=false', async () => {
      // WHEN
      await command.func();

      // THEN
      const callArgs = vi.mocked(vscode.commands.executeCommand).mock.calls[0];
      expect(callArgs[2]).toBe(false);
    });
  });
});
