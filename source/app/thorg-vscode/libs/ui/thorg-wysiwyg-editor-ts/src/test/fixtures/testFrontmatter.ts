import type { NoteFrontmatter } from '@thorg/core-data-only';

/** Default frontmatter for tests that don't need specific values. */
export const TEST_FRONTMATTER: NoteFrontmatter = {
  id: 'test-note-001',
  title: 'Test Note',
};

/** Creates a test frontmatter with the specified id and optional title. */
export function createTestFrontmatter(id: string, title?: string): NoteFrontmatter {
  return { id, title };
}
