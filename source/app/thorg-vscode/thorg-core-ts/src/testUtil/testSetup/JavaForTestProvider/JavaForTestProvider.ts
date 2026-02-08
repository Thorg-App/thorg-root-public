import { JavaExecutablePath } from '../../../core/startup/data/JavaExecutablePath';

export interface JavaForTestProvider {
  getJavaExecutable(): Promise<JavaExecutablePath>;
}
