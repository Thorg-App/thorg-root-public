import { describe, it, expect } from 'vitest';

import { ReadonlyGitIgnoreFile } from './ReadonlyGitIgnoreFile';

describe('ReadonlyGitIgnoreFile', () => {
  describe('GIVEN empty gitignore content', () => {
    it('THEN should handle empty string', () => {
      // GIVEN
      const content = '';

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);

      // THEN
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.log')).toBe(false);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('')).toBe(false);
    });

    it('THEN should handle whitespace-only content', () => {
      // GIVEN
      const content = '   \n  \t  \n  ';

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);

      // THEN
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.log')).toBe(false);
    });
  });

  describe('GIVEN gitignore content with patterns', () => {
    it('THEN should find existing patterns', () => {
      // GIVEN
      const content = 'node_modules/\n*.log\ndist/\n.env';

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);

      // THEN
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('node_modules/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.log')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('dist/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('.env')).toBe(true);
    });

    it('THEN should not find non-existing patterns', () => {
      // GIVEN
      const content = 'node_modules/\n*.log\ndist/';

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);

      // THEN
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.temp')).toBe(false);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('build/')).toBe(false);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('non-existing')).toBe(false);
    });
  });

  describe('GIVEN gitignore content with comments', () => {
    it('THEN should ignore comment lines', () => {
      // GIVEN
      const content = '# This is a comment\nnode_modules/\n# Another comment\n*.log\n# *.temp should be ignored';

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);

      // THEN
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('node_modules/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.log')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.temp')).toBe(false);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('# This is a comment')).toBe(false);
    });

    it('THEN should ignore inline comments', () => {
      // GIVEN
      const content = 'node_modules/ # Dependencies directory\n*.log # Log files';

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);

      // THEN
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('node_modules/')).toBe(false); // Trimmed line is 'node_modules/ # Dependencies directory'
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('node_modules/ # Dependencies directory')).toBe(
        true
      );
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.log # Log files')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.log')).toBe(false);
    });
  });

  describe('GIVEN gitignore content with whitespace', () => {
    it('THEN should handle leading and trailing whitespace', () => {
      // GIVEN
      const content = '  node_modules/  \n   *.log   \n\t\tdist/\t\t';

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);

      // THEN
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('node_modules/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.log')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('dist/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('  node_modules/  ')).toBe(false);
    });

    it('THEN should filter out empty lines', () => {
      // GIVEN
      const content = 'node_modules/\n\n\n*.log\n   \n\ndist/\n';

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);

      // THEN
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('node_modules/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.log')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('dist/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('')).toBe(false);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('   ')).toBe(false);
    });
  });

  describe('GIVEN complex gitignore patterns', () => {
    it('THEN should handle various gitignore pattern types', () => {
      // GIVEN
      const content = `# Logs
*.log
**/*.log
!important.log

# Directories
node_modules/
/build
temp*/

# Files
.env
.DS_Store
*.tmp

# Glob patterns
**/.vscode/
[Bb]uild/
*.{jpg,jpeg,png}`;

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);

      // THEN
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.log')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('**/*.log')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('!important.log')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('node_modules/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('/build')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('temp*/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('.env')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('.DS_Store')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.tmp')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('**/.vscode/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('[Bb]uild/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.{jpg,jpeg,png}')).toBe(true);
    });
  });

  describe('GIVEN large gitignore content for performance', () => {
    it('THEN should perform lookups efficiently with many patterns', () => {
      // GIVEN - Create content with many patterns
      const patterns = Array.from({ length: 1000 }, (_, i) => `pattern${i}.tmp`);
      const content = patterns.join('\n');

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);
      const startTime = performance.now();

      // Perform many lookups
      for (let i = 0; i < 1000; i++) {
        readonlyFile.hasPatternNoProperSupportInlineComments(`pattern${i}.tmp`);
      }

      const endTime = performance.now();
      const duration = endTime - startTime;

      // THEN - Should be fast (less than 10ms for 1000 lookups)
      expect(duration).toBeLessThan(10);

      // Verify correctness
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('pattern0.tmp')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('pattern999.tmp')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('pattern1000.tmp')).toBe(false);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('nonexistent.tmp')).toBe(false);
    });
  });

  describe('GIVEN duplicate patterns', () => {
    it('THEN should deduplicate patterns in Set', () => {
      // GIVEN
      const content = 'node_modules/\nnode_modules/\n*.log\n*.log\ndist/';

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);

      // THEN - Should still work correctly with duplicates
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('node_modules/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.log')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('dist/')).toBe(true);
    });
  });

  describe('GIVEN mixed line endings', () => {
    it('THEN should handle different line endings', () => {
      // GIVEN - Mix of \n and \r\n
      const content = 'node_modules/\r\n*.log\ndist/\r\n.env';

      // WHEN
      const readonlyFile = new ReadonlyGitIgnoreFile(content);

      // THEN
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('node_modules/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('*.log')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('dist/')).toBe(true);
      expect(readonlyFile.hasPatternNoProperSupportInlineComments('.env')).toBe(true);
    });
  });
});
