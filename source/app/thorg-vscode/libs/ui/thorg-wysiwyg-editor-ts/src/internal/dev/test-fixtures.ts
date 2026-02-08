/**
 * Test fixtures for E2E tests.
 *
 * Each fixture provides focused, minimal content for specific test scenarios,
 * avoiding the complexity of DEFAULT_MARKDOWN which contains wiki-links,
 * transclusions, and mermaid diagrams that can cause flaky tests.
 *
 * Usage in E2E tests:
 *   await page.goto('/?fixture=simple-table');
 *
 * Usage via helper:
 *   await gotoWithFixture(page, 'simple-table');
 */

/**
 * Fixture IDs as a literal type for type safety.
 * Add new fixture IDs here when creating new fixtures.
 */
export type FixtureId =
  | 'simple-table'
  | 'mermaid-with-paragraphs'
  | 'craft-table'
  | 'craft-transclusion'
  | 'craft-transclusion-nested';

/**
 * A test fixture definition.
 */
export interface TestFixture {
  /** Unique fixture identifier used in URL query param */
  readonly id: FixtureId;
  /** Human-readable description of what this fixture tests */
  readonly description: string;
  /** The markdown content to load */
  readonly markdown: string;
}

/**
 * Simple table without wiki-links or transclusions.
 * Used for table navigation tests (T-N1, T-N2, T-N3).
 *
 * Table structure:
 *   Row 0 (header): Col A | Col B
 *   Row 1 (data):   A1    | B1
 *   Row 2 (data):   A2    | B2
 *
 * Cell indices (0-based, counting th and td):
 *   0: Col A, 1: Col B
 *   2: A1,    3: B1
 *   4: A2,    5: B2
 */
const SIMPLE_TABLE_FIXTURE: TestFixture = {
  id: 'simple-table',
  description: 'Simple 2x2 table with plain text cells for table navigation tests',
  markdown: `# Simple Table Test

| Col A | Col B |
| ----- | ----- |
| A1    | B1    |
| A2    | B2    |
`,
};

/**
 * Mermaid block with paragraphs above and below.
 * Used for mermaid entry tests (M-E3, M-E4).
 *
 * Structure:
 *   - Paragraph above the mermaid block (for ArrowDown entry)
 *   - Mermaid diagram
 *   - Paragraph below the mermaid block (for ArrowUp entry)
 */
const MERMAID_WITH_PARAGRAPHS_FIXTURE: TestFixture = {
  id: 'mermaid-with-paragraphs',
  description: 'Mermaid block with paragraphs above and below for cursor entry tests',
  markdown: `Paragraph above the mermaid block.

\`\`\`mermaid
graph TD
    A --> B
\`\`\`

Paragraph below the mermaid block.
`,
};

/**
 * Multi-column table for verifying Craft scholarly table design.
 *
 * Table structure:
 *   Row 0 (header): Category | Topic | Status
 *   Row 1 (data):   Philosophy | Epistemology | Active
 *   Row 2 (data):   Philosophy | Ethics | Active
 *   Row 3 (data):   Science | Physics | Review
 *   Row 4 (data):   Science | Biology | Draft
 *
 * Why 3 columns + 4 rows: verifies both horizontal rules (row separators)
 * and absence of vertical borders (column separators), plus header-to-body
 * separator emphasis.
 */
const CRAFT_TABLE_FIXTURE: TestFixture = {
  id: 'craft-table',
  description: 'Multi-column table for verifying Craft scholarly table design',
  markdown: `# Craft Table Design

| Category | Topic | Status |
| -------- | ----- | ------ |
| Philosophy | Epistemology | Active |
| Philosophy | Ethics | Active |
| Science | Physics | Review |
| Science | Biology | Draft |
`,
};

/**
 * Single transclusion for verifying Craft scholarly transclusion design.
 *
 * Isolates a single transclusion to verify: left-border-only, diamond marks,
 * scholarly source pill with "source:" prefix, transparent background,
 * no card styling.
 */
const CRAFT_TRANSCLUSION_FIXTURE: TestFixture = {
  id: 'craft-transclusion',
  description: 'Single transclusion for verifying Craft scholarly transclusion design',
  markdown: `# Craft Transclusion Design

Some introductory paragraph before the transclusion.

![[tips-and-tricks]]

Some paragraph after the transclusion.
`,
};

/**
 * Nested transclusions for verifying nesting level accent colors.
 *
 * The `features` note contains nested transclusions, allowing verification
 * that accent colors change per nesting level and left-border color adapts.
 */
const CRAFT_TRANSCLUSION_NESTED_FIXTURE: TestFixture = {
  id: 'craft-transclusion-nested',
  description: 'Nested transclusions for verifying nesting level accent colors',
  markdown: `# Nested Transclusion Design

![[features]]
`,
};

/**
 * Registry of all test fixtures.
 * Key is the fixture ID used in URL: /?fixture=<key>
 */
export const TEST_FIXTURES: ReadonlyMap<FixtureId, TestFixture> = new Map([
  [SIMPLE_TABLE_FIXTURE.id, SIMPLE_TABLE_FIXTURE],
  [MERMAID_WITH_PARAGRAPHS_FIXTURE.id, MERMAID_WITH_PARAGRAPHS_FIXTURE],
  [CRAFT_TABLE_FIXTURE.id, CRAFT_TABLE_FIXTURE],
  [CRAFT_TRANSCLUSION_FIXTURE.id, CRAFT_TRANSCLUSION_FIXTURE],
  [CRAFT_TRANSCLUSION_NESTED_FIXTURE.id, CRAFT_TRANSCLUSION_NESTED_FIXTURE],
]);

/**
 * Gets a fixture by ID, returning undefined for unknown IDs.
 * This provides a type-safe way to look up fixtures.
 */
export function getFixture(id: string): TestFixture | undefined {
  return TEST_FIXTURES.get(id as FixtureId);
}
