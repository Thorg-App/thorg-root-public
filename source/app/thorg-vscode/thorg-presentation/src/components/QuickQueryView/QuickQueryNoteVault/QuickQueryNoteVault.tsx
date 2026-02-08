import * as React from 'react';
import type { ThemeProperties } from '@thorg/core-data-only';
import styles from './QuickQueryNoteVault.module.css';

export interface QuickQueryNoteVaultProps {
  vault: string;
  theme: ThemeProperties;
}

/**
 * Component that displays the vault name of a note
 */
export const QuickQueryNoteVault: React.FC<QuickQueryNoteVaultProps> = ({ vault, theme }) => {
  return (
    <span
      className={styles.vaultName}
      style={{
        color: theme.core.textColor,
        fontFamily: theme.typography.fontFamily,
        fontSize: theme.typography.fontSize.small,
        opacity: theme.core.textOpacity.secondary,
      }}
    >
      {vault}
    </span>
  );
};
