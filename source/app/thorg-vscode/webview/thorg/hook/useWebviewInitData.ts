import { useState, useEffect } from 'react';
import { WebviewInitializationDataExtractor, AnyWebviewInitializationData } from '@thorg/vscode-shared';
import { OutFactory } from '@thorg/core-shared';

/**
 * Custom hook for extracting and managing webview initialization data.
 *
 * @param outFactory - Factory for creating logging instances
 * @returns Object containing initialization data and extraction success state
 */
export const useWebviewInitData = (outFactory: OutFactory) => {
  const [initializationData, setInitializationData] = useState<AnyWebviewInitializationData | null>(null);
  const [isSuccess, setIsSuccess] = useState<boolean>(false);

  useEffect(() => {
    const out = outFactory.getOutForClass('useWebviewInitData');

    const extractionResult = WebviewInitializationDataExtractor.extract<AnyWebviewInitializationData>();
    if (extractionResult.success && extractionResult.data) {
      setInitializationData(extractionResult.data);
      setIsSuccess(true);
      out.infoNoWaiting('Initialization data extracted successfully');
    } else if (extractionResult.error) {
      setIsSuccess(false);
      out.warnNoWaiting(`Failed to extract initialization data: ${extractionResult.error}`);
    }
  }, [outFactory]);

  return { initializationData, isSuccess };
};
