import { render, screen, waitFor } from '@testing-library/react';
import type { RenderResult } from '@testing-library/react';
import { vi } from 'vitest';
import type { Mock } from 'vitest';
import { ThorgMarkdownEditor, type UserEdit, type ThorgEditorProps } from '../../external/ThorgMarkdownEditor';
import { TEST_FRONTMATTER } from './testFrontmatter';
import { NO_OP_WIKI_LINK_RESOLVER } from './mockWikiLinkResolver';

/** Props that can be overridden when rendering the editor for tests. */
type OptionalEditorProps = Omit<Partial<ThorgEditorProps>, 'inMarkdown' | 'inFrontmatter' | 'wikiLinkResolver'>;

/** Result of rendering the editor for tests. */
export interface ReadyEditorResult {
  /** Mock function for onUserEdit - use to verify edit callbacks. */
  onUserEdit: Mock<(edit: UserEdit) => void>;
  /** The render result from @testing-library/react. */
  renderResult: RenderResult;
}

/**
 * Renders ThorgMarkdownEditor with test defaults and waits for it to be interactive.
 *
 * This helper encapsulates the "editor readiness" knowledge - if the readiness
 * criteria changes, only this function needs to be updated.
 *
 * @param inMarkdown - The markdown content to render
 * @param optionalProps - Optional props to override defaults (onUserEdit, onWikiLinkClick, etc.)
 * @returns Object with onUserEdit mock and render result
 *
 * @example
 * ```tsx
 * const { onUserEdit, renderResult } = await renderEditorAndWaitForReady('# Hello');
 * expect(screen.getByText('Hello')).toBeInTheDocument();
 * ```
 */
export async function renderEditorAndWaitForReady(
  inMarkdown: string,
  optionalProps: OptionalEditorProps = {},
): Promise<ReadyEditorResult> {
  const onUserEdit = (optionalProps.onUserEdit ?? vi.fn()) as Mock<(edit: UserEdit) => void>;

  const renderResult = render(
    <ThorgMarkdownEditor
      inMarkdown={inMarkdown}
      inFrontmatter={TEST_FRONTMATTER}
      wikiLinkResolver={NO_OP_WIKI_LINK_RESOLVER}
      onUserEdit={onUserEdit}
      {...optionalProps}
    />
  );

  await waitFor(
    () => {
      expect(screen.getByRole('textbox')).toBeInTheDocument();
    },
    { timeout: 3000 }
  );

  return { onUserEdit, renderResult };
}

/**
 * Waits for the Milkdown editor to be interactive.
 *
 * Use this when you need to render the editor manually but still want the
 * standard readiness check.
 */
export async function waitForEditorReady(): Promise<void> {
  await waitFor(
    () => {
      expect(screen.getByRole('textbox')).toBeInTheDocument();
    },
    { timeout: 3000 }
  );
}
