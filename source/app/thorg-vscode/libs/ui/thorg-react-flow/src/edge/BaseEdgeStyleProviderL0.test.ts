import { describe, it, expect } from 'vitest';
import { GraphLinkType } from '@thorg/core-shared';
import { BaseEdgeStyleProviderL0 } from './BaseEdgeStyleProviderL0';
import { mockDarkTheme } from 'thorg_thorg-ui-test-tools';

describe('BaseEdgeStyleProviderL0', () => {
  describe('GIVEN a provider is created with a theme', () => {
    const theme = mockDarkTheme;
    const provider = new BaseEdgeStyleProviderL0(theme);

    describe('WHEN getting style for HIERARCHY_DOWN', () => {
      const style = provider.getRelationshipStyle(GraphLinkType.HIERARCHY_DOWN);

      it('THEN returns priority of 10', () => {
        expect(style.priority).toBe(10);
      });

      it('THEN uses default stroke color from theme', () => {
        expect(style.edgeConfig.style?.stroke).toBe(theme.edge.stroke.default);
      });

      it('THEN uses smoothstep type', () => {
        expect(style.edgeConfig.type).toBe('smoothstep');
      });

      it('THEN is not animated', () => {
        expect(style.edgeConfig.animated).toBe(false);
      });

      it('THEN has strokeWidth of 1', () => {
        expect(style.edgeConfig.style?.strokeWidth).toBe(1);
      });
    });

    describe('WHEN getting style for HIERARCHY_UP', () => {
      const style = provider.getRelationshipStyle(GraphLinkType.HIERARCHY_UP);

      it('THEN returns same priority as HIERARCHY_DOWN', () => {
        expect(style.priority).toBe(10);
      });

      it('THEN uses default stroke color from theme', () => {
        expect(style.edgeConfig.style?.stroke).toBe(theme.edge.stroke.default);
      });
    });

    describe('WHEN getting style for EMBED', () => {
      const style = provider.getRelationshipStyle(GraphLinkType.EMBED);

      it('THEN returns priority of 20 (higher than hierarchy)', () => {
        expect(style.priority).toBe(20);
      });

      it('THEN uses emphasis stroke color from theme', () => {
        expect(style.edgeConfig.style?.stroke).toBe(theme.edge.stroke.emphasis);
      });

      it('THEN has thicker strokeWidth of 4', () => {
        expect(style.edgeConfig.style?.strokeWidth).toBe(4);
      });
    });

    describe('WHEN getting style for EMBED_INCOMING', () => {
      const style = provider.getRelationshipStyle(GraphLinkType.EMBED_INCOMING);

      it('THEN returns same priority as EMBED', () => {
        expect(style.priority).toBe(20);
      });

      it('THEN uses same emphasis stroke as EMBED', () => {
        expect(style.edgeConfig.style?.stroke).toBe(theme.edge.stroke.emphasis);
      });
    });

    describe('WHEN getting style for UNNAMED_WIKI_LINK', () => {
      const style = provider.getRelationshipStyle(GraphLinkType.UNNAMED_WIKI_LINK);

      it('THEN returns lowest priority of 5', () => {
        expect(style.priority).toBe(5);
      });

      it('THEN uses emphasis stroke color', () => {
        expect(style.edgeConfig.style?.stroke).toBe(theme.edge.stroke.emphasis);
      });

      it('THEN has thin strokeWidth of 1', () => {
        expect(style.edgeConfig.style?.strokeWidth).toBe(1);
      });
    });

    describe('WHEN getting style for NAMED_WIKI_LINK', () => {
      const style = provider.getRelationshipStyle(GraphLinkType.NAMED_WIKI_LINK);

      it('THEN returns priority of 6 (higher than unnamed)', () => {
        expect(style.priority).toBe(6);
      });

      it('THEN has slightly thicker strokeWidth of 1.5', () => {
        expect(style.edgeConfig.style?.strokeWidth).toBe(1.5);
      });
    });

    describe('WHEN comparing wiki link priorities', () => {
      it('THEN named links have higher priority than unnamed', () => {
        const namedStyle = provider.getRelationshipStyle(GraphLinkType.NAMED_WIKI_LINK);
        const unnamedStyle = provider.getRelationshipStyle(GraphLinkType.UNNAMED_WIKI_LINK);
        expect(namedStyle.priority).toBeGreaterThan(unnamedStyle.priority);
      });

      it('THEN incoming named links have same priority as outgoing named', () => {
        const outgoing = provider.getRelationshipStyle(GraphLinkType.NAMED_WIKI_LINK);
        const incoming = provider.getRelationshipStyle(GraphLinkType.NAMED_WIKI_LINK_INCOMING);
        expect(outgoing.priority).toBe(incoming.priority);
      });

      it('THEN incoming unnamed links have same priority as outgoing unnamed', () => {
        const outgoing = provider.getRelationshipStyle(GraphLinkType.UNNAMED_WIKI_LINK);
        const incoming = provider.getRelationshipStyle(GraphLinkType.UNNAMED_WIKI_LINK_INCOMING);
        expect(outgoing.priority).toBe(incoming.priority);
      });
    });

    describe('WHEN comparing relationship type priorities', () => {
      it('THEN embed has higher priority than hierarchy', () => {
        const embedStyle = provider.getRelationshipStyle(GraphLinkType.EMBED);
        const hierarchyStyle = provider.getRelationshipStyle(GraphLinkType.HIERARCHY_DOWN);
        expect(embedStyle.priority).toBeGreaterThan(hierarchyStyle.priority);
      });

      it('THEN hierarchy has higher priority than wiki links', () => {
        const hierarchyStyle = provider.getRelationshipStyle(GraphLinkType.HIERARCHY_DOWN);
        const wikiLinkStyle = provider.getRelationshipStyle(GraphLinkType.NAMED_WIKI_LINK);
        expect(hierarchyStyle.priority).toBeGreaterThan(wikiLinkStyle.priority);
      });
    });
  });
});
