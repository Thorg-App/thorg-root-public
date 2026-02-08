# Walkthrough Documentation - Planner Private Notes

**Iteration 2** - Post-review revision

## Research Summary

### Codebase Findings

1. **Package.json Structure**
   - Currently has: commands, configuration, menus, keybindings
   - No existing walkthroughs section
   - Commands updated via `UpdatePackageCommandsCommand` dev command

2. **Command Registration Pattern**
   - Commands implement `NamedCommand` interface
   - Registered via factory classes (`ServerIndependentCommandFactory`, `ServerDependentCommandFactory`)
   - Command ID format: `thorg.<category>.<action>` (e.g., `thorg.search.quick.all`)

3. **Package.json Update Mechanism**
   - `PackageJsonUpdater` orchestrates updates
   - Separate updaters: `PackageJsonCommandsUpdater`, `PackageJsonConfigurationUpdater`
   - Walkthrough section will be MANUAL (no updater needed for static content)

4. **ExtensionRunManagerVSC**
   - Located in `src/vscode/startup/ExtensionRunInfo/`
   - Exposes `isFirstRun: boolean` via `getInfo()` method
   - Has `markAsRun()` to persist state
   - Has `reset()` for testing
   - **Currently NOT used in activation flow** - needs to be wired in

5. **Initializer Structure** (KEY FINDINGS)
   - `Initializer.create()` is static factory method
   - `Initializer.initialize()` orchestrates activation:
     1. EULA acceptance flow
     2. Initial setup flow
     3. `registerCommands()` - **TARGET INSERTION POINT**
     4. `scheduleLongPollServerActivation()` - async, doesn't block
   - `registerCommands()` calls:
     - `registerServerIndependentCommands()` - commands available immediately
     - `registerServerDependentCommands()` - wrapped with server check
   - Perfect insertion point: AFTER `registerCommands()` returns

6. **Existing Commands Available for Walkthrough**
   - `thorg.search.quick.all` - Quick search
   - `thorg.search.quick.visited-since.*` - Visit history filters
   - `thorg.search.quick.updated-since.*` - Update time filters
   - `thorg.workspace.vault.register` - Register vault
   - `thorg.workspace.vault.deregister` - Deregister vault

### VSCode Walkthrough API Notes

- Publisher: `thorg`
- Walkthrough ID format: `{publisher}.{extensionId}.{walkthroughId}`
- Full ID for VSCode API: `thorg.thorg.walkthrough.gettingStarted`
- Media options: `markdown` (file path) or `image` (file path + altText)
- Completion events: `onCommand:commandId`, `onSettingChanged:settingId`, `onStepSelected`

## Revision 2 Changes

### Critical Issues Addressed
1. **Step count**: Expanded from 6 to 10 steps
2. **Step order**: Visit History (5) now BEFORE Quick Search (6)
3. **Completion event**: Changed to `.yesterday` per decision

### Major Concerns Addressed
1. **Auto-open detail**: Specified exact integration point with code snippets
2. **Test strategy**: Added Phase 5 with unit test plan
3. **Delay removed**: No blind delays, immediate execution
4. **package.json clarity**: Walkthrough manual, command via dev command

### Questions Answered
1. **Additional steps**: Time Filters, Settings Overview, Machine Name/Username, Getting Help
2. **Timing**: BEFORE server ready (educational, commands wait via wrapper)
3. **Settings**: Inline + one dedicated step

## Design Decisions Made

1. **Comprehensive walkthrough (10 steps)** - Per human decision
2. **Markdown-only media** - No images for MVP
3. **Server-independent command** - Walkthrough doesn't need server
4. **Manual package.json for walkthroughs** - No programmatic updater needed
5. **First-run opens BEFORE server** - Better UX, commands wait appropriately
6. **Settings: inline + dedicated step** - Balanced approach

## Files to Create/Modify

**New Files:**
- `media/walkthrough/step-welcome.md`
- `media/walkthrough/step-notes.md`
- `media/walkthrough/step-hierarchy.md`
- `media/walkthrough/step-vaults-workspaces.md`
- `media/walkthrough/step-visit-history.md`
- `media/walkthrough/step-quick-search.md`
- `media/walkthrough/step-time-filters.md`
- `media/walkthrough/step-settings-overview.md`
- `media/walkthrough/step-machine-username.md`
- `media/walkthrough/step-getting-help.md`
- `src/vscode/commands/walkthrough/OpenWalkthroughCommand.ts`
- `src/vscode/commands/walkthrough/OpenWalkthroughCommand.test.ts`

**Modified Files:**
- `package.json` - Add walkthroughs contribution (manual)
- `src/extension.ts` - Create/pass ExtensionRunManager
- `src/vscode/startup/Initializer.ts` - Accept ExtensionRunManager, first-run logic
- `src/vscode/startup/commandFactory/ServerIndependentCommandFactory.ts` - Register command

## Open Items for Implementor

1. Verify note IDs are accessible at https://notes.thorg.app
2. Update `CommandTitleGenerator` when adding new command
3. Test command links in markdown work correctly
4. Ensure walkthrough shows in Getting Started page
5. Verify `ExtensionRunManagerVSC.reset()` works for testing first-run scenario

## Reference Links

- [VSCode Walkthrough API](https://code.visualstudio.com/api/references/contribution-points#contributes.walkthroughs)
- [VSCode Extension Examples](https://github.com/microsoft/vscode-extension-samples)
