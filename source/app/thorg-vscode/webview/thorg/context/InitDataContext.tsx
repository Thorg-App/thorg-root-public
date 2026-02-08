import React, { createContext, useContext, useMemo } from 'react';
import { AnyWebviewInitializationData } from '@thorg/vscode-shared';
import { OutFactory } from '@thorg/core-shared';
import { useWebviewInitData } from '../hook/useWebviewInitData';

/**
 * Context for managing webview initialization data
 */
interface InitDataContextType {
  initializationData: AnyWebviewInitializationData | null;
}

const InitDataContext = createContext<InitDataContextType | undefined>(undefined);

/**
 * Provider component that manages initialization data state.
 * Uses React Context with performance optimizations to avoid unnecessary re-renders.
 */
export const InitDataProvider: React.FC<{
  children: React.ReactNode;
  outFactory: OutFactory;
}> = ({ children, outFactory }) => {
  // Use extracted hook for webview init data
  const { initializationData } = useWebviewInitData(outFactory);

  // Memoize context value to prevent unnecessary re-renders
  const contextValue = useMemo(
    (): InitDataContextType => ({
      initializationData,
    }),
    [initializationData]
  );

  return <InitDataContext.Provider value={contextValue}>{children}</InitDataContext.Provider>;
};

/**
 * Hook to access initialization data from any component
 */
export const useInitData = (): InitDataContextType => {
  const initDataContext = useContext(InitDataContext);

  if (initDataContext === undefined) {
    throw new Error('useInitData must be used within an InitDataProvider');
  }

  return initDataContext;
};
