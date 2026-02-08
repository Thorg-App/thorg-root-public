/**
 * Mock notes database for development testing.
 *
 * Defines the dev note data model and all mock note entries used by
 * DevWikiResolver and DevBootstrapApp.
 */

/**
 * Internal representation of a development test note.
 */
export interface DevNote {
  readonly id: string;
  readonly title: string;
  readonly vaultName: string;
  readonly path: string;
  readonly content: string;
}

/**
 * HTML elements test content.
 *
 * Tests all supported HTML inline elements: images, breaks, marks, sub/sup.
 * Accessible via [[html-elements-test]] wiki link from the main dev document.
 */
export const HTML_ELEMENTS_TEST_CONTENT = `# HTML Elements Test

## Images

### HTML Image with Dimensions

<img src="http://glassthought.com/assets/images/thoughts-words-actions-habits-character-1.png" width="300" height="200" alt="Placeholder image with dimensions">

### HTML Image without Dimensions

<img src="http://glassthought.com/assets/images/thoughts-words-actions-habits-character-1.png" alt="Placeholder without dimensions">

### Standard Markdown Image

![Standard markdown image](http://glassthought.com/assets/images/thoughts-words-actions-habits-character-1.png)

## Line Breaks

### HTML Break Tag

Line one<br>Line two<br>Line three

### Multiple Breaks in Paragraph

First line<br><br>Third line (after empty line)

## Text Formatting Marks

### Highlight Mark

This is <mark>highlighted text</mark> in a paragraph.

Multiple highlights: <mark>first</mark> and <mark>second</mark> and <mark>third</mark>.

### Insert/Underline Mark

This is <ins>inserted text</ins> (underlined).

Using u tag: <u>underlined text</u> (renders same as ins).

### Keyboard Mark

Press <kbd>Ctrl</kbd>+<kbd>C</kbd> to copy, <kbd>Ctrl</kbd>+<kbd>V</kbd> to paste.

### Combined Marks

<mark><ins>Highlighted and underlined</ins></mark>

<kbd><mark>Highlighted keyboard</mark></kbd>

## Subscript and Superscript

### Chemical Formulas (Subscript)

Water: H<sub>2</sub>O

Carbon dioxide: CO<sub>2</sub>

Sulfuric acid: H<sub>2</sub>SO<sub>4</sub>

### Mathematical Exponents (Superscript)

10<sup>3</sup> = 1000

E = mc<sup>2</sup>

x<sup>2</sup> + y<sup>2</sup> = z<sup>2</sup>

### Combined Sub and Sup

Isotope notation: <sup>14</sup>C (Carbon-14)

A<sub>i</sub><sup>2</sup> (indexed and squared)

## Edge Cases

### Empty Content (should render as empty marks)

Empty mark: <mark></mark>

Empty kbd: <kbd></kbd>

### Nested with Bold/Italic

<mark>**Bold inside mark**</mark>

<ins>*Italic inside ins*</ins>

<sub>**Bold subscript**</sub>

### HTML Mixed with Markdown

Regular text with **bold** and <mark>highlight</mark> and *italic*.

## Round-Trip Verification

The following should preserve their HTML format on save:

1. \`<img>\` with dimensions → stays as HTML
2. \`<br>\` → stays as \`<br>\`
3. \`<mark>\` → stays as \`<mark>\`
4. \`<ins>\` and \`<u>\` → both become \`<ins>\`
5. \`<kbd>\` → stays as \`<kbd>\`
6. \`<sub>\` → stays as \`<sub>\`
7. \`<sup>\` → stays as \`<sup>\`
`;

/** Derives the mock file path for a dev note from its vault and target name. */
function mockNotePath(vaultName: string, target: string): string {
  return `/mock/${vaultName}/${target}.md`;
}

/**
 * Mock notes database for development testing.
 * Keys are wiki link targets (note names), values are arrays of notes.
 * Single-vault notes are length-1 arrays; multi-vault notes have 2+ entries.
 */
export const DEV_NOTES: Record<string, readonly DevNote[]> = {
  'html-elements-test': [{
    id: 'note-html-001',
    title: 'HTML Elements Test',
    vaultName: 'default-vault',
    path: mockNotePath('default-vault', 'html-elements-test'),
    content: HTML_ELEMENTS_TEST_CONTENT
  }],
  'welcome': [{
    id: 'note-001',
    title: 'Welcome Note',
    vaultName: 'default-vault',
    path: mockNotePath('default-vault', 'welcome'),
    content: '# Welcome\n\nThis is the welcome note.\n\nSee also: [[getting-started]]'
  }],
  'getting-started': [{
    id: 'note-002',
    title: 'Getting Started Guide',
    vaultName: 'default-vault',
    path: mockNotePath('default-vault', 'getting-started'),
    content: '# Getting Started\n\nFollow these steps:\n\n1. Read [[welcome]]\n2. Check [[features]]\n3. Explore [[tips-and-tricks]]'
  }],
  'features': [{
    id: 'note-003',
    title: 'Features Overview',
    vaultName: 'default-vault',
    path: mockNotePath('default-vault', 'features'),
    content: '# Features\n\n- Wiki links: [[welcome]]\n- Transclusion in list (indented): ![[tips-and-tricks]]\n\nTransclusion outside of list\n\n![[tips-and-tricks]] \n- Nested content'
  }],
  'tips-and-tricks': [{
    id: 'note-004',
    title: 'Tips and Tricks',
    vaultName: 'default-vault',
    path: mockNotePath('default-vault', 'tips-and-tricks'),
    content: '## Pro Tips\n\n- Use `[[note]]` for links\n- Use `![[note]]` for embedding\n- **Bold** and *italic* work too!'
  }],
  'loop-test-a': [{
    id: 'note-005',
    title: 'Loop Test A',
    vaultName: 'default-vault',
    path: mockNotePath('default-vault', 'loop-test-a'),
    content: '# Loop A\n\nThis embeds B: ![[loop-test-b]]'
  }],
  'loop-test-b': [{
    id: 'note-006',
    title: 'Loop Test B',
    vaultName: 'default-vault',
    path: mockNotePath('default-vault', 'loop-test-b'),
    content: '# Loop B\n\nThis embeds A (creates loop): ![[loop-test-a]]'
  }],
  'deep-nest': [{
    id: 'note-007',
    title: 'Deep Nesting Test',
    vaultName: 'default-vault',
    path: mockNotePath('default-vault', 'deep-nest'),
    content: '# Deep\n\n![[features]]'
  }],
  'self-reference': [{
    id: 'note-008',
    title: 'Self Reference Test',
    vaultName: 'default-vault',
    path: mockNotePath('default-vault', 'self-reference'),
    content: '# Self\n\nThis tries to embed itself: ![[self-reference]]'
  }],
  'shared-concept': [
    {
      id: 'note-shared-work',
      title: 'Shared Concept (Work)',
      vaultName: 'work-vault',
      path: mockNotePath('work-vault', 'shared-concept'),
      content: '# Shared Concept\n\nWork-related perspective on this concept.\n\nSee also: [[features]]\n\n![[multi-with-loop]]'
    },
    {
      id: 'note-shared-personal',
      title: 'Shared Concept (Personal)',
      vaultName: 'personal-vault',
      path: mockNotePath('personal-vault', 'shared-concept'),
      content: '# Shared Concept\n\nPersonal perspective on this concept.\n\nRelated: [[tips-and-tricks]]'
    }
  ],
  'multi-with-loop': [
    {
      id: 'note-multi-loop-a',
      title: 'Multi Loop (Vault A)',
      vaultName: 'vault-a',
      path: mockNotePath('vault-a', 'multi-with-loop'),
      content: '# Multi Loop A\n\nThis embeds itself: ![[multi-with-loop]]'
    },
    {
      id: 'note-multi-loop-b',
      title: 'Multi Loop (Vault B)',
      vaultName: 'vault-b',
      path: mockNotePath('vault-b', 'multi-with-loop'),
      content: '# Multi Loop B\n\nClean content, no self-reference.'
    }
  ]
};

/**
 * ID for the initial dev bootstrap document (not in DEV_NOTES).
 * Represents the "unsaved" test document shown when dev app first loads.
 */
export const DEV_CURRENT_NOTE_ID = 'note-dev-001';

/**
 * Helper to find a note by its unique ID across all vault entries.
 * Used when navigating by ID rather than target name.
 */
export function findNoteById(id: string): DevNote | undefined {
  for (const notes of Object.values(DEV_NOTES)) {
    const found = notes.find(note => note.id === id);
    if (found) return found;
  }
  return undefined;
}
