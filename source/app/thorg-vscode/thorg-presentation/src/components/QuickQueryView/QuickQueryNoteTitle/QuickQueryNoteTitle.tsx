import React from 'react';
import type { ThemeProperties } from '@thorg/core-data-only';
import styles from './QuickQueryNoteTitle.module.css';

export interface QuickQueryNoteTitleProps {
  title: string;
  theme: ThemeProperties;
}

/**
 * Component that displays the title of a note
 */
export const QuickQueryNoteTitle: React.FC<QuickQueryNoteTitleProps> = ({ title, theme }) => {
  return (
    <div
      className={styles.title}
      style={{
        color: theme.core.textColor,
        fontFamily: theme.typography.fontFamily,
        fontSize: theme.typography.fontSize.large,
        fontWeight: theme.typography.fontWeight.bold,
        marginBottom: theme.spacing.small,
      }}
    >
      {title}
    </div>
  );
};
