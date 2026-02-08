import React, { createContext, useContext, useMemo, useEffect, useState } from 'react';
import { OutFactory, ThorgServerClient, ThorgClientFactory } from '@thorg/core-shared';
import { useInitData } from './InitDataContext';

/**
 * Context for managing Thorg server client
 */
interface ThorgServerClientContextType {
  thorgServerClient: ThorgServerClient | null;
}

const ThorgServerClientContext = createContext<ThorgServerClientContextType | undefined>(undefined);

/**
 * Provider component that manages Thorg server client state.
 * Uses React Context with performance optimizations to avoid unnecessary re-renders.
 */
export const ThorgServerClientProvider: React.FC<{
  children: React.ReactNode;
  outFactory: OutFactory;
}> = ({ children, outFactory }) => {
  const [thorgServerClient, setThorgServerClient] = useState<ThorgServerClient | null>(null);
  const { initializationData } = useInitData();

  // Create client when initialization data becomes available
  useEffect(() => {
    if (!initializationData || !('serverBaseUrl' in initializationData)) {
      return;
    }

    const clientFactory = new ThorgClientFactory(outFactory);
    const client = clientFactory.createClientWithBaseUrl(initializationData.serverBaseUrl);
    setThorgServerClient(client);
  }, [initializationData, outFactory]);

  // Memoize context value to prevent unnecessary re-renders
  const contextValue = useMemo(
    (): ThorgServerClientContextType => ({
      thorgServerClient,
    }),
    [thorgServerClient]
  );

  return <ThorgServerClientContext.Provider value={contextValue}>{children}</ThorgServerClientContext.Provider>;
};

/**
 * Hook to access Thorg server client from any component
 */
export const useThorgServerClient = (): ThorgServerClientContextType => {
  const thorgServerClientContext = useContext(ThorgServerClientContext);

  if (thorgServerClientContext === undefined) {
    throw new Error('useThorgServerClient must be used within a ThorgServerClientProvider');
  }

  return thorgServerClientContext;
};
