# Phase 0: Dev Bootstrap Setup

**Reference**: [wiki-link-high-level-plan.md](../../wiki-link-high-level-plan.md) > Implementation Phases > Phase 0

---

## Objective

Establish development testing infrastructure to enable interactive testing throughout wiki-link implementation.

---

## Key Deliverables

1. **DevWikiResolver**: Mock `WikiLinkResolver` implementation
2. **DevBootstrapApp integration**: Wire resolver props into existing dev app
3. **Sample test markdown**: Pre-populated content exercising wiki link scenarios
4. **Navigation support**: Click handler that navigates between dev notes

---

## Requirements

### DevWikiResolver
- Implement `WikiLinkResolver` interface as defined in high-level plan
- Include mock notes database covering all test scenarios (see supporting doc)
- Support: basic links, aliased links, transclusion, loop detection, non-existent links

### DevBootstrapApp Updates
- Accept and pass through: `wikiLinkResolver`, `currentNoteId`, `onWikiLinkClick` props
- Note: Actual `ThorgMarkdownEditor` props won't exist yet—prepare integration points
- Console log wiki link clicks for debugging

---

## Acceptance Criteria

- [ ] `DevWikiResolver.ts` exists in `src/internal/dev/` and implements `WikiLinkResolver` interface
- [ ] `DEV_NOTES` contains mock notes for all test scenarios listed in supporting doc
- [ ] `DevBootstrapApp` ready to wire resolver once editor supports it
- [ ] Navigation handler implemented (console.log + state updates)
- [ ] Sample test markdown document available for manual testing
- [ ] Unit tests verify `DevWikiResolver.getMetadataForWikiLink()` returns correct data
- [ ] Unit tests verify `DevWikiResolver.getContent()` returns correct markdown

---

## Supporting Documentation

- **Detailed specification**: [`./supporting/dev-wiki-resolver.md`](../../supporting/dev-wiki-resolver.md)
- **Interface definitions**: High-level plan "Key Interface" section

---

## Out of Scope (This Phase)

- Actual wiki-link parsing/rendering (Phase 2+)
- CSS styling (Phase 1)
- Back navigation / breadcrumbs (V2)
