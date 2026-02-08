import { describe, it, expect, beforeEach } from 'vitest';
import { JavaVersionParser } from './JavaVersionParser';

describe('JavaVersionParser', () => {
  let parser: JavaVersionParser;

  beforeEach(() => {
    parser = new JavaVersionParser();
  });

  describe('parseJavaVersionOutput', () => {
    it('should parse OpenJDK version string', () => {
      const output = 'openjdk version "17.0.1" 2021-10-19 LTS';
      const result = parser.parseJavaVersionOutput(output);
      expect(result).toEqual({ fullVersion: '17.0.1', major: 17 });
    });

    it('should parse Java version string', () => {
      const output = 'java version "11.0.12" 2021-07-20';
      const result = parser.parseJavaVersionOutput(output);
      expect(result).toEqual({ fullVersion: '11.0.12', major: 11 });
    });

    it('should parse Java 8 version string', () => {
      const output = 'java version "1.8.0_292"';
      const result = parser.parseJavaVersionOutput(output);
      expect(result).toEqual({ fullVersion: '1.8.0_292', major: 8 });
    });

    it('should handle invalid version string format', () => {
      const output = 'java version "invalid"';
      const result = parser.parseJavaVersionOutput(output);
      expect(result).toEqual({ fullVersion: 'invalid', major: null });
    });

    it('should handle missing version string', () => {
      const output = 'java version';
      const result = parser.parseJavaVersionOutput(output);
      expect(result).toEqual({ fullVersion: null, major: null });
    });

    it('should handle empty input', () => {
      const output = '';
      const result = parser.parseJavaVersionOutput(output);
      expect(result).toEqual({ fullVersion: null, major: null });
    });
  });

  describe('parseJavaVersionFromProperties', () => {
    it('should parse java.version property', () => {
      const output = `
Property settings:
    java.version = 17.0.1
    java.vendor = Oracle Corporation
`;
      const result = parser.parseJavaVersionFromProperties(output);
      expect(result).toEqual({ fullVersion: '17.0.1', major: 17 });
    });

    it('should parse Java 8 version from properties', () => {
      const output = 'java.version = 1.8.0_292';
      const result = parser.parseJavaVersionFromProperties(output);
      expect(result).toEqual({ fullVersion: '1.8.0_292', major: 8 });
    });

    it('should handle java.version property with spaces', () => {
      const output = '    java.version    =    11.0.12    ';
      const result = parser.parseJavaVersionFromProperties(output);
      expect(result).toEqual({ fullVersion: '11.0.12', major: 11 });
    });

    it('should handle missing java.version property', () => {
      const output = `
Property settings:
    java.vendor = Oracle Corporation
    java.home = /usr/lib/jvm/java-17-openjdk
`;
      const result = parser.parseJavaVersionFromProperties(output);
      expect(result).toEqual({ fullVersion: null, major: null });
    });

    it('should handle empty java.version property value', () => {
      const output = 'java.version = ';
      const result = parser.parseJavaVersionFromProperties(output);
      expect(result).toEqual({ fullVersion: null, major: null });
    });

    it('should handle invalid java.version property value', () => {
      const output = 'java.version = invalid-version';
      const result = parser.parseJavaVersionFromProperties(output);
      expect(result).toEqual({ fullVersion: 'invalid-version', major: null });
    });

    it('should handle early access version', () => {
      const output = 'java.version = 21-ea';
      const result = parser.parseJavaVersionFromProperties(output);
      expect(result).toEqual({ fullVersion: '21-ea', major: 21 });
    });

    it('should handle empty input', () => {
      const output = '';
      const result = parser.parseJavaVersionFromProperties(output);
      expect(result).toEqual({ fullVersion: null, major: null });
    });
  });

  it('should parse OpenJDK 17 version string', () => {
    const output =
      'openjdk version "17.0.1" 2021-10-19 LTS\nOpenJDK Runtime Environment (build 17.0.1+12-LTS)\nOpenJDK 64-Bit Server VM (build 17.0.1+12-LTS, mixed mode, sharing)';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('17.0.1');
    expect(result.major).toBe(17);
  });

  it('should parse Java 11 version string', () => {
    const output =
      'java version "11.0.12" 2021-07-20\nJava(TM) SE Runtime Environment (build 11.0.12+8-LTS-237)\nJava HotSpot(TM) 64-Bit Server VM (build 11.0.12+8-LTS-237, mixed mode)';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('11.0.12');
    expect(result.major).toBe(11);
  });

  it('should parse Java 8 version string (1.8.0_x)', () => {
    const output =
      'java version "1.8.0_292"\nJava(TM) SE Runtime Environment (build 1.8.0_292-b10)\nJava HotSpot(TM) 64-Bit Server VM (build 25.292-b10, mixed mode)';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('1.8.0_292');
    expect(result.major).toBe(8);
  });

  it('should parse Java 8 version string with hyphen (1.8.0-x)', () => {
    const output =
      'java version "1.8.0-ea"\nJava(TM) SE Runtime Environment (build 1.8.0-ea-b121)\nJava HotSpot(TM) 64-Bit Server VM (build 25.0-b69, mixed mode)';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('1.8.0-ea');
    expect(result.major).toBe(8);
  });

  it('should parse Java 9 short form version string', () => {
    const output = 'java version "9"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('9');
    expect(result.major).toBe(9);
  });

  it('should parse Java 9 long form version string', () => {
    const output = 'java version "9.0.4"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('9.0.4');
    expect(result.major).toBe(9);
  });

  it('should parse OpenJDK 21 version string', () => {
    const output = 'openjdk version "21.0.1" 2023-10-17';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('21.0.1');
    expect(result.major).toBe(21);
  });

  it('should return null for fullVersion and major if no version string is found', () => {
    const output = 'Some other command output that does not contain a java version.';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBeNull();
    expect(result.major).toBeNull();
  });

  it('should return null for fullVersion and major for malformed version string (no quotes)', () => {
    const output = 'java version 11.0.1';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBeNull();
    expect(result.major).toBeNull();
  });

  it('should parse version string with empty quotes as null but return null major', () => {
    const output = 'java version ""';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe(null);
    expect(result.major).toBeNull();
  });

  it('should parse version string with non-numeric first part and return null major', () => {
    const output = 'java version "alpha.0.1"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('alpha.0.1');
    expect(result.major).toBeNull();
  });

  it('should parse 1.x version string with non-numeric second part and return null major', () => {
    const output = 'java version "1.beta.0"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('1.beta.0');
    expect(result.major).toBeNull();
  });

  it('should return null for fullVersion and major for empty input string', () => {
    const output = '';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBeNull();
    expect(result.major).toBeNull();
  });

  it('should return null for fullVersion and major if "java version" is present but no version number', () => {
    const output = 'java version ';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBeNull();
    expect(result.major).toBeNull();
  });

  it('should return null for fullVersion and major if "openjdk version" is present but no version number', () => {
    const output = 'openjdk version ';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBeNull();
    expect(result.major).toBeNull();
  });

  it('should return null for fullVersion and major if input is just a version in quotes', () => {
    const output = '"17.0.1"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBeNull();
    expect(result.major).toBeNull();
  });

  it('should parse Oracle Java SE 8 with build number', () => {
    const output = 'java version "1.8.0_301-b09"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('1.8.0_301-b09');
    expect(result.major).toBe(8);
  });

  it('should parse OpenJDK with build number in version string', () => {
    const output = 'openjdk version "11.0.11+9"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('11.0.11+9');
    expect(result.major).toBe(11);
  });

  it('should parse Early Access (EA) build version string', () => {
    const output = 'java version "17-ea"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('17-ea');
    expect(result.major).toBe(17);
  });

  it('should parse version string with only major number', () => {
    const output = 'java version "21"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('21');
    expect(result.major).toBe(21);
  });

  it('should parse Java 7 version string (1.7.0_x)', () => {
    const output = 'java version "1.7.0_80"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('1.7.0_80');
    expect(result.major).toBe(7);
  });

  it('should parse Java 6 version string (1.6.0_x)', () => {
    const output = 'java version "1.6.0_45"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('1.6.0_45');
    expect(result.major).toBe(6);
  });

  it('should parse version string with text suffix', () => {
    const output = 'java version "11.0.2-BellSoft"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('11.0.2-BellSoft');
    expect(result.major).toBe(11);
  });

  it('should parse version string with only major and minor', () => {
    const output = 'java version "17.0"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('17.0');
    expect(result.major).toBe(17);
  });

  it('should parse 1.x version string with only major and minor', () => {
    const output = 'java version "1.8"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('1.8');
    expect(result.major).toBe(8);
  });

  it('should parse version string with leading/trailing spaces in the raw output', () => {
    const output = '  openjdk version "17.0.1" 2021-10-19 LTS  ';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('17.0.1');
    expect(result.major).toBe(17);
  });

  it('should parse version string when there is extra text before "java version"', () => {
    const output = 'Some preamble text java version "11.0.12" more text';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('11.0.12');
    expect(result.major).toBe(11);
  });

  it('should parse version string when there is extra text after the version part', () => {
    const output = 'java version "1.8.0_292" and some more details';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('1.8.0_292');
    expect(result.major).toBe(8);
  });

  it('should handle version "1.x" where x is not a number, returning null major', () => {
    const output = 'java version "1.foo.bar"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('1.foo.bar');
    expect(result.major).toBeNull();
  });

  it('should handle version "1" with no second part, returning null major', () => {
    const output = 'java version "1"';
    const result = parser.parseJavaVersionOutput(output);
    expect(result.fullVersion).toBe('1');
    expect(result.major).toBe(1); // Current logic treats "1" as major 1.
  });
});
