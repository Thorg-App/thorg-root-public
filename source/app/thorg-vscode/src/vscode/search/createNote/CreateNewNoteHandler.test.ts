import { describe, it, expect, vi, beforeEach } from 'vitest';
import { CreateNewNoteHandler } from './CreateNewNoteHandler';
import {
  AsgardQuickPickFactory,
  EditorActions,
  NoOpOutFactory,
  ThorgClientProvider,
  UserNotifierL0,
  VaultApiReply,
  Note,
  AsgardQuickPick,
  AsgardQuickPickChoice,
} from '@thorg/core-shared';

describe('CreateNewNoteHandler', () => {
  let handler: CreateNewNoteHandler;
  let mockThorgClientProvider: ThorgClientProvider;
  let mockAsgardQuickPickFactory: AsgardQuickPickFactory;
  let mockEditorActions: EditorActions;
  let mockUserNotifierL0: UserNotifierL0;
  let mockThorgClient: any; // Using 'any' to simplify mock
  let mockPicker: AsgardQuickPick<VaultApiReply>;

  beforeEach(() => {
    // Create mock ThorgClient
    mockThorgClient = {
      getVaultChoicesForNoteCreation: vi.fn(),
      createNewNote: vi.fn(),
    };

    // Create mock ThorgClientProvider
    mockThorgClientProvider = {
      getClient: vi.fn().mockResolvedValue(mockThorgClient),
    } as unknown as ThorgClientProvider;

    // Create mock AsgardQuickPick
    mockPicker = {
      show: vi.fn(),
      dispose: vi.fn(),
    } as unknown as AsgardQuickPick<VaultApiReply>;

    // Create mock AsgardQuickPickFactory
    mockAsgardQuickPickFactory = {
      create: vi.fn().mockReturnValue(mockPicker),
    } as unknown as AsgardQuickPickFactory;

    // Create mock EditorActions
    mockEditorActions = {
      openNote: vi.fn(),
      openNoteInEditor: vi.fn(),
    } as unknown as EditorActions;

    // Create mock UserNotifierL0
    mockUserNotifierL0 = {
      showWarningMessageRaw: vi.fn(),
    } as unknown as UserNotifierL0;

    handler = new CreateNewNoteHandler(
      mockThorgClientProvider,
      mockAsgardQuickPickFactory,
      mockEditorActions,
      mockUserNotifierL0,
      new NoOpOutFactory()
    );
  });

  describe('handleCreateNewNote', () => {
    it('should create note directly when single vault available', async () => {
      // GIVEN
      const noteName = 'test-note';
      const vaultChoice: VaultApiReply = {
        name: 'my-vault',
        path: '/path/to/vault',
      };
      const createdNote: Note = {
        id: 'note-id-1',
        name: noteName,
        vault: vaultChoice.path,
        md: '# Test Note',
        description: 'Test description',
        title: 'Test Note Title',
        anchorPoint: null,
      };

      vi.mocked(mockThorgClient.getVaultChoicesForNoteCreation).mockResolvedValue({
        choices: [vaultChoice],
      });

      vi.mocked(mockThorgClient.createNewNote).mockResolvedValue({
        note: createdNote,
      });

      // WHEN
      await handler.handleCreateNewNote(noteName);

      // THEN
      expect(mockThorgClient.getVaultChoicesForNoteCreation).toHaveBeenCalledWith({
        noteName: noteName,
      });
      expect(mockAsgardQuickPickFactory.create).not.toHaveBeenCalled();
      expect(mockThorgClient.createNewNote).toHaveBeenCalledWith({
        noteName: noteName,
        vaultPath: vaultChoice.path,
      });
      expect(mockEditorActions.openNote).toHaveBeenCalledWith(createdNote);
    });

    it('should show vault picker when multiple vaults available', async () => {
      // GIVEN
      const noteName = 'test-note';
      const vaultChoices: VaultApiReply[] = [
        { name: 'vault-1', path: '/path/to/vault1' },
        { name: 'vault-2', path: '/path/to/vault2' },
      ];
      const selectedVault = vaultChoices[1];
      const createdNote: Note = {
        id: 'note-id-2',
        name: noteName,
        vault: selectedVault.path,
        md: '# Test Note',
        description: 'Test description',
        title: 'Test Note Title',
        anchorPoint: null,
      };

      vi.mocked(mockThorgClient.getVaultChoicesForNoteCreation).mockResolvedValue({
        choices: vaultChoices,
      });

      vi.mocked(mockPicker.show).mockResolvedValue({
        label: selectedVault.name,
        description: selectedVault.path,
        data: selectedVault,
      } as AsgardQuickPickChoice<VaultApiReply>);

      vi.mocked(mockThorgClient.createNewNote).mockResolvedValue({
        note: createdNote,
      });

      // WHEN
      await handler.handleCreateNewNote(noteName);

      // THEN
      expect(mockAsgardQuickPickFactory.create).toHaveBeenCalledWith({
        title: 'Select Vault for New Note',
        placeholder: `Choose where to create "${noteName}"...`,
      });
      expect(mockPicker.show).toHaveBeenCalled();
      expect(mockThorgClient.createNewNote).toHaveBeenCalledWith({
        noteName: noteName,
        vaultPath: selectedVault.path,
      });
      expect(mockEditorActions.openNote).toHaveBeenCalledWith(createdNote);
      expect(mockPicker.dispose).toHaveBeenCalled();
    });

    it('should return early when user cancels vault selection', async () => {
      // GIVEN
      const noteName = 'test-note';
      const vaultChoices: VaultApiReply[] = [
        { name: 'vault-1', path: '/path/to/vault1' },
        { name: 'vault-2', path: '/path/to/vault2' },
      ];

      vi.mocked(mockThorgClient.getVaultChoicesForNoteCreation).mockResolvedValue({
        choices: vaultChoices,
      });

      vi.mocked(mockPicker.show).mockResolvedValue(null);

      // WHEN
      await handler.handleCreateNewNote(noteName);

      // THEN
      expect(mockPicker.show).toHaveBeenCalled();
      expect(mockThorgClient.createNewNote).not.toHaveBeenCalled();
      expect(mockEditorActions.openNote).not.toHaveBeenCalled();
      expect(mockPicker.dispose).toHaveBeenCalled();
    });

    it('should show warning and return early when no vaults available', async () => {
      // GIVEN
      const noteName = 'test-note';

      vi.mocked(mockThorgClient.getVaultChoicesForNoteCreation).mockResolvedValue({
        choices: [],
      });

      // WHEN
      await handler.handleCreateNewNote(noteName);

      // THEN
      expect(mockUserNotifierL0.showWarningMessageRaw).toHaveBeenCalledWith(
        'No vaults available for note creation'
      );
      expect(mockAsgardQuickPickFactory.create).not.toHaveBeenCalled();
      expect(mockThorgClient.createNewNote).not.toHaveBeenCalled();
      expect(mockEditorActions.openNote).not.toHaveBeenCalled();
    });
  });
});
