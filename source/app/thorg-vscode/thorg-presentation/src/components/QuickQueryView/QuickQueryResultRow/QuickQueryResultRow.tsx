import React, { useState } from 'react';
import type { ThemeProperties } from '@thorg/core-data-only';
import { QuickQueryNoteTitle } from '../QuickQueryNoteTitle';
import { QuickQueryNoteNameWithVault } from '../QuickQueryNoteNameWithVault';
import { QuickQueryNoteDescription } from '../QuickQueryNoteDescription';
import styles from './QuickQueryResultRow.module.css';
import { MatchedNotePreview } from '@thorg/core-shared';
import { Property } from 'csstype';

export interface QuickQueryResultRowProps {
  matched: MatchedNotePreview;
  isHighlighted: boolean;
  theme: ThemeProperties;
  onSelect: () => void; // Called when the row is clicked or selected via Enter key
}

/**
 * Component that renders a single note search result row
 */
export const QuickQueryResultRow: React.FC<QuickQueryResultRowProps> = ({
  matched,
  isHighlighted,
  theme,
  onSelect,
}) => {
  const [isHovered, setIsHovered] = useState(false);
  const { name, title, description } = matched.preview;
  const displayVaultName = matched.preview.vault;
  // const displayVaultName = NoteUtil.vaultNameWithoutPath(matched);

  const rowClassName = `${styles.row} ${isHighlighted ? styles.highlighted : ''}`;

  const rowStyle = {
    backgroundColor: isHighlighted
      ? theme.core.highlightBackgroundColor
      : isHovered
        ? theme.input.listItemHoverBackgroundColor
        : theme.core.backgroundColor,
    color: isHighlighted ? theme.core.highlightTextColor : theme.core.textColor,
    paddingTop: theme.spacing.medium,
    paddingBottom: theme.spacing.medium,
    paddingLeft: theme.spacing.large,
    paddingRight: theme.spacing.large,
    borderBottomWidth: theme.borders.widthDefault,
    borderBottomStyle: 'solid' as Property.BorderBottomStyle,
    borderBottomColor: theme.core.borderColor,
    transitionProperty: 'background-color',
    transitionDuration: theme.transitions.durationShort,
    transitionTimingFunction: theme.transitions.timingFunctionDefault,
  };

  return (
    <div
      className={rowClassName}
      style={rowStyle}
      onClick={onSelect}
      onMouseEnter={() => setIsHovered(true)}
      onMouseLeave={() => setIsHovered(false)}
      role="option"
      aria-selected={isHighlighted}
    >
      <QuickQueryNoteNameWithVault noteName={name} vaultName={displayVaultName} theme={theme} />

      <QuickQueryNoteTitle title={title} theme={theme} />

      {description && <QuickQueryNoteDescription description={description} theme={theme} />}
    </div>
  );
};
