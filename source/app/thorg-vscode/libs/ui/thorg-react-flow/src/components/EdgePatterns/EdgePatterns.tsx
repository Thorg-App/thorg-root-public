import React from 'react';
import { ThemeProperties } from '@thorg/core-data-only';
import { EmbedHierarchyPattern } from './EmbedHierarchyPattern';

/**
 * Container component for all SVG patterns used by edges in React Flow.
 * Renders a hidden SVG element containing pattern definitions that can be referenced by edges.
 */
export interface EdgePatternsProps {
  theme: ThemeProperties;
}

export const EdgePatterns: React.FC<EdgePatternsProps> = ({ theme }) => (
  <svg width="0" height="0" style={{ position: 'absolute' }}>
    <defs>
      <EmbedHierarchyPattern theme={theme} />
      {/* Future edge patterns can be added here */}
    </defs>
  </svg>
);
