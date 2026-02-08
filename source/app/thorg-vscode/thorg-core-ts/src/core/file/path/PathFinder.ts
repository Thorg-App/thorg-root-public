import { AbsoluteFilePath } from './AbsoluteFilePath';

export interface PathFinder {
  thorgServerJarPath(): AbsoluteFilePath;

  /**
   * Path to EULA version file.
   * Returns: {extensionPath}/data/eula/eula.version
   */
  eulaVersionFilePath(): AbsoluteFilePath;

  /**
   * Path to EULA markdown file.
   * Returns: {extensionPath}/EULA.md
   */
  eulaMarkdownFilePath(): AbsoluteFilePath;
}
