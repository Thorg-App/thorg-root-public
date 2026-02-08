import { Directory } from '../Directory';

/** .out directory under code workspace. */
export class CodeWorkspaceOutDir extends Directory {
  // Get current working directory
  constructor() {
    super(new Directory(process.cwd()).resolve('.out'));
  }

  public static getInstance(): CodeWorkspaceOutDir {
    return new CodeWorkspaceOutDir();
  }
}
