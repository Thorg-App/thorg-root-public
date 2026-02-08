import { describe, it } from 'vitest';
import { JavaForTestProviderImpl } from './JavaForTestProviderImpl';
import { IntegFactory } from '../../IntegFactory';
import { AsgardFile } from '../../../../core';

describe('JavaForTestProviderImpl.integtest', () => {
  it('make sure given file exists.', async () => {
    const javaForTestProviderImpl = new JavaForTestProviderImpl(IntegFactory.outFactory);
    const javaExecutable = await javaForTestProviderImpl.getJavaExecutable();

    await AsgardFile.fromPath(javaExecutable).verifyExistsAsync();
  });
});
