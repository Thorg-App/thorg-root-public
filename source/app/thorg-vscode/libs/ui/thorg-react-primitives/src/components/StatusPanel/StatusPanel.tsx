import type { ReactNode } from 'react';
import './StatusPanel.css';

/**
 * Visual variant for StatusPanel.
 *
 * - `default`: Standard text color for informational messages (loading, waiting)
 * - `error`: Error-styled text color for failure messages
 */
export type StatusPanelVariant = 'default' | 'error';

/**
 * Props for the StatusPanel component.
 */
export interface StatusPanelProps {
  /** Panel content (text, icons, etc.) */
  readonly children: ReactNode;
  /** Visual variant. Defaults to 'default'. */
  readonly variant?: StatusPanelVariant;
}

/**
 * Full-size centered panel for status and placeholder messages.
 * Themed via centralized CSS variables (--thorg-*).
 *
 * @example
 * ```tsx
 * <StatusPanel>Waiting for focus events...</StatusPanel>
 * <StatusPanel variant="error">Error loading graph: {errorMsg}</StatusPanel>
 * ```
 */
export function StatusPanel({ children, variant = 'default' }: StatusPanelProps) {
  const variantClass = variant === 'error' ? ' status-panel--error' : '';
  return (
    <div className={`status-panel${variantClass}`}>
      {children}
    </div>
  );
}
