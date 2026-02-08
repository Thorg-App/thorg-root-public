import React from 'react';
import type { ThemeProperties } from '@thorg/core-data-only';
import styles from './QuickQueryNoteName.module.css';

export interface QuickQueryNoteNameProps {
  name: string;
  theme: ThemeProperties;
}

/**
 * Component that displays the name of a note
 */
export const QuickQueryNoteName: React.FC<QuickQueryNoteNameProps> = ({ name, theme }) => {
  return (
    <span
      className={styles.noteName}
      style={{
        color: theme.core.textColor,
        fontFamily: theme.typography.fontFamily,
        fontSize: theme.typography.fontSize.medium,
        fontWeight: theme.typography.fontWeight.medium,
      }}
    >
      {name}
    </span>
  );
};
