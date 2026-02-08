import { DevBootstrapApp } from './internal/dev';
import { getFixture } from './internal/dev/test-fixtures';

/**
 * Main app entry point for development.
 *
 * The DevBootstrapApp provides a two-panel editor for testing:
 * - Left: VSCode emulator (raw textarea)
 * - Right: ThorgMarkdownEditor (WYSIWYG)
 *
 * HTML elements can be tested via the [[html-elements-test]] wiki link
 * in the default document.
 *
 * Test fixtures can be loaded via URL query param:
 *   /?fixture=simple-table
 *   /?fixture=mermaid-with-paragraphs
 */
function App() {
  const fixtureId = new URLSearchParams(window.location.search).get('fixture');
  const fixture = fixtureId ? getFixture(fixtureId) : undefined;

  // Log warning for unknown fixture IDs in development
  if (import.meta.env.DEV && fixtureId && !fixture) {
    console.warn(`Unknown fixture ID: [${fixtureId}]. Falling back to DEFAULT_MARKDOWN.`);
  }

  return <DevBootstrapApp initialMarkdown={fixture?.markdown} />;
}

export default App;
