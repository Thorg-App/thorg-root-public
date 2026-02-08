import React, { useEffect, useRef, useState } from 'react';
import type { ThemeProperties } from '@thorg/core-data-only';
import styles from './QuickQueryTextInput.module.css';
import { QuickQueryViewConstants } from '../QuickQueryViewConstants';

export interface QuickQueryTextInputProps {
  value: string;
  onChange: (newValue: string) => void;
  onDebouncedChange: (debouncedValue: string) => void;
  onEnterPress?: () => void;
  onArrowUp?: () => void;
  onArrowDown?: () => void;
  placeholder?: string;
  autoFocus?: boolean;
  debounceTimeInMs?: number;
  theme: ThemeProperties;
  activeDescendantId?: string;
}

/**
 * A text input component for the quick search that includes debouncing and keyboard event handling.
 */
export const QuickQueryTextInput: React.FC<QuickQueryTextInputProps> = ({
  value,
  onChange,
  onDebouncedChange,
  onEnterPress,
  onArrowUp,
  onArrowDown,
  placeholder = 'Search...',
  autoFocus = true,
  debounceTimeInMs = QuickQueryViewConstants.DEBOUNCE_TIME_QUICK_QUERY_INPUT_MILLIS,
  theme,
  activeDescendantId,
}) => {
  const inputRef = useRef<HTMLInputElement>(null);
  const [debouncedValue, setDebouncedValue] = useState(value);

  // Handle auto-focus when component mounts
  useEffect(() => {
    if (autoFocus && inputRef.current) {
      inputRef.current.focus();
    }
  }, [autoFocus]);

  // Handle debouncing
  useEffect(() => {
    const handler = setTimeout(() => {
      setDebouncedValue(value);
      onDebouncedChange(value);
    }, debounceTimeInMs);

    return () => {
      clearTimeout(handler);
    };
  }, [value, debounceTimeInMs, onDebouncedChange]);

  // Handle keyboard events
  const handleKeyDown = (event: React.KeyboardEvent<HTMLInputElement>) => {
    switch (event.key) {
      case 'Enter':
        onEnterPress?.();
        break;
      case 'ArrowUp':
        event.preventDefault(); // Prevent cursor from moving to beginning of text
        onArrowUp?.();
        break;
      case 'ArrowDown':
        event.preventDefault(); // Prevent cursor from moving to end of text
        onArrowDown?.();
        break;
      default:
        break;
    }
  };

  const handleChange = (event: React.ChangeEvent<HTMLInputElement>) => {
    onChange(event.target.value);
  };

  return (
    <input
      ref={inputRef}
      type="text"
      className={styles.input}
      style={
        {
          backgroundColor: theme.input.backgroundColor,
          color: theme.input.textColor,
          borderColor: theme.input.borderColor,
          borderWidth: theme.borders.widthDefault,
          borderStyle: 'solid',
          borderRadius: theme.borders.radiusDefault,
          fontFamily: theme.typography.fontFamily,
          fontSize: theme.typography.fontSize.medium,
          paddingTop: theme.spacing.medium,
          paddingBottom: theme.spacing.medium,
          paddingLeft: theme.spacing.large,
          paddingRight: theme.spacing.large,
          marginBottom: theme.spacing.medium,
          '--input-placeholder-color': theme.input.placeholderColor,
        } as React.CSSProperties
      }
      value={value}
      onChange={handleChange}
      onKeyDown={handleKeyDown}
      placeholder={placeholder}
      aria-autocomplete="list"
      aria-controls="quick-search-results-list"
      aria-activedescendant={activeDescendantId}
      role="searchbox"
    />
  );
};
