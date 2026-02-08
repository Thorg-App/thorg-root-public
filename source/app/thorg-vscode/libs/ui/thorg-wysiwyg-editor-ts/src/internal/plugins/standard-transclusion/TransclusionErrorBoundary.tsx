/**
 * Error boundary for nested Milkdown editor rendering.
 *
 * Catches rendering errors and displays fallback UI to prevent
 * the entire transclusion from crashing due to content issues.
 */

import { Component, type ReactNode } from 'react';

export interface TransclusionErrorBoundaryProps {
  readonly children: ReactNode;
  readonly fallback: ReactNode;
}

interface TransclusionErrorBoundaryState {
  hasError: boolean;
}

/**
 * Error boundary component that catches rendering errors in transcluded content.
 *
 * When an error occurs during rendering of children (e.g., malformed markdown
 * in a nested editor), this boundary catches the error and displays the
 * provided fallback UI instead.
 */
export class TransclusionErrorBoundary extends Component<
  TransclusionErrorBoundaryProps,
  TransclusionErrorBoundaryState
> {
  constructor(props: TransclusionErrorBoundaryProps) {
    super(props);
    this.state = { hasError: false };
  }

  static getDerivedStateFromError(): TransclusionErrorBoundaryState {
    return { hasError: true };
  }

  render() {
    if (this.state.hasError) {
      return this.props.fallback;
    }
    return this.props.children;
  }
}
