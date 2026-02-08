import { OutFactory } from '@thorg/core-shared';
import { JavaExecutablePath } from '../../../../core/startup/data/JavaExecutablePath';
import { envVar } from '../../../../asgard/env/envVar';
import { JavaForTestProvider } from '../JavaForTestProvider';
import { AbsoluteFilePath } from '../../../../core';
import { JavaExecutableName } from '../../../../core/util/platform';

export class JavaForTestProviderImpl implements JavaForTestProvider {
  constructor(private readonly outFactory: OutFactory) {}

  async getJavaExecutable(): Promise<JavaExecutablePath> {
    const filePath = new AbsoluteFilePath(envVar('JAVA_21_HOME'))
      .resolve('bin')
      .resolve(JavaExecutableName.get());

    await filePath.verifyIsFileAsync();

    return new JavaExecutablePath(filePath.path);
  }
}
