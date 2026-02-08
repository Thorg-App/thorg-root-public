import { AsgardProgressExecutor, OutFactory } from '@thorg/core-shared';
import vscode from 'vscode';

import { VSCodeProgressExecutor } from './VSCodeProgressExecutor';

/**
 * Factory for creating progress executors with different display locations.
 *
 * For example usage refer to {@link exampleProgressMain}
 */
export class VSProgressExecutorFactory {
  constructor(private readonly outFactory: OutFactory) {}

  /**
   * Create executor for notification area (bottom-right popup)
   * Most visible, good for user-initiated operations
   */
  createNotification(): AsgardProgressExecutor {
    return new VSCodeProgressExecutor(vscode.ProgressLocation.Notification, this.outFactory);
  }

  /**
   * Create executor for status bar (bottom bar)
   * Subtle, good for background operations
   */
  createStatusBar(): AsgardProgressExecutor {
    return new VSCodeProgressExecutor(vscode.ProgressLocation.Window, this.outFactory);
  }

  /**
   * Create executor for Source Control view
   * Good for SCM-related operations
   */
  createSourceControl(): AsgardProgressExecutor {
    return new VSCodeProgressExecutor(vscode.ProgressLocation.SourceControl, this.outFactory);
  }
}
