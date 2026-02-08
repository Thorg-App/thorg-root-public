import React from 'react';
import type { ThemeProperties } from '@thorg/core-data-only';
import styles from './QuickQueryNoteDescription.module.css';

export interface QuickQueryNoteDescriptionProps {
  description: string;
  theme: ThemeProperties;
}

/**
 * Component that displays the description of a note.
 * Renders nothing if description is empty or null.
 */
export const QuickQueryNoteDescription: React.FC<QuickQueryNoteDescriptionProps> = ({ description, theme }) => {
  if (!description) {
    return null;
  }

  return (
    <div
      className={styles.description}
      style={{
        color: theme.core.textColor,
        fontFamily: theme.typography.fontFamily,
        fontSize: theme.typography.fontSize.small,
        opacity: theme.core.textOpacity.secondary,
        lineHeight: theme.typography.lineHeightBase,
      }}
    >
      {description}
    </div>
  );
};
