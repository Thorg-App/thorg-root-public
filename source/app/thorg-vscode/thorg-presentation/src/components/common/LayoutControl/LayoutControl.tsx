import React from 'react';
import { Dropdown, type DropdownOption } from '../Dropdown';
import { GridLayoutIcon } from '@thorg/core-shared';
import type { ThemeProperties } from '@thorg/core-data-only';

export interface LayoutControlProps {
  onLayoutChange: (layout: 'TB' | 'LR') => void;
  theme: ThemeProperties;
  className?: string;
}

const layoutOptions: DropdownOption[] = [
  { value: 'TB', label: 'Vertical Layout' },
  { value: 'LR', label: 'Horizontal Layout' },
];

/**
 * A layout control component that provides a dropdown for selecting layout direction.
 * Uses a grid icon as the trigger.
 */
export const LayoutControl: React.FC<LayoutControlProps> = ({ onLayoutChange, theme, className }) => {
  const handleLayoutSelect = (value: string) => {
    onLayoutChange(value as 'TB' | 'LR');
  };

  return (
    <Dropdown
      options={layoutOptions}
      onSelect={handleLayoutSelect}
      trigger={<GridLayoutIcon width={16} height={16} color={theme.input.textColor} />}
      theme={theme}
      className={className}
    />
  );
};
