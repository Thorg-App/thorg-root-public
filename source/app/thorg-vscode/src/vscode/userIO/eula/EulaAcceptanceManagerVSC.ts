import vscode from 'vscode';
import { EulaAcceptanceManager, EulaAcceptanceState } from '@thorg/core';

/**
 * Persisted state for EULA acceptance.
 * This is the shape stored in VSCode's globalState.
 */
interface EulaAcceptanceStatePersisted {
  hasAccepted: boolean;
  acceptedVersion?: string;
  acceptedAt?: string;
}

/**
 * VSCode implementation of {@link EulaAcceptanceManager}.
 *
 * Stores EULA acceptance state in VSCode's globalState, which is
 * machine-scoped (not synced across machines).
 */
export class EulaAcceptanceManagerVSC implements EulaAcceptanceManager {
  private static readonly STATE_KEY = 'thorg.eulaAcceptance';

  constructor(private readonly context: vscode.ExtensionContext) {}

  async getState(): Promise<EulaAcceptanceState> {
    const persisted = this.context.globalState.get<EulaAcceptanceStatePersisted>(
      EulaAcceptanceManagerVSC.STATE_KEY
    );

    if (persisted !== undefined && persisted.hasAccepted) {
      return {
        hasAccepted: true,
        acceptedVersion: persisted.acceptedVersion,
        acceptedAt: persisted.acceptedAt,
      };
    } else {
      return {
        hasAccepted: false,
        acceptedVersion: undefined,
        acceptedAt: undefined,
      };
    }
  }

  async markAsAccepted(eulaVersion: string): Promise<void> {
    const newState: EulaAcceptanceStatePersisted = {
      hasAccepted: true,
      acceptedVersion: eulaVersion,
      acceptedAt: new Date().toISOString(),
    };
    await this.context.globalState.update(EulaAcceptanceManagerVSC.STATE_KEY, newState);
  }

  async reset(): Promise<void> {
    await this.context.globalState.update(EulaAcceptanceManagerVSC.STATE_KEY, undefined);
  }
}
