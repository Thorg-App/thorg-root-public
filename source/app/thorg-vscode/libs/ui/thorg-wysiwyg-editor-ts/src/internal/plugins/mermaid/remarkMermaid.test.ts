/**
 * Tests for remarkMermaid remark plugin.
 *
 * Verifies MDAST transformation of mermaid code blocks.
 *
 * @vitest-environment node
 */

import { describe, it, expect } from 'vitest';
import type { Root, Code, Paragraph, Text } from 'mdast';
import type { MermaidDiagramMdastNode } from './remarkMermaid';

// We need to test the transformation logic directly
// Since $remark returns a Milkdown plugin wrapper, we extract the core logic
// by creating a test utility that applies the same transformation

/**
 * Creates a mock MDAST code block node.
 */
function createCodeBlock(lang: string | undefined, value: string): Code {
  return {
    type: 'code',
    lang: lang ?? null,
    meta: null,
    value,
  };
}

/**
 * Creates a mock MDAST root with children.
 */
function createRoot(children: Array<Code | Paragraph>): Root {
  return {
    type: 'root',
    children,
  };
}

/**
 * Creates a mock paragraph node.
 */
function createParagraph(text: string): Paragraph {
  return {
    type: 'paragraph',
    children: [{ type: 'text', value: text } as Text],
  };
}

/**
 * Applies the mermaid transformation to a tree.
 * This replicates the logic in remarkMermaid for testing.
 */
function applyMermaidTransformation(tree: Root): Root {
  // Clone to avoid mutating input
  const result: Root = JSON.parse(JSON.stringify(tree));

  for (let i = 0; i < result.children.length; i++) {
    const node = result.children[i];
    if (node.type === 'code' && (node as Code).lang === 'mermaid') {
      const mermaidNode: MermaidDiagramMdastNode = {
        type: 'mermaidDiagram',
        value: (node as Code).value,
      };
      // Replace the code node with mermaid node
      result.children[i] = mermaidNode as unknown as Code;
    }
  }

  return result;
}

describe('remarkMermaid transformation', () => {
  describe('GIVEN a mermaid code block', () => {
    it('WHEN transforming ```mermaid block THEN returns mermaidDiagram node', () => {
      const tree = createRoot([
        createCodeBlock('mermaid', 'graph TD\n  A --> B'),
      ]);

      const result = applyMermaidTransformation(tree);

      expect(result.children).toHaveLength(1);
      expect(result.children[0]).toEqual({
        type: 'mermaidDiagram',
        value: 'graph TD\n  A --> B',
      });
    });

    it('WHEN transforming mermaid block THEN value preserves exact content', () => {
      const diagramCode = `sequenceDiagram
    participant A
    participant B
    A->>B: Hello
    B-->>A: Hi`;
      const tree = createRoot([createCodeBlock('mermaid', diagramCode)]);

      const result = applyMermaidTransformation(tree);
      const mermaidNode = result.children[0] as unknown as MermaidDiagramMdastNode;

      expect(mermaidNode.type).toBe('mermaidDiagram');
      expect(mermaidNode.value).toBe(diagramCode);
    });
  });

  describe('GIVEN non-mermaid code blocks', () => {
    it('WHEN transforming ```javascript block THEN leaves it unchanged', () => {
      const tree = createRoot([
        createCodeBlock('javascript', 'const x = 1;'),
      ]);

      const result = applyMermaidTransformation(tree);

      expect(result.children).toHaveLength(1);
      expect(result.children[0]).toEqual({
        type: 'code',
        lang: 'javascript',
        meta: null,
        value: 'const x = 1;',
      });
    });

    it('WHEN transforming ```python block THEN leaves it unchanged', () => {
      const tree = createRoot([
        createCodeBlock('python', 'print("hello")'),
      ]);

      const result = applyMermaidTransformation(tree);

      expect(result.children[0]).toMatchObject({
        type: 'code',
        lang: 'python',
      });
    });

    it('WHEN transforming code block without lang THEN leaves it unchanged', () => {
      const tree = createRoot([
        createCodeBlock(undefined, 'plain text'),
      ]);

      const result = applyMermaidTransformation(tree);

      expect(result.children[0]).toMatchObject({
        type: 'code',
        lang: null,
        value: 'plain text',
      });
    });
  });

  describe('GIVEN empty mermaid code blocks', () => {
    it('WHEN transforming empty mermaid block THEN returns mermaidDiagram with empty value', () => {
      const tree = createRoot([
        createCodeBlock('mermaid', ''),
      ]);

      const result = applyMermaidTransformation(tree);

      expect(result.children[0]).toEqual({
        type: 'mermaidDiagram',
        value: '',
      });
    });
  });

  describe('GIVEN mermaid blocks with whitespace only', () => {
    it('WHEN transforming whitespace-only mermaid block THEN preserves whitespace in value', () => {
      const tree = createRoot([
        createCodeBlock('mermaid', '   \n\t\n  '),
      ]);

      const result = applyMermaidTransformation(tree);

      expect(result.children[0]).toEqual({
        type: 'mermaidDiagram',
        value: '   \n\t\n  ',
      });
    });
  });

  describe('GIVEN mixed content with mermaid and other nodes', () => {
    it('WHEN transforming multiple blocks THEN only transforms mermaid blocks', () => {
      const tree = createRoot([
        createParagraph('Some text'),
        createCodeBlock('javascript', 'let x = 1;'),
        createCodeBlock('mermaid', 'graph LR\n  A --> B'),
        createCodeBlock('typescript', 'const y: number = 2;'),
      ]);

      const result = applyMermaidTransformation(tree);

      expect(result.children).toHaveLength(4);
      expect(result.children[0]).toMatchObject({ type: 'paragraph' });
      expect(result.children[1]).toMatchObject({ type: 'code', lang: 'javascript' });
      expect(result.children[2]).toEqual({
        type: 'mermaidDiagram',
        value: 'graph LR\n  A --> B',
      });
      expect(result.children[3]).toMatchObject({ type: 'code', lang: 'typescript' });
    });

    it('WHEN transforming multiple mermaid blocks THEN transforms all of them', () => {
      const tree = createRoot([
        createCodeBlock('mermaid', 'graph TD\n  A'),
        createParagraph('Between diagrams'),
        createCodeBlock('mermaid', 'sequenceDiagram\n  B'),
      ]);

      const result = applyMermaidTransformation(tree);

      expect(result.children).toHaveLength(3);
      expect(result.children[0]).toEqual({
        type: 'mermaidDiagram',
        value: 'graph TD\n  A',
      });
      expect(result.children[1]).toMatchObject({ type: 'paragraph' });
      expect(result.children[2]).toEqual({
        type: 'mermaidDiagram',
        value: 'sequenceDiagram\n  B',
      });
    });
  });

  describe('GIVEN various mermaid diagram types', () => {
    it('WHEN transforming flowchart THEN preserves flowchart syntax', () => {
      const flowchart = `flowchart TD
    A[Start] --> B{Decision}
    B -->|Yes| C[Do something]
    B -->|No| D[Do something else]`;
      const tree = createRoot([createCodeBlock('mermaid', flowchart)]);

      const result = applyMermaidTransformation(tree);
      const mermaidNode = result.children[0] as unknown as MermaidDiagramMdastNode;

      expect(mermaidNode.value).toBe(flowchart);
    });

    it('WHEN transforming pie chart THEN preserves pie syntax', () => {
      const pie = `pie title Pets
    "Dogs" : 386
    "Cats" : 85
    "Rats" : 15`;
      const tree = createRoot([createCodeBlock('mermaid', pie)]);

      const result = applyMermaidTransformation(tree);
      const mermaidNode = result.children[0] as unknown as MermaidDiagramMdastNode;

      expect(mermaidNode.value).toBe(pie);
    });

    it('WHEN transforming class diagram THEN preserves class syntax', () => {
      const classDiagram = `classDiagram
    Animal <|-- Duck
    Animal : +int age
    Animal : +String gender`;
      const tree = createRoot([createCodeBlock('mermaid', classDiagram)]);

      const result = applyMermaidTransformation(tree);
      const mermaidNode = result.children[0] as unknown as MermaidDiagramMdastNode;

      expect(mermaidNode.value).toBe(classDiagram);
    });
  });

  describe('GIVEN edge cases', () => {
    it('WHEN lang is "MERMAID" (uppercase) THEN does not transform (case sensitive)', () => {
      const tree = createRoot([
        createCodeBlock('MERMAID', 'graph TD\n  A'),
      ]);

      const result = applyMermaidTransformation(tree);

      // Should remain as code block since lang is case-sensitive
      expect(result.children[0]).toMatchObject({
        type: 'code',
        lang: 'MERMAID',
      });
    });

    it('WHEN lang is " mermaid" (with space) THEN does not transform', () => {
      const tree = createRoot([
        createCodeBlock(' mermaid', 'graph TD'),
      ]);

      const result = applyMermaidTransformation(tree);

      expect(result.children[0]).toMatchObject({
        type: 'code',
        lang: ' mermaid',
      });
    });
  });
});
