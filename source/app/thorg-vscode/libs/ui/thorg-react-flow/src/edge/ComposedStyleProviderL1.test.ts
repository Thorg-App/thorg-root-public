import { describe, it, expect, beforeEach } from 'vitest';
import { GraphLinkType } from '@thorg/core-shared';
import { ComposedStyleProviderL1 } from './ComposedStyleProviderL1';
import { BaseEdgeStyleProviderL0 } from './BaseEdgeStyleProviderL0';
import { ThemeProperties } from '@thorg/core-data-only';
import { mockDarkTheme, mockLightTheme } from 'thorg_thorg-ui-test-tools';

describe('ComposedStyleProviderL1', () => {
  let theme: ThemeProperties;
  let baseProvider: BaseEdgeStyleProviderL0;
  let composedProvider: ComposedStyleProviderL1;

  beforeEach(() => {
    theme = mockDarkTheme;
    baseProvider = new BaseEdgeStyleProviderL0(theme);
    composedProvider = new ComposedStyleProviderL1(baseProvider, theme);
  });

  describe('GIVEN empty relationship array', () => {
    describe('WHEN getting composed edge style', () => {
      const result = () => composedProvider.getComposedEdgeStyle([]);

      it('THEN returns fallback style with faded stroke', () => {
        expect(result().edgeConfig.style?.stroke).toBe(theme.edge.stroke.faded);
      });

      it('THEN returns animated fallback edge', () => {
        expect(result().edgeConfig.animated).toBe(true);
      });

      it('THEN returns smoothstep type', () => {
        expect(result().edgeConfig.type).toBe('smoothstep');
      });

      it('THEN returns empty appliedModifiers array', () => {
        expect(result().appliedModifiers).toEqual([]);
      });

      it('THEN returns strokeWidth of 1', () => {
        expect(result().edgeConfig.style?.strokeWidth).toBe(1);
      });
    });
  });

  describe('GIVEN single relationship type', () => {
    describe('WHEN getting style for HIERARCHY_DOWN only', () => {
      const result = () => composedProvider.getComposedEdgeStyle([GraphLinkType.HIERARCHY_DOWN]);

      it('THEN uses HIERARCHY_DOWN as base style', () => {
        expect(result().appliedModifiers).toContain('base:HIERARCHY_DOWN');
      });

      it('THEN uses default stroke color', () => {
        expect(result().edgeConfig.style?.stroke).toBe(theme.edge.stroke.default);
      });

      it('THEN edge is not animated', () => {
        expect(result().edgeConfig.animated).toBe(false);
      });

      it('THEN includes theme in data', () => {
        expect(result().edgeConfig.data?.theme).toBe(theme);
      });
    });

    describe('WHEN getting style for EMBED only', () => {
      const result = () => composedProvider.getComposedEdgeStyle([GraphLinkType.EMBED]);

      it('THEN uses EMBED as base style', () => {
        expect(result().appliedModifiers).toContain('base:EMBED');
      });

      it('THEN uses emphasis stroke color', () => {
        expect(result().edgeConfig.style?.stroke).toBe(theme.edge.stroke.emphasis);
      });

      it('THEN has thicker stroke width of 4', () => {
        expect(result().edgeConfig.style?.strokeWidth).toBe(4);
      });
    });

    describe('WHEN getting style for UNNAMED_WIKI_LINK only', () => {
      const result = () => composedProvider.getComposedEdgeStyle([GraphLinkType.UNNAMED_WIKI_LINK]);

      it('THEN uses UNNAMED_WIKI_LINK as base style', () => {
        expect(result().appliedModifiers).toContain('base:UNNAMED_WIKI_LINK');
      });
    });
  });

  describe('GIVEN multiple relationship types', () => {
    describe('WHEN combining HIERARCHY_DOWN and EMBED', () => {
      const result = () =>
        composedProvider.getComposedEdgeStyle([GraphLinkType.HIERARCHY_DOWN, GraphLinkType.EMBED]);

      it('THEN selects EMBED as base (higher priority)', () => {
        expect(result().appliedModifiers[0]).toBe('base:EMBED');
      });

      it('THEN applies hierarchy modifier for embed combination', () => {
        expect(result().appliedModifiers).toContain('hierarchy-style:HIERARCHY_DOWN');
      });

      it('THEN uses stripe pattern for embed+hierarchy', () => {
        expect(result().edgeConfig.style?.stroke).toBe('url(#embed-hierarchy-stripe-pattern)');
      });

      it('THEN removes strokeDasharray when hierarchy modifier applied', () => {
        expect(result().edgeConfig.style?.strokeDasharray).toBeUndefined();
      });

      it('THEN has strokeWidth of 4 from modifier', () => {
        expect(result().edgeConfig.style?.strokeWidth).toBe(4);
      });
    });

    describe('WHEN combining EMBED and HIERARCHY_DOWN (reversed order)', () => {
      const result = () =>
        composedProvider.getComposedEdgeStyle([GraphLinkType.EMBED, GraphLinkType.HIERARCHY_DOWN]);

      it('THEN still selects EMBED as base (priority-based, not order-based)', () => {
        expect(result().appliedModifiers[0]).toBe('base:EMBED');
      });

      it('THEN still applies hierarchy modifier', () => {
        expect(result().appliedModifiers).toContain('hierarchy-style:HIERARCHY_DOWN');
      });
    });

    describe('WHEN combining HIERARCHY_DOWN and UNNAMED_WIKI_LINK', () => {
      const result = () =>
        composedProvider.getComposedEdgeStyle([GraphLinkType.HIERARCHY_DOWN, GraphLinkType.UNNAMED_WIKI_LINK]);

      it('THEN selects HIERARCHY_DOWN as base (priority 10 > 5)', () => {
        expect(result().appliedModifiers[0]).toBe('base:HIERARCHY_DOWN');
      });

      it('THEN does not apply hierarchy modifier (no embed present)', () => {
        const modifiers = result().appliedModifiers;
        expect(modifiers.some((m) => m.includes('hierarchy-style'))).toBe(false);
      });
    });

    describe('WHEN combining EMBED_INCOMING and HIERARCHY_UP', () => {
      const result = () =>
        composedProvider.getComposedEdgeStyle([GraphLinkType.EMBED_INCOMING, GraphLinkType.HIERARCHY_UP]);

      it('THEN selects EMBED_INCOMING as base (priority 20 > 10)', () => {
        expect(result().appliedModifiers[0]).toBe('base:EMBED_INCOMING');
      });

      it('THEN applies hierarchy modifier (embed present triggers condition)', () => {
        expect(result().appliedModifiers).toContain('hierarchy-style:HIERARCHY_UP');
      });

      it('THEN uses stripe pattern', () => {
        expect(result().edgeConfig.style?.stroke).toBe('url(#embed-hierarchy-stripe-pattern)');
      });
    });

    describe('WHEN combining three relationship types', () => {
      const result = () =>
        composedProvider.getComposedEdgeStyle([
          GraphLinkType.UNNAMED_WIKI_LINK,
          GraphLinkType.HIERARCHY_DOWN,
          GraphLinkType.EMBED,
        ]);

      it('THEN selects highest priority (EMBED) as base', () => {
        expect(result().appliedModifiers[0]).toBe('base:EMBED');
      });

      it('THEN applies hierarchy modifier once', () => {
        const hierarchyModifiers = result().appliedModifiers.filter((m) => m.includes('hierarchy-style'));
        expect(hierarchyModifiers.length).toBe(1);
      });
    });

    describe('WHEN combining two wiki link types', () => {
      const result = () =>
        composedProvider.getComposedEdgeStyle([GraphLinkType.UNNAMED_WIKI_LINK, GraphLinkType.NAMED_WIKI_LINK]);

      it('THEN selects NAMED_WIKI_LINK as base (priority 6 > 5)', () => {
        expect(result().appliedModifiers[0]).toBe('base:NAMED_WIKI_LINK');
      });

      it('THEN no modifiers applied (wiki links have empty modifier arrays)', () => {
        expect(result().appliedModifiers.length).toBe(1); // only base
      });
    });
  });

  describe('GIVEN modifier application', () => {
    describe('WHEN hierarchy modifier condition checks for EMBED presence', () => {
      it('THEN modifier applies when EMBED is in relationships', () => {
        const styleResult = composedProvider.getComposedEdgeStyle([GraphLinkType.HIERARCHY_DOWN, GraphLinkType.EMBED]);
        expect(styleResult.appliedModifiers).toContain('hierarchy-style:HIERARCHY_DOWN');
      });

      it('THEN modifier applies when EMBED_INCOMING is in relationships', () => {
        const styleResult = composedProvider.getComposedEdgeStyle([
          GraphLinkType.HIERARCHY_DOWN,
          GraphLinkType.EMBED_INCOMING,
        ]);
        expect(styleResult.appliedModifiers).toContain('hierarchy-style:HIERARCHY_DOWN');
      });

      it('THEN modifier does NOT apply when no embed types present', () => {
        const styleResult = composedProvider.getComposedEdgeStyle([
          GraphLinkType.HIERARCHY_DOWN,
          GraphLinkType.NAMED_WIKI_LINK,
        ]);
        expect(styleResult.appliedModifiers.some((m) => m.includes('hierarchy-style'))).toBe(false);
      });
    });

    describe('WHEN modifiers are applied', () => {
      it('THEN relationships array is passed to edgeConfig data', () => {
        const relationships = [GraphLinkType.HIERARCHY_DOWN, GraphLinkType.EMBED];
        const styleResult = composedProvider.getComposedEdgeStyle(relationships);

        // After modifiers, data should include relationships
        expect(styleResult.edgeConfig.data?.relationships).toEqual(relationships);
      });
    });
  });

  describe('GIVEN same relationship types with different themes', () => {
    it('THEN different themes produce different stroke colors', () => {
      const provider1 = new ComposedStyleProviderL1(new BaseEdgeStyleProviderL0(mockDarkTheme), mockDarkTheme);
      const provider2 = new ComposedStyleProviderL1(new BaseEdgeStyleProviderL0(mockLightTheme), mockLightTheme);

      const result1 = provider1.getComposedEdgeStyle([GraphLinkType.HIERARCHY_DOWN]);
      const result2 = provider2.getComposedEdgeStyle([GraphLinkType.HIERARCHY_DOWN]);

      expect(result1.edgeConfig.style?.stroke).not.toBe(result2.edgeConfig.style?.stroke);
    });
  });

  describe('GIVEN all GraphLinkType values', () => {
    it('THEN provider handles all types without error', () => {
      const allTypes = Object.values(GraphLinkType);
      expect(() => composedProvider.getComposedEdgeStyle(allTypes)).not.toThrow();
    });

    it('THEN all types can be individually processed', () => {
      const allTypes = Object.values(GraphLinkType);
      for (const linkType of allTypes) {
        const result = composedProvider.getComposedEdgeStyle([linkType]);
        expect(result.appliedModifiers[0]).toBe(`base:${linkType}`);
      }
    });
  });
});
