/**
 * Tests for wikiFeaturePlugins factory.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import { createWikiFeaturePlugins } from './wikiFeaturePlugins';
import { DEFAULT_WIKI_LINK_CONFIG, type WikiLinkConfig } from '@thorg/core-data-only';

describe('createWikiFeaturePlugins', () => {
  describe('GIVEN default config', () => {
    const config = DEFAULT_WIKI_LINK_CONFIG;

    it('WHEN called THEN returns plugins array', () => {
      const result = createWikiFeaturePlugins(config);
      expect(result.plugins).toBeDefined();
      expect(Array.isArray(result.plugins)).toBe(true);
    });

    it('WHEN called THEN returns transclusion plugin result', () => {
      const result = createWikiFeaturePlugins(config);
      expect(result.transclusion).toBeDefined();
      expect(result.transclusion.plugins).toBeDefined();
      expect(result.transclusion.nodeSchema).toBeDefined();
    });

    it('WHEN called THEN returns wikiLink plugin result', () => {
      const result = createWikiFeaturePlugins(config);
      expect(result.wikiLink).toBeDefined();
      expect(result.wikiLink.plugins).toBeDefined();
      expect(result.wikiLink.nodeSchema).toBeDefined();
    });

    it('WHEN called THEN combined plugins include both transclusion and wiki-link plugins', () => {
      const result = createWikiFeaturePlugins(config);

      // Combined plugins should be longer than either individual set
      const transclusionLength = result.transclusion.plugins.length;
      const wikiLinkLength = result.wikiLink.plugins.length;

      expect(result.plugins.length).toBe(transclusionLength + wikiLinkLength);
    });
  });

  describe('GIVEN beforeTarget config', () => {
    const config: WikiLinkConfig = { aliasPosition: 'beforeTarget' };

    it('WHEN called THEN returns valid plugins', () => {
      const result = createWikiFeaturePlugins(config);
      expect(result.plugins).toBeDefined();
      expect(result.plugins.length).toBeGreaterThan(0);
    });

    it('WHEN called THEN plugin results are created with the config', () => {
      const result = createWikiFeaturePlugins(config);

      // Verify the plugins exist (they're created with the config internally)
      expect(result.transclusion.nodeSchema).toBeDefined();
      expect(result.wikiLink.nodeSchema).toBeDefined();
    });
  });

  describe('GIVEN stable reference requirements', () => {
    it('WHEN called with same config object THEN returns new result each time', () => {
      const config = DEFAULT_WIKI_LINK_CONFIG;
      const result1 = createWikiFeaturePlugins(config);
      const result2 = createWikiFeaturePlugins(config);

      // Factory creates new instances each call (memoization is caller's responsibility)
      expect(result1).not.toBe(result2);
    });
  });
});
