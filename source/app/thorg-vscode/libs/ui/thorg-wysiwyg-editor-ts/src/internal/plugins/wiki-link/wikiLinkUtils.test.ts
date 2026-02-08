/**
 * Unit tests for wiki-link utility functions.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import {
  extractTargetAndAlias,
  serializeWikiLinkSyntax,
  serializeTransclusionSyntax,
} from './wikiLinkUtils';
import type { AliasPosition } from '@thorg/core-data-only';

describe('wikiLinkUtils', () => {
  describe('extractTargetAndAlias', () => {
    describe('GIVEN afterTarget alias position', () => {
      const aliasPosition: AliasPosition = 'afterTarget';

      describe('WHEN wiki-link has no alias [[note]]', () => {
        it('THEN target is group1 and alias is empty', () => {
          const result = extractTargetAndAlias('note', undefined, aliasPosition);
          expect(result).toEqual({ target: 'note', alias: '' });
        });

        it('THEN handles empty string group2 same as undefined', () => {
          const result = extractTargetAndAlias('note', '', aliasPosition);
          expect(result).toEqual({ target: 'note', alias: '' });
        });
      });

      describe('WHEN wiki-link has alias [[note|display]]', () => {
        it('THEN target is group1 and alias is group2', () => {
          const result = extractTargetAndAlias('note', 'display', aliasPosition);
          expect(result).toEqual({ target: 'note', alias: 'display' });
        });
      });

      describe('WHEN wiki-link has multiple pipes [[a|b|c]]', () => {
        // The regex captures: group1 = 'a', group2 = 'b|c' (everything after first |)
        it('THEN first pipe is divider, rest is alias', () => {
          const result = extractTargetAndAlias('a', 'b|c', aliasPosition);
          expect(result).toEqual({ target: 'a', alias: 'b|c' });
        });
      });
    });

    describe('GIVEN beforeTarget alias position', () => {
      const aliasPosition: AliasPosition = 'beforeTarget';

      describe('WHEN wiki-link has no alias [[note]]', () => {
        it('THEN target is group1 and alias is empty (same as afterTarget)', () => {
          const result = extractTargetAndAlias('note', undefined, aliasPosition);
          expect(result).toEqual({ target: 'note', alias: '' });
        });
      });

      describe('WHEN wiki-link has alias [[display|note]]', () => {
        it('THEN target is group2 and alias is group1', () => {
          const result = extractTargetAndAlias('display', 'note', aliasPosition);
          expect(result).toEqual({ target: 'note', alias: 'display' });
        });
      });

      describe('WHEN wiki-link has multiple pipes [[a|b|c]]', () => {
        // The regex captures: group1 = 'a', group2 = 'b|c'
        // In beforeTarget mode: alias = 'a', target = 'b|c'
        it('THEN first part is alias, rest is target', () => {
          const result = extractTargetAndAlias('a', 'b|c', aliasPosition);
          expect(result).toEqual({ target: 'b|c', alias: 'a' });
        });
      });
    });

    describe('GIVEN edge cases', () => {
      it('THEN handles empty group1 with empty alias', () => {
        const result = extractTargetAndAlias('', undefined, 'afterTarget');
        expect(result).toEqual({ target: '', alias: '' });
      });

      it('THEN handles whitespace target', () => {
        const result = extractTargetAndAlias('  note  ', 'alias', 'afterTarget');
        expect(result).toEqual({ target: '  note  ', alias: 'alias' });
      });
    });
  });

  describe('serializeWikiLinkSyntax', () => {
    describe('GIVEN afterTarget alias position', () => {
      const aliasPosition: AliasPosition = 'afterTarget';

      it('WHEN no alias THEN serializes as [[target]]', () => {
        const result = serializeWikiLinkSyntax('note', '', aliasPosition);
        expect(result).toBe('[[note]]');
      });

      it('WHEN has alias THEN serializes as [[target|alias]]', () => {
        const result = serializeWikiLinkSyntax('note', 'display', aliasPosition);
        expect(result).toBe('[[note|display]]');
      });

      it('WHEN alias contains pipe THEN preserves pipe in alias', () => {
        const result = serializeWikiLinkSyntax('a', 'b|c', aliasPosition);
        expect(result).toBe('[[a|b|c]]');
      });
    });

    describe('GIVEN beforeTarget alias position', () => {
      const aliasPosition: AliasPosition = 'beforeTarget';

      it('WHEN no alias THEN serializes as [[target]]', () => {
        const result = serializeWikiLinkSyntax('note', '', aliasPosition);
        expect(result).toBe('[[note]]');
      });

      it('WHEN has alias THEN serializes as [[alias|target]]', () => {
        const result = serializeWikiLinkSyntax('note', 'display', aliasPosition);
        expect(result).toBe('[[display|note]]');
      });

      it('WHEN target contains pipe THEN preserves pipe in target', () => {
        const result = serializeWikiLinkSyntax('b|c', 'a', aliasPosition);
        expect(result).toBe('[[a|b|c]]');
      });
    });
  });

  describe('serializeTransclusionSyntax', () => {
    describe('GIVEN afterTarget alias position', () => {
      const aliasPosition: AliasPosition = 'afterTarget';

      it('WHEN no alias THEN serializes as ![[target]]', () => {
        const result = serializeTransclusionSyntax('note', '', aliasPosition);
        expect(result).toBe('![[note]]');
      });

      it('WHEN has alias THEN serializes as ![[target|alias]]', () => {
        const result = serializeTransclusionSyntax('note', 'display', aliasPosition);
        expect(result).toBe('![[note|display]]');
      });
    });

    describe('GIVEN beforeTarget alias position', () => {
      const aliasPosition: AliasPosition = 'beforeTarget';

      it('WHEN no alias THEN serializes as ![[target]]', () => {
        const result = serializeTransclusionSyntax('note', '', aliasPosition);
        expect(result).toBe('![[note]]');
      });

      it('WHEN has alias THEN serializes as ![[alias|target]]', () => {
        const result = serializeTransclusionSyntax('note', 'display', aliasPosition);
        expect(result).toBe('![[display|note]]');
      });
    });
  });

  describe('Round-trip tests', () => {
    describe('GIVEN afterTarget mode', () => {
      const aliasPosition: AliasPosition = 'afterTarget';

      it('WHEN extracting and serializing [[note|display]] THEN round-trips correctly', () => {
        // Simulate regex capture: group1='note', group2='display'
        const extracted = extractTargetAndAlias('note', 'display', aliasPosition);
        const serialized = serializeWikiLinkSyntax(extracted.target, extracted.alias, aliasPosition);
        expect(serialized).toBe('[[note|display]]');
      });

      it('WHEN extracting and serializing [[note]] THEN round-trips correctly', () => {
        const extracted = extractTargetAndAlias('note', undefined, aliasPosition);
        const serialized = serializeWikiLinkSyntax(extracted.target, extracted.alias, aliasPosition);
        expect(serialized).toBe('[[note]]');
      });

      it('WHEN extracting and serializing [[a|b|c]] THEN round-trips correctly', () => {
        const extracted = extractTargetAndAlias('a', 'b|c', aliasPosition);
        const serialized = serializeWikiLinkSyntax(extracted.target, extracted.alias, aliasPosition);
        expect(serialized).toBe('[[a|b|c]]');
      });
    });

    describe('GIVEN beforeTarget mode', () => {
      const aliasPosition: AliasPosition = 'beforeTarget';

      it('WHEN extracting and serializing [[display|note]] THEN round-trips correctly', () => {
        // Simulate regex capture: group1='display', group2='note'
        const extracted = extractTargetAndAlias('display', 'note', aliasPosition);
        const serialized = serializeWikiLinkSyntax(extracted.target, extracted.alias, aliasPosition);
        expect(serialized).toBe('[[display|note]]');
      });

      it('WHEN extracting and serializing [[note]] THEN round-trips correctly', () => {
        const extracted = extractTargetAndAlias('note', undefined, aliasPosition);
        const serialized = serializeWikiLinkSyntax(extracted.target, extracted.alias, aliasPosition);
        expect(serialized).toBe('[[note]]');
      });

      it('WHEN extracting and serializing [[a|b|c]] THEN round-trips correctly', () => {
        // beforeTarget: group1='a' is alias, group2='b|c' is target
        const extracted = extractTargetAndAlias('a', 'b|c', aliasPosition);
        const serialized = serializeWikiLinkSyntax(extracted.target, extracted.alias, aliasPosition);
        expect(serialized).toBe('[[a|b|c]]');
      });
    });
  });
});
