import { AbsoluteFilePath, PathFinder } from '@thorg/core';
import * as vscode from 'vscode';

export class PathFinderVSC implements PathFinder {
  constructor(readonly context: vscode.ExtensionContext) {}

  thorgServerJarPath(): AbsoluteFilePath {
    const extensionDirectoryPath = this.context.extensionPath;

    return new AbsoluteFilePath(extensionDirectoryPath).resolve('server').resolve('thorgServer.jar');
  }

  eulaVersionFilePath(): AbsoluteFilePath {
    const extensionDirectoryPath = this.context.extensionPath;

    return new AbsoluteFilePath(extensionDirectoryPath).resolve('data').resolve('eula').resolve('eula.version');
  }

  eulaMarkdownFilePath(): AbsoluteFilePath {
    const extensionDirectoryPath = this.context.extensionPath;

    return new AbsoluteFilePath(extensionDirectoryPath).resolve('EULA.md');
  }
}
