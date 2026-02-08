import React, { createContext, useContext, useMemo, useEffect, useState } from 'react';
import {
  ThorgSSEClient,
  ThorgSSEClientImpl,
  OutFactory,
  ConsoleOutFactory,
  AllowAllLogLevelProvider,
  LogEntryFactory,
  ClientLogOrigin,
  Val,
  ValType,
} from '@thorg/core-shared';
import { useInitData } from './InitDataContext';

/**
 * Context for managing Thorg SSE client.
 * Parallel to ThorgServerClientContext - uses same initializationData source.
 */
interface ThorgSSEClientContextType {
  thorgSSEClient: ThorgSSEClient | null;
}

const ThorgSSEClientContext = createContext<ThorgSSEClientContextType | undefined>(undefined);

/**
 * Creates a default OutFactory for browser/webview context.
 * Uses console logging with all log levels enabled.
 */
function createWebviewOutFactory(): OutFactory {
  return new ConsoleOutFactory(AllowAllLogLevelProvider.instance(), new LogEntryFactory(ClientLogOrigin.WEBVIEW_MAIN));
}

// Module-level OutFactory for SSE context logging
const contextOutFactory = createWebviewOutFactory();
const contextOut = contextOutFactory.getOutForClass('ThorgSSEClientContext');

/**
 * Provider component that manages Thorg SSE client state.
 * Uses React Context with performance optimizations to avoid unnecessary re-renders.
 */
export const ThorgSSEClientProvider: React.FC<{
  children: React.ReactNode;
}> = ({ children }) => {
  const [thorgSSEClient, setThorgSSEClient] = useState<ThorgSSEClient | null>(null);
  const { initializationData } = useInitData();

  // Create SSE client when initialization data becomes available
  useEffect(() => {
    contextOut.debugNoWaiting(
      'useEffect triggered',
      new Val(initializationData ? 'present' : 'null', ValType.USER_INFO_MESSAGE)
    );
    if (!initializationData) {
      contextOut.debugNoWaiting('No initializationData, skipping SSE client creation');
      return;
    }
    if (!('serverBaseUrl' in initializationData)) {
      contextOut.debugNoWaiting(
        'initializationData missing serverBaseUrl',
        new Val(Object.keys(initializationData), ValType.ARR_USER_SPECIFIC)
      );
      return;
    }

    contextOut.infoNoWaiting('Creating ThorgSSEClient', new Val(initializationData.serverBaseUrl, ValType.SSE_URL));
    const client = new ThorgSSEClientImpl(initializationData.serverBaseUrl, contextOutFactory);
    contextOut.infoNoWaiting('ThorgSSEClient created successfully');
    setThorgSSEClient(client);
  }, [initializationData]);

  // Memoize context value to prevent unnecessary re-renders
  const contextValue = useMemo(
    (): ThorgSSEClientContextType => ({
      thorgSSEClient,
    }),
    [thorgSSEClient]
  );

  return <ThorgSSEClientContext.Provider value={contextValue}>{children}</ThorgSSEClientContext.Provider>;
};

/**
 * Hook to access Thorg SSE client from any component.
 */
export const useThorgSSEClient = (): ThorgSSEClientContextType => {
  const context = useContext(ThorgSSEClientContext);

  if (context === undefined) {
    throw new Error('useThorgSSEClient must be used within a ThorgSSEClientProvider');
  }

  return context;
};
