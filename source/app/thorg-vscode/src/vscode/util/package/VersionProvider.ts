import * as path from 'path';
import * as fs from 'fs/promises';
import * as vscode from 'vscode';

export class VersionProvider {
  private context: vscode.ExtensionContext;

  constructor(context: vscode.ExtensionContext) {
    this.context = context;
  }

  async getExtensionVersion(): Promise<string> {
    const packageJsonPath = path.join(this.context.extensionPath, 'package.json');
    const packageJson = JSON.parse(await fs.readFile(packageJsonPath, 'utf8'));
    return packageJson.version;
  }
}
