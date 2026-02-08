import { describe, it, expect } from 'vitest';
import { ErrorReportFormatterVSC, SystemInfo } from './ErrorReportFormatter';
import { CollectInMemoryResult, ReadInVal, EpochMillis, DateRangeUTC } from '@thorg/core';
import { DocNoteIds, NoOpOutFactory } from '@thorg/core-shared';

// Helper to create a test date range
function createTestDateRange(): DateRangeUTC {
  return {
    startMillis: EpochMillis.parseIso8601('2025-11-20T10:30:00Z')!,
    endMillis: EpochMillis.parseIso8601('2025-11-20T12:45:00Z')!,
  };
}

describe('ErrorReportFormatterVSC', () => {
  it('should include system information at the bottom of the error report', () => {
    // GIVEN
    const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);
    const collectInMemoryResult: CollectInMemoryResult = {
      lines: [
        {
          message: 'Test error message',
          timestamp: 1704067200000 as any,
          level: 'ERROR',
          clazz: 'TestClass',
          origin: 'test',
          sequenceNum: 1 as any
        }
      ],
      errors: [],
      dateRange: createTestDateRange()
    };
    const systemInfo: SystemInfo = {
      thorgVersion: '1.2.3',
      vscodeVersion: '1.85.0',
      osVersion: 'linux 6.12.10 (x64)'
    };

    // WHEN
    const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

    // THEN
    expect(result).toContain('## System Information');
    expect(result).toContain('**Thorg Version**: 1.2.3');
    expect(result).toContain('**VSCode Version**: 1.85.0');
    expect(result).toContain('**OS**: linux 6.12.10 (x64)');
  });

  it('should include error details in collapsible sections', () => {
    // GIVEN
    const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);
    const collectInMemoryResult: CollectInMemoryResult = {
      lines: [
        {
          message: 'First error',
          timestamp: 1704067200000 as any,
          level: 'ERROR',
          clazz: 'TestClass',
          origin: 'test',
          sequenceNum: 1 as any
        },
        {
          message: 'Second error',
          timestamp: 1704067260000 as any,
          level: 'ERROR',
          clazz: 'TestClass2',
          origin: 'test',
          sequenceNum: 2 as any
        }
      ],
      errors: [],
      dateRange: createTestDateRange()
    };
    const systemInfo: SystemInfo = {
      thorgVersion: '1.0.0',
      vscodeVersion: '1.80.0',
      osVersion: 'darwin 22.0.0 (arm64)'
    };

    // WHEN
    const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

    // THEN
    expect(result).toContain('<details>');
    expect(result).toContain('First error');
    expect(result).toContain('Second error');
    expect(result).toContain('</details>');
  });

  it('should include GitHub issue submission link', () => {
    // GIVEN
    const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);
    const collectInMemoryResult: CollectInMemoryResult = {
      lines: [],
      errors: [],
      dateRange: createTestDateRange()
    };
    const systemInfo: SystemInfo = {
      thorgVersion: '1.0.0',
      vscodeVersion: '1.80.0',
      osVersion: 'win32 10.0.22000 (x64)'
    };

    // WHEN
    const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

    // THEN
    expect(result).toContain('[Submit Git Hub Issue]');
    expect(result).toContain('https://notes.thorg.app/notes/fsiqfbxjwrby10oh77rnkbb/');
  });

  describe('Error formatting with doc note IDs', () => {
    it('GIVEN error with no doc note IDs THEN should not show Related documentation section', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);
      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Simple error',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'TestClass',
            origin: 'test',
            sequenceNum: 1 as any,
            // No values field
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };
      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      expect(result).not.toContain('Related documentation');
      expect(result).toContain('#### Simple error'); // H4 heading
      expect(result).toContain('Full Log Line - JSON'); // New summary text
    });

    it('GIVEN error with single doc note ID THEN should show Related documentation with link', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const docVal: ReadInVal = {
        value: DocNoteIds.ServerPort,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Server port configuration error',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'ServerConfig',
            origin: 'server',
            sequenceNum: 1 as any,
            values: [docVal],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };
      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      expect(result).toContain('#### Server port configuration error');
      expect(result).toContain('Related documentation:');
      expect(result).toContain('[Server port](https://notes.thorg.app/notes/7ml5vti6lmwp7uduze2k51f)');
      expect(result).toContain('Full Log Line - JSON');
    });

    it('GIVEN error with multiple doc note IDs THEN should show all links', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const docVal1: ReadInVal = {
        value: DocNoteIds.JavaExecutablePath,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const docVal2: ReadInVal = {
        value: DocNoteIds.ServerMaxHeapSpaceMB,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'JVM startup failed',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'JVMStarter',
            origin: 'server',
            sequenceNum: 1 as any,
            values: [docVal1, docVal2],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };
      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      expect(result).toContain('Related documentation:');
      expect(result).toContain('[Java Executable Path](https://notes.thorg.app/notes/qpv82ki9dujubuqmr35xv49)');
      expect(result).toContain('[Server Max Heap Space (MB)](https://notes.thorg.app/notes/3xvs3e0l16z9sdpzharssj2)');
    });

    it('GIVEN nested doc note ID in THROWABLE THEN should extract and display', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const docVal: ReadInVal = {
        value: DocNoteIds.AdvancedConfig_LogLevel,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const throwableVal: ReadInVal = {
        value: {
          message: 'Configuration error',
          values: [docVal],
        },
        type: 'THROWABLE',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Failed to apply configuration',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'ConfigManager',
            origin: 'client',
            sequenceNum: 1 as any,
            values: [throwableVal],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };
      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      expect(result).toContain('Related documentation:');
      expect(result).toContain('[Thorg logLevel](https://notes.thorg.app/notes/ada5k5zyiv1eo708qnnhaoo)');
    });

    it('GIVEN multiple errors with different doc notes THEN should show per-error links', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const docVal1: ReadInVal = {
        value: DocNoteIds.ServerPort,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const docVal2: ReadInVal = {
        value: DocNoteIds.JavaExecutablePath,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Error 1',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'Class1',
            origin: 'test',
            sequenceNum: 1 as any,
            values: [docVal1],
          },
          {
            message: 'Error 2',
            timestamp: 1704067260000 as any,
            level: 'ERROR',
            clazz: 'Class2',
            origin: 'test',
            sequenceNum: 2 as any,
            values: [docVal2],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };
      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      // First error should have its doc note
      expect(result).toContain('#### Error 1');
      expect(result).toMatch(/Error 1[\s\S]*?\[Server port\]/); // Doc note after Error 1

      // Second error should have its doc note
      expect(result).toContain('#### Error 2');
      expect(result).toMatch(/Error 2[\s\S]*?\[Java Executable Path\]/); // Doc note after Error 2
    });

    it('GIVEN doc notes appear outside details tag THEN should verify correct positioning', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const docVal: ReadInVal = {
        value: DocNoteIds.ServerPort,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Test error',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'Test',
            origin: 'test',
            sequenceNum: 1 as any,
            values: [docVal],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };
      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      // Extract the single error section
      const detailsStartIndex = result.indexOf('<details>');
      const relatedDocsIndex = result.indexOf('Related documentation:');

      // Related docs should appear BEFORE details tag
      expect(relatedDocsIndex).toBeGreaterThan(0);
      expect(relatedDocsIndex).toBeLessThan(detailsStartIndex);

      // H4 should appear BEFORE related docs
      const h4Index = result.indexOf('#### Test error');
      expect(h4Index).toBeLessThan(relatedDocsIndex);
    });

    it('GIVEN multiple doc note IDs THEN should format with proper newlines between items', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const doc1: ReadInVal = {
        value: DocNoteIds.MachineName,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const doc2: ReadInVal = {
        value: DocNoteIds.ServerPort,
        type: 'SERVER_DOC_NOTE_ID',
      };

      const doc3: ReadInVal = {
        value: DocNoteIds.JavaExecutablePath,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Test error with multiple docs',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'Test',
            origin: 'test',
            sequenceNum: 1 as any,
            values: [doc1, doc2, doc3],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };
      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      // Should have all three doc notes
      expect(result).toContain('[Machine Name](https://notes.thorg.app/notes/e2utao7fadssxpunp5tqy7m)');
      expect(result).toContain('[Server port](https://notes.thorg.app/notes/7ml5vti6lmwp7uduze2k51f)');
      expect(result).toContain('[Java Executable Path](https://notes.thorg.app/notes/qpv82ki9dujubuqmr35xv49)');

      // Should have proper newlines between list items - each item on its own line
      // Extract the related documentation section
      const relatedDocsStart = result.indexOf('Related documentation:');
      const detailsStart = result.indexOf('<details>');
      const relatedDocsSection = result.substring(relatedDocsStart, detailsStart);

      // Each link should be on its own line with "- " prefix
      const expectedFormat = `Related documentation:
- [Machine Name](https://notes.thorg.app/notes/e2utao7fadssxpunp5tqy7m)
- [Server port](https://notes.thorg.app/notes/7ml5vti6lmwp7uduze2k51f)
- [Java Executable Path](https://notes.thorg.app/notes/qpv82ki9dujubuqmr35xv49)`;

      expect(relatedDocsSection.trim()).toContain(expectedFormat);
    });
  });

  describe('Date range display', () => {
    it('GIVEN error report THEN should display date range in Log Collection Info section', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const dateRange: DateRangeUTC = {
        startMillis: EpochMillis.parseIso8601('2025-11-20T10:30:45Z')!,
        endMillis: EpochMillis.parseIso8601('2025-11-20T12:15:30Z')!,
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Test error',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'TestClass',
            origin: 'test',
            sequenceNum: 1 as any,
          },
        ],
        errors: [],
        dateRange,
      };

      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);


      // Verify ISO8601 format with timezone offset (local timezone)
      // Format: YYYY-MM-DDTHH:MM:SS.sss±HH:MM
      expect(result).toMatch(/2025-11-20T\d{2}:\d{2}:\d{2}\.\d{3}[+-]\d{2}:\d{2} to 2025-11-20T\d{2}:\d{2}:\d{2}\.\d{3}[+-]\d{2}:\d{2}/);
    });
  });

  describe('Exception cause chain display', () => {
    it('GIVEN exception with cause THEN should show both exception and cause', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const throwableVal: ReadInVal = {
        value: {
          class: 'com.example.OuterException',
          message: 'Outer error occurred',
          values: [],
          cause: {
            class: 'com.example.InnerException',
            message: 'Inner root cause',
            values: [],
          },
        },
        type: 'THROWABLE_KT',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Error with cause chain',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'TestClass',
            origin: 'test',
            sequenceNum: 1 as any,
            values: [throwableVal],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };

      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      expect(result).toContain('> OuterException: Outer error occurred');
      expect(result).toContain('> InnerException: Inner root cause');
    });

    it('GIVEN exception with multi-line message THEN should prefix each line with >', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const throwableVal: ReadInVal = {
        value: {
          class: 'net.mamoe.yamlkt.YamlDecodingException',
          message: "Top-level decoder: deserializing nested class\n        name: public-notes\n                         ^ at line 30, column 31",
          values: [],
        },
        type: 'THROWABLE_KT',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Multi-line error',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'TestClass',
            origin: 'test',
            sequenceNum: 1 as any,
            values: [throwableVal],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };

      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN - each line should be prefixed with >
      expect(result).toContain('> YamlDecodingException: Top-level decoder: deserializing nested class');
      expect(result).toContain('>         name: public-notes');
      expect(result).toContain('>                          ^ at line 30, column 31');
    });

    it('GIVEN deep cause chain THEN should show all levels', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const throwableVal: ReadInVal = {
        value: {
          class: 'com.example.Level1Exception',
          message: 'Level 1 error',
          values: [],
          cause: {
            class: 'com.example.Level2Exception',
            message: 'Level 2 error',
            values: [],
            cause: {
              class: 'com.example.Level3Exception',
              message: 'Level 3 root cause',
              values: [],
            },
          },
        },
        type: 'THROWABLE_KT',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Error with deep chain',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'TestClass',
            origin: 'test',
            sequenceNum: 1 as any,
            values: [throwableVal],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };

      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      expect(result).toContain('> Level1Exception: Level 1 error');
      expect(result).toContain('> Level2Exception: Level 2 error');
      expect(result).toContain('> Level3Exception: Level 3 root cause');

      // Verify order by checking positions
      const level1Pos = result.indexOf('> Level1Exception');
      const level2Pos = result.indexOf('> Level2Exception');
      const level3Pos = result.indexOf('> Level3Exception');
      expect(level1Pos).toBeLessThan(level2Pos);
      expect(level2Pos).toBeLessThan(level3Pos);
    });

    it('GIVEN exception with class name THEN should show "ClassName: Message" format', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const throwableVal: ReadInVal = {
        value: {
          class: 'io.micronaut.context.exceptions.BeanInstantiationException',
          message: 'Bean instantiation failed',
          values: [],
        },
        type: 'THROWABLE_KT',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Bean error',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'TestClass',
            origin: 'test',
            sequenceNum: 1 as any,
            values: [throwableVal],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };

      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN - The formatted exception chain should use simple class name
      expect(result).toContain('> BeanInstantiationException: Bean instantiation failed');
      // Note: Full class name still appears in the JSON details section, which is expected.
      // The formatted exception chain uses simple names for readability.
    });

    it('GIVEN exception with missing class name THEN should use "Exception" fallback', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const throwableVal: ReadInVal = {
        value: {
          message: 'Error without class name',
          values: [],
        },
        type: 'THROWABLE_KT',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Generic error',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'TestClass',
            origin: 'test',
            sequenceNum: 1 as any,
            values: [throwableVal],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };

      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      expect(result).toContain('> Exception: Error without class name');
    });

    it('GIVEN doc notes in cause THEN should appear in related documentation', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const docInCause: ReadInVal = {
        value: DocNoteIds.ServerPort,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const throwableVal: ReadInVal = {
        value: {
          class: 'OuterException',
          message: 'Outer error',
          values: [],
          cause: {
            class: 'InnerException',
            message: 'Inner error',
            values: [docInCause],
          },
        },
        type: 'THROWABLE_KT',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Error with doc in cause',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'TestClass',
            origin: 'test',
            sequenceNum: 1 as any,
            values: [throwableVal],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };

      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      expect(result).toContain('Related documentation:');
      expect(result).toContain('[Server port](https://notes.thorg.app/notes/7ml5vti6lmwp7uduze2k51f)');
    });

    it('GIVEN doc notes in multiple causes THEN should deduplicate', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const docInOuter: ReadInVal = {
        value: DocNoteIds.ServerPort,
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const docInInner: ReadInVal = {
        value: DocNoteIds.ServerPort, // Same doc note
        type: 'CLIENT_DOC_NOTE_ID',
      };

      const throwableVal: ReadInVal = {
        value: {
          class: 'OuterException',
          message: 'Outer error',
          values: [docInOuter],
          cause: {
            class: 'InnerException',
            message: 'Inner error',
            values: [docInInner],
          },
        },
        type: 'THROWABLE_KT',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Error with duplicate docs',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'TestClass',
            origin: 'test',
            sequenceNum: 1 as any,
            values: [throwableVal],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };

      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      expect(result).toContain('Related documentation:');

      // Count occurrences of the Server port link
      const serverPortLink = '[Server port](https://notes.thorg.app/notes/7ml5vti6lmwp7uduze2k51f)';
      const count = (result.match(new RegExp(serverPortLink.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'), 'g')) || []).length;
      expect(count).toBe(1); // Should appear only once
    });

    it('GIVEN exception without cause THEN should show single exception block', () => {
      // GIVEN
      const formatter = new ErrorReportFormatterVSC(NoOpOutFactory.INSTANCE);

      const throwableVal: ReadInVal = {
        value: {
          class: 'SimpleException',
          message: 'Simple error without cause',
          values: [],
        },
        type: 'THROWABLE_KT',
      };

      const collectInMemoryResult: CollectInMemoryResult = {
        lines: [
          {
            message: 'Simple error',
            timestamp: 1704067200000 as any,
            level: 'ERROR',
            clazz: 'TestClass',
            origin: 'test',
            sequenceNum: 1 as any,
            values: [throwableVal],
          },
        ],
        errors: [],
        dateRange: createTestDateRange(),
      };

      const systemInfo: SystemInfo = {
        thorgVersion: '1.0.0',
        vscodeVersion: '1.80.0',
        osVersion: 'linux 6.12.10 (x64)',
      };

      // WHEN
      const result = formatter.formatAsMarkdown(collectInMemoryResult, systemInfo);

      // THEN
      expect(result).toContain('> SimpleException: Simple error without cause');
    });
  });
});
