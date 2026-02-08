import React, { useState, useRef, useEffect } from 'react';
import type { ThemeProperties } from '@thorg/core-data-only';
// import styles from './Dropdown.module.css';

export interface DropdownOption {
  value: string;
  label: string;
}

export interface DropdownProps {
  options: DropdownOption[];
  onSelect: (value: string) => void;
  trigger: React.ReactNode;
  placeholder?: string;
  theme: ThemeProperties;
  className?: string;
}

/**
 * A reusable dropdown component with keyboard navigation and accessibility support.
 */
export const Dropdown: React.FC<DropdownProps> = ({
  options,
  onSelect,
  trigger,
  placeholder = 'Select an option',
  theme,
  className,
}) => {
  const [isOpen, setIsOpen] = useState(false);
  const [highlightedIndex, setHighlightedIndex] = useState(-1);
  const dropdownRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);

  // Close dropdown when clicking outside
  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target as Node)) {
        setIsOpen(false);
        setHighlightedIndex(-1);
      }
    };

    document.addEventListener('mousedown', handleClickOutside);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
    };
  }, []);

  // Handle keyboard navigation
  const handleKeyDown = (event: React.KeyboardEvent) => {
    if (!isOpen) {
      if (event.key === 'Enter' || event.key === ' ' || event.key === 'ArrowDown') {
        event.preventDefault();
        setIsOpen(true);
        setHighlightedIndex(0);
      }
      return;
    }

    switch (event.key) {
      case 'Escape':
        event.preventDefault();
        setIsOpen(false);
        setHighlightedIndex(-1);
        triggerRef.current?.focus();
        break;
      case 'ArrowDown':
        event.preventDefault();
        setHighlightedIndex((prev) => (prev < options.length - 1 ? prev + 1 : 0));
        break;
      case 'ArrowUp':
        event.preventDefault();
        setHighlightedIndex((prev) => (prev > 0 ? prev - 1 : options.length - 1));
        break;
      case 'Enter':
      case ' ':
        event.preventDefault();
        if (highlightedIndex >= 0 && highlightedIndex < options.length) {
          handleSelect(options[highlightedIndex].value);
        }
        break;
      default:
        break;
    }
  };

  const handleSelect = (value: string) => {
    onSelect(value);
    setIsOpen(false);
    setHighlightedIndex(-1);
    triggerRef.current?.focus();
  };

  const toggleDropdown = () => {
    setIsOpen(!isOpen);
    if (!isOpen) {
      setHighlightedIndex(0);
    } else {
      setHighlightedIndex(-1);
    }
  };

  return (
    <div
      ref={dropdownRef}
      className={className}
      onKeyDown={handleKeyDown}
      style={{
        position: 'relative',
        display: 'inline-block',
      }}
    >
      <button
        ref={triggerRef}
        type="button"
        onClick={toggleDropdown}
        aria-haspopup="listbox"
        aria-expanded={isOpen}
        aria-controls="dropdown-list"
        style={{
          position: 'relative',
          width: '100%',
          backgroundColor: theme.input.backgroundColor,
          color: theme.input.textColor,
          borderColor: theme.input.borderColor,
          borderWidth: theme.borders.widthDefault,
          borderStyle: 'solid',
          borderRadius: theme.borders.radiusDefault,
          fontFamily: theme.typography.fontFamily,
          fontSize: theme.typography.fontSize.medium,
          padding: theme.spacing.medium,
          cursor: 'pointer',
          display: 'flex',
          alignItems: 'center',
          gap: theme.spacing.small,
          transition: `all ${theme.transitions.durationShort} ${theme.transitions.timingFunctionDefault}`,
        }}
      >
        {trigger}
      </button>

      {isOpen && (
        <div
          id="dropdown-list"
          role="listbox"
          style={{
            position: 'absolute',
            top: '100%',
            right: 0,
            /** TODO: extract these into constants. */
            zIndex: 1000,
            minWidth: '150px',
            maxHeight: '200px',
            overflowY: 'auto',
            whiteSpace: 'nowrap',
            backgroundColor: theme.input.backgroundColor,
            borderColor: theme.input.borderColor,
            borderWidth: theme.borders.widthDefault,
            borderStyle: 'solid',
            borderRadius: theme.borders.radiusDefault,
            boxShadow: `0 4px 8px rgba(0, 0, 0, 0.1)`,
            marginTop: theme.spacing.small,
          }}
        >
          {options.map((option, index) => (
            <button
              key={option.value}
              type="button"
              role="option"
              aria-selected={index === highlightedIndex}
              onClick={() => handleSelect(option.value)}
              onMouseEnter={() => setHighlightedIndex(index)}
              style={{
                display: 'block',
                width: '100%',
                backgroundColor: index === highlightedIndex ? theme.input.listItemHoverBackgroundColor : 'transparent',
                color: theme.input.textColor,
                fontFamily: theme.typography.fontFamily,
                fontSize: theme.typography.fontSize.medium,
                padding: theme.spacing.medium,
                border: 'none',
                textAlign: 'left',
                cursor: 'pointer',
                transition: `background-color ${theme.transitions.durationShort} ${theme.transitions.timingFunctionDefault}`,
                whiteSpace: 'nowrap',
                minWidth: 'max-content',
              }}
            >
              {option.label}
            </button>
          ))}
        </div>
      )}
    </div>
  );
};
