import { OutFactory } from '@thorg/core-shared';
import { ThorgDevCliRunner } from '../thorgDevCli';
import { AbsoluteFilePath } from '../../core';
import { TestWorkspace } from './data';
import { JavaForTestProvider } from './JavaForTestProvider/JavaForTestProvider';

/** Responsible for creating test workspaces with content.
 *
 *  Example usage:
 *  ```
 *  const testWorkspace = await IntegFactory.thorgTestWorkspaceFactory.getWorkspaceWithHowManyNotes(10);
 *
 *  console.log(testWorkspace.pathString);
 *  ```
 *  */
export class ThorgTestWorkspaceFactory {
  constructor(
    readonly outFactory: OutFactory,
    readonly devCliRunner: ThorgDevCliRunner,
    readonly javaForTestProvider: JavaForTestProvider
  ) {}

  async getWorkspaceWithHowManyNotes(howManyNotes: number): Promise<TestWorkspace> {
    const javaExecutable = await this.javaForTestProvider.getJavaExecutable();
    const commandResult = await this.devCliRunner.run({
      mainClassNameFullyResolved: 'com.thorg.devCli.shellWrapped.testSetup.CreateNewThorgWorkspaceForTestsMainKt',
      cliArgs: ['--how-many-notes', howManyNotes.toString()],
      javaExecutablePath: new AbsoluteFilePath(javaExecutable.toSimple()),
    });

    const lines = commandResult.stdout.split('\n');
    const filtered = lines.filter((l) => l.includes('workspace__ThorgKernelSetup'));

    if (filtered.length !== 1) {
      throw new Error(
        `Expected exactly one line with 'workspace__ThorgKernelSetup',
       but found [${filtered.length}] in commandResult.stdout=[${commandResult.stdout}]`
      );
    }

    const filePath = new AbsoluteFilePath(filtered[0]);

    await filePath.verifyExistsAsync(
      'Did not find the workspace from the DEV-CLI CreateNewThorgWorkspaceForTestsMainKt command.'
    );

    return new TestWorkspace(filePath, howManyNotes);
  }
}
