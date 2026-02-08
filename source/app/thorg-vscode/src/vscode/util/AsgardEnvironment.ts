import * as vscode from 'vscode';

export class AsgardEnvironment {
  private readonly context: vscode.ExtensionContext;

  constructor(context: vscode.ExtensionContext) {
    this.context = context;
  }

  public isDevelopment(): boolean {
    return this.context.extensionMode === vscode.ExtensionMode.Development;
  }
}
