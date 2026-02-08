import React from 'react';
import { ThemeProperties } from '@thorg/core-data-only';

/**
 * SVG pattern for embed+hierarchy relationship combination.
 * Creates diagonal stripes over embed base color to indicate hierarchical relationship.
 */
export interface EmbedHierarchyPatternProps {
  theme: ThemeProperties;
}

export const EmbedHierarchyPattern: React.FC<EmbedHierarchyPatternProps> = ({ theme }) => (
  <pattern id="embed-hierarchy-stripe-pattern" patternUnits="userSpaceOnUse" width="8" height="8">
    {/* Base embed color */}
    <rect width="8" height="8" fill={theme.edge.stroke.emphasis} />
    {/* Diagonal stripes for hierarchy */}
    <path d="M0,8 L8,0" stroke={theme.edge.stroke.default} strokeWidth="1.5" opacity="0.5" />
    <path d="M-4,4 L4,-4" stroke={theme.edge.stroke.default} strokeWidth="1.5" opacity="0.5" />
    <path d="M4,12 L12,4" stroke={theme.edge.stroke.default} strokeWidth="1.5" opacity="0.5" />
  </pattern>
);
