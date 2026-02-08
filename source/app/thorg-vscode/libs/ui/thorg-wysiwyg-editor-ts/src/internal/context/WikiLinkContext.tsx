/**
 * React Context for wiki-link resolution and click handling.
 *
 * Provides the WikiLinkResolver and callbacks to WikiLinkView components
 * rendered inside the Milkdown editor via NodeView.
 */

/* eslint-disable react-refresh/only-export-components */
// Context files commonly export both Provider components and consumer hooks

import { createContext, useContext, useMemo, type ReactNode } from 'react';
import { DEFAULT_WIKI_LINK_CONFIG, type WikiLinkConfig, type WikiLinkTarget, type WikiLinkResolver } from '@thorg/core-data-only';

/**
 * Context value for wiki-link operations.
 */
export interface WikiLinkContextValue {
  /** Resolver for async metadata lookup (null when not provided) */
  readonly resolver: WikiLinkResolver | null;

  /** Callback when user clicks a wiki link */
  readonly onWikiLinkClick?: (target: WikiLinkTarget) => void;

  /** Path of ancestor note IDs for loop detection (Phase 4 transclusion) */
  readonly ancestorPath: readonly string[];

  /** Configuration for wiki-link parsing and serialization (Phase 5) */
  readonly config: WikiLinkConfig;
}

const defaultContextValue: WikiLinkContextValue = {
  resolver: null,
  onWikiLinkClick: undefined,
  ancestorPath: [],
  config: DEFAULT_WIKI_LINK_CONFIG,
};

const WikiLinkContext = createContext<WikiLinkContextValue>(defaultContextValue);

/**
 * Props for the WikiLinkContextProvider.
 */
export interface WikiLinkContextProviderProps {
  /** Async resolver for wiki link metadata. Optional. */
  readonly resolver?: WikiLinkResolver;

  /** Current note's unique ID for loop detection. */
  readonly currentNoteId?: string;

  /**
   * Inherited ancestor path from parent context.
   * If provided, currentNoteId is appended to this path.
   * If not provided, ancestorPath is initialized as [currentNoteId].
   *
   * Used by nested transclusion to build the full ancestor chain for loop detection.
   */
  readonly inheritedAncestorPath?: readonly string[];

  /** Called when user clicks a wiki link. */
  readonly onWikiLinkClick?: (target: WikiLinkTarget) => void;

  /** Configuration for wiki-link parsing/serialization. Defaults to afterTarget. */
  readonly config?: WikiLinkConfig;

  /** Children components. */
  readonly children: ReactNode;
}

/**
 * Provider for wiki-link context.
 *
 * Wraps the editor to provide resolver and callbacks to WikiLinkView components.
 *
 * ancestorPath logic:
 * - If inheritedAncestorPath is provided and currentNoteId is set:
 *   ancestorPath = [...inheritedAncestorPath, currentNoteId]
 * - If only currentNoteId is provided:
 *   ancestorPath = [currentNoteId]
 * - Otherwise:
 *   ancestorPath = []
 */
export function WikiLinkContextProvider({
  resolver,
  currentNoteId,
  inheritedAncestorPath,
  onWikiLinkClick,
  config,
  children,
}: WikiLinkContextProviderProps) {
  const ancestorPath = useMemo(() => {
    if (inheritedAncestorPath && currentNoteId) {
      return [...inheritedAncestorPath, currentNoteId];
    }
    return currentNoteId ? [currentNoteId] : [];
  }, [inheritedAncestorPath, currentNoteId]);

  const effectiveConfig = config ?? DEFAULT_WIKI_LINK_CONFIG;

  const value = useMemo<WikiLinkContextValue>(() => ({
    resolver: resolver ?? null,
    onWikiLinkClick,
    ancestorPath,
    config: effectiveConfig,
  }), [resolver, onWikiLinkClick, ancestorPath, effectiveConfig]);

  return (
    <WikiLinkContext.Provider value={value}>
      {children}
    </WikiLinkContext.Provider>
  );
}

/**
 * Hook to consume wiki-link context.
 *
 * Must be called within a WikiLinkContextProvider.
 * Returns default values (resolver: null, empty ancestorPath) if no provider.
 */
export function useWikiLinkContext(): WikiLinkContextValue {
  return useContext(WikiLinkContext);
}
