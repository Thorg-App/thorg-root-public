import React from 'react';
import type { ThemeProperties } from '@thorg/core-data-only';
import { QuickQueryNoteName } from '../QuickQueryNoteName/QuickQueryNoteName';
import { QuickQueryNoteVault } from '../QuickQueryNoteVault/QuickQueryNoteVault';
import styles from './QuickQueryNoteNameWithVault.module.css';

const SEPARATOR_CHAR = '·'; // Define constant

export interface QuickQueryNoteNameWithVaultProps {
  noteName: string;
  vaultName: string;
  theme: ThemeProperties;
}

/**
 * Component that displays a note name with its vault name
 */
export const QuickQueryNoteNameWithVault: React.FC<QuickQueryNoteNameWithVaultProps> = ({
  noteName,
  vaultName,
  theme,
}) => {
  return (
    <div
      className={styles.container}
      style={{
        gap: theme.spacing.medium,
      }}
    >
      <QuickQueryNoteName name={noteName} theme={theme} />
      <span
        className={styles.separator}
        style={{
          opacity: theme.core.textOpacity.tertiary,
          fontSize: theme.typography.fontSize.small,
          paddingLeft: theme.spacing.small,
          paddingRight: theme.spacing.small,
          color: theme.core.textColor,
          fontFamily: theme.typography.fontFamily,
        }}
      >
        {SEPARATOR_CHAR}
      </span>
      <QuickQueryNoteVault vault={vaultName} theme={theme} />
    </div>
  );
};
