import { NamedCommand, NamedCommandImpl } from '../../NamedCommand';
import { CreateNewNoteHandler, QuickSearchProvider, QuickSearchTabCompletionHandler } from '../../../search';
import { EditorActions, EditorState, OutFactory, UserNotifierL0 } from '@thorg/core-shared';
import { ErrorProcessor } from '../../../errors';
import { VersionProvider } from '../../../util';
import { UserMessageFactory } from '@thorg/core';
import { QuickSearchInSubtreeAllCommand } from '../../../commands';
import { QuickSearchInSubtreeSinceFilteredCommand } from '../../../commands/search/quick/inHierarchy/QuickSearchInSubtreeSinceFilteredCommand';
import { ConfigManagerL1 } from '@thorg/core';
import { PredefinedTimeFilterStringUtil } from '@thorg/core-shared';
import { CommandIdFactory } from '../CommandIdFactory';
import { QuickPickFormatter } from '../../../userIO';
import { ThorgClientProvider } from '@thorg/core-shared';
import { AsgardQuickPickFactoryVSC } from '../../../userIO/inputFromUser/AsgardQuickPickVSC';

export class QuickSearchCommandFactory {
  private readonly searchProvider: QuickSearchProvider;

  constructor(
    private readonly outFactory: OutFactory,
    private readonly errorProcessor: ErrorProcessor,
    private readonly editorState: EditorState,
    private readonly versionProvider: VersionProvider,
    private readonly quickPickFormatter: QuickPickFormatter,
    private readonly editorActions: EditorActions,
    private readonly configManagerL1: ConfigManagerL1,
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly userMessageFactory: UserMessageFactory,
    private readonly predefinedTimeFilterStringUtil: PredefinedTimeFilterStringUtil,
    private readonly commandIdFactory: CommandIdFactory,
    private readonly quickSearchTabCompletionHandler: QuickSearchTabCompletionHandler,
    private readonly userNotifierL0: UserNotifierL0
  ) {
    const asgardQuickPickFactory = new AsgardQuickPickFactoryVSC();

    const createNewNoteHandler = new CreateNewNoteHandler(
      this.thorgClientProvider,
      asgardQuickPickFactory,
      this.editorActions,
      this.userNotifierL0,
      this.outFactory
    );

    this.searchProvider = new QuickSearchProvider(
      this.versionProvider,
      this.thorgClientProvider,
      this.errorProcessor,
      this.editorActions,
      this.editorState,
      this.quickPickFormatter,
      this.configManagerL1,
      this.userMessageFactory,
      this.predefinedTimeFilterStringUtil,
      this.quickSearchTabCompletionHandler,
      createNewNoteHandler,
      this.userNotifierL0,
      asgardQuickPickFactory,
      this.outFactory
    );
  }

  getQuickSearchCommands(): NamedCommand[] {
    return [
      ...this.searchAll(),
      ...this.inSubtree(),
      ...this.searchAllSinceFiltered(),
      ...this.inSubtreeSinceFiltered(),
    ];
  }

  /**
   * @AnchorPoint("anchor_point.bf1QRjPbUgswfgdfYgR5EMmp.E") */
  private searchAllSinceFiltered(): NamedCommand[] {
    const namedCommands: NamedCommand[] = [];

    this.commandIdFactory.quickSearchSinceFiltered().forEach((commandData) => {
      namedCommands.push(
        new NamedCommandImpl(commandData.commandId, () =>
          this.searchProvider.showQuickSearchInputWithSinceFilter(commandData)
        )
      );
    });

    return namedCommands;
  }

  private inSubtreeSinceFiltered(): NamedCommand[] {
    const namedCommands: NamedCommand[] = [];

    this.commandIdFactory.quickSearchInSubtreeSinceFiltered().forEach((commandData) => {
      namedCommands.push(
        new QuickSearchInSubtreeSinceFilteredCommand(
          commandData,
          this.searchProvider,
          this.thorgClientProvider,
          this.editorState,
          this.quickPickFormatter,
          this.configManagerL1,
          this.userMessageFactory,
          this.outFactory
        )
      );
    });

    return namedCommands;
  }

  private searchAll(): NamedCommand[] {
    return [new NamedCommandImpl('thorg.search.quick.all', () => this.searchProvider.showQuickSearchInput())];
  }

  private inSubtree(): NamedCommand[] {
    return [
      new QuickSearchInSubtreeAllCommand(
        this.searchProvider,
        this.thorgClientProvider,
        this.editorState,
        this.quickPickFormatter,
        this.configManagerL1,
        this.userMessageFactory,
        this.outFactory
      ),
    ];
  }
}
