import { DevSubCommand } from "../DevSubCommand";
import { DocNoteIds, DocNoteIdV2Util, ThorgBaseError } from "@thorg/core-shared";

export class ThrowExceptionInCommandDSC implements DevSubCommand {
  func(): Promise<void> {
    throw new ThorgBaseError({
      message: "some exception message",
      values: [
        DocNoteIdV2Util.toVal(DocNoteIds.MachineName),
        DocNoteIdV2Util.toVal(DocNoteIds.ServerPort),
      ]
    })
  }

  get uniqueName(): string {
    return 'Throws uncaught exception from command';
  }
}