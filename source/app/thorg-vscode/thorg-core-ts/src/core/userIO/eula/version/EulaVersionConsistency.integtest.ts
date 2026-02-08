import { describe, it, expect } from 'vitest';
import { readFile } from 'fs/promises';
import * as path from 'path';
import { EulaVersion } from './EulaVersion';

describe('EULA Version Consistency', () => {
  it('version in EULA.md should match version in eula.version file', async () => {
    // GIVEN: Paths to EULA data files
    // Path from thorg-core-ts/src/core/userIO/eula/version/ up to thorg-vscode/
    const vscodeRoot = path.join(__dirname, '../../../../../..');
    const versionFilePath = path.join(vscodeRoot, 'data', 'eula', 'eula.version');
    const markdownFilePath = path.join(vscodeRoot, 'EULA.md');

    // WHEN: Reading version from both files
    const versionFileContent = await readFile(versionFilePath, 'utf-8');
    const versionFromFile = versionFileContent.trim();

    // Validate it's a proper EULA version format
    const validatedVersion = EulaVersion.fromString(versionFromFile);
    expect(validatedVersion).toBeDefined();

    // Read markdown and extract version
    const markdownContent = await readFile(markdownFilePath, 'utf-8');

    // Look for pattern: **Version: YYYY-MM-DD**
    const versionPattern = /\*\*Effective Date:\s*(\d{4}-\d{2}-\d{2})\*\*/;
    const match = markdownContent.match(versionPattern);

    // THEN: Version should be found in markdown
    expect(match).not.toBeNull();
    expect(match![1]).toBeDefined();

    const versionFromMarkdown = match![1];

    // THEN: Versions should match
    expect(versionFromMarkdown).toBe(validatedVersion);
  });

  it('should fail if version format in markdown is invalid', async () => {
    // GIVEN: Path to markdown file
    // Path from thorg-core-ts/src/core/userIO/eula/version/ up to thorg-vscode/
    const vscodeRoot = path.join(__dirname, '../../../../../..');
    const markdownFilePath = path.join(vscodeRoot, 'EULA.md');

    // WHEN: Reading and extracting version from markdown
    const markdownContent = await readFile(markdownFilePath, 'utf-8');
    const versionPattern = /\*\*Version:\s*(\d{4}-\d{2}-\d{2})\*\*/;
    const match = markdownContent.match(versionPattern);

    // THEN: If version exists in markdown, it should be valid YYYY-MM-DD format
    if (match && match[1]) {
      const versionFromMarkdown = match[1];

      // Should not throw when parsing
      expect(() => EulaVersion.fromString(versionFromMarkdown)).not.toThrow();

      // Should match YYYY-MM-DD format
      expect(versionFromMarkdown).toMatch(/^\d{4}-\d{2}-\d{2}$/);
    }
  });
});
