import { TestPathFinder } from '../path';
import { AsgardFile, AbsoluteFilePath } from '../../core';

/**
 * Responsible for caching the dev cli JAR so that as we do some build cleans
 * in JVM it doesn't stop us from running integration tests in typescript that
 * lean on the JVM libs.
 * */
export class DevCliCacher {
  constructor(readonly pathFinder: TestPathFinder) {}

  hasAlreadyTriedCachingOnThisRun: boolean = false;

  async thorgDevCliJarPathCached(): Promise<AbsoluteFilePath> {
    var resultPath: AbsoluteFilePath;

    const cachedPath = await this.pathFinder.thorgDevCliJarPathCached();
    const original = await this.pathFinder.thorgDevCliJarPathOriginal();

    if (this.hasAlreadyTriedCachingOnThisRun) {
      resultPath = cachedPath;
    } else {
      this.hasAlreadyTriedCachingOnThisRun = true;

      // We haven't cached the file on this run, let's see if the original exists
      // in such case we will cache it.
      if (await original.existsAsync()) {
        await AsgardFile.fromPath(original).copyTo(cachedPath);
      }

      resultPath = cachedPath;
    }

    if (!(await resultPath.existsAsync())) {
      throw new Error(
        `Original dev-cli jar=[${original}] does not exist and cached dev cli jar=[${cachedPath}] does NOT exist either. Go run JVM build prior to running JS integration tests. We use the DEV CLI JAR in Typescript integration tests to avoid duplicating test setup logic (like setting up test workspaces).`
      );
    }

    return resultPath;
  }
}
