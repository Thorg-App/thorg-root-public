import React, { ReactNode } from 'react';

/**
 * Direction for panel layout
 */
export type ThorgResizableDirection = 'horizontal' | 'vertical';

/**
 * Props for ThorgResizable.Group - Container for resizable panels
 */
export interface ThorgResizableGroupProps {
  children: ReactNode;
  /** Direction of panel layout */
  direction: ThorgResizableDirection;
  /** Unique ID for auto-saving layout state */
  autoSaveId?: string;
  /** Additional CSS class name */
  className?: string;
  /** Inline styles */
  style?: React.CSSProperties;
}

/**
 * Props for ThorgResizable.Panel - Individual resizable panel
 */
export interface ThorgResizablePanelProps {
  children: ReactNode;
  /** Initial size as percentage (0-100) */
  initialSizePercent: number;
  /** Minimum size as percentage (0-100) */
  minSizePercent?: number;
  /** Maximum size as percentage (0-100) */
  maxSizePercent?: number;
  /** Whether panel can be collapsed completely */
  collapsible?: boolean;
  /** Additional CSS class name */
  className?: string;
}

/**
 * Props for ThorgResizable.Handle - Resize handle between panels
 */
export interface ThorgResizableHandleProps {
  /** Additional CSS class name */
  className?: string;
  /** Whether handle is disabled */
  disabled?: boolean;
}

/** Components for making something resizable in Tiled view way. */
export interface ThorgResizableComponents {
  /** Container for resizable elements. */
  Group: React.FC<ThorgResizableGroupProps>;

  /** Individual resizable panel. */
  Panel: React.FC<ThorgResizablePanelProps>;

  /** Resize handle between panels */
  Handle: React.FC<ThorgResizableHandleProps>;
}
