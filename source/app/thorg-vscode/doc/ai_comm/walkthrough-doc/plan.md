# Walkthrough Documentation Implementation Plan

**Revision 2** - Updated based on PLAN_REVIEWER feedback

## 1. Problem Understanding

### Goal
Create a VSCode walkthrough for Thorg that introduces newcomers to the basic/core functionality. The walkthrough should:
- Be activatable via a command
- Cover core PKM concepts comprehensively (10+ steps including light settings mentions)
- Link to detailed documentation at `https://notes.thorg.app/notes/<note_id>`
- Auto-open on first installation (not on each initialization)

### Constraints
- Must integrate with existing `package.json` update mechanism for commands
- `contributes.walkthroughs[]` can be manually edited (no existing updater)
- Images go in existing directory structure (no images for MVP)
- Follow existing patterns for command registration
- Keep documentation SUCCINCT
- **No blind delays** - use proper async patterns

### Assumptions
- Users have Java 21+ configured (prerequisite for Thorg)
- Users may not have vaults registered yet (walkthrough educates)
- Walkthrough is informational, not a setup wizard

---

## 2. High-Level Architecture

### Component Overview

```
package.json
  └── contributes.walkthroughs[]     <- NEW: Walkthrough definition (manual)
  └── contributes.commands[]         <- MODIFY via UpdatePackageCommandsCommand

src/vscode/
  └── commands/walkthrough/          <- NEW: Walkthrough command
        └── OpenWalkthroughCommand.ts
        └── OpenWalkthroughCommand.test.ts

  └── startup/
        └── Initializer.ts           <- MODIFY: First-run walkthrough trigger
        └── commandFactory/
              └── ServerIndependentCommandFactory.ts  <- MODIFY: Register command

media/walkthrough/                   <- NEW: Markdown content files
  └── step-*.md                      <- Step descriptions
```

### Data Flow
1. User triggers `thorg.walkthrough.open` command (via Command Palette or auto on first run)
2. Command calls VSCode's `workbench.action.openWalkthrough` with walkthrough ID
3. VSCode displays Getting Started page with Thorg walkthrough
4. User clicks through steps, which can trigger commands or link to docs

### First-Run Detection Flow
1. `Initializer` receives `ExtensionRunManagerVSC` via constructor
2. After `registerCommands()` completes, check `isFirstRun`
3. If first run, execute walkthrough command
4. Call `markAsRun()` to prevent future auto-opens

---

## 3. Implementation Phases

### Phase 1: Content Creation (media/walkthrough/*.md)

**Goal**: Create markdown content files for each walkthrough step.

**Components Affected**: None (new files only)

**Key Steps**:
1. Create `media/walkthrough/` directory
2. Create markdown files for each step (see Section 7 for complete list)

**Dependencies**: None

**Verification**: Files exist and contain valid markdown with links to thorg notes.

---

### Phase 2: Package.json Walkthrough Definition

**Goal**: Add walkthrough contribution to package.json (manual edit allowed).

**Components Affected**: `package.json`

**Key Steps**:
1. Add `contributes.walkthroughs` array with single walkthrough entry
2. Define walkthrough ID: `thorg.walkthrough.gettingStarted`
3. Define all 10+ steps with:
   - Unique IDs per step
   - Markdown media pointing to `media/walkthrough/*.md`
   - Command links where applicable
   - Completion events (onCommand triggers)

**Walkthrough Structure**:
```json
{
  "contributes": {
    "walkthroughs": [
      {
        "id": "thorg.walkthrough.gettingStarted",
        "title": "Getting Started with Thorg",
        "description": "Learn the basics of Personal Knowledge Management with Thorg",
        "steps": [
          {
            "id": "thorg.walkthrough.step.welcome",
            "title": "Welcome to Thorg",
            "description": "Your personal knowledge management companion",
            "media": { "markdown": "media/walkthrough/step-welcome.md" }
          },
          // ... 9+ more steps (see Section 7)
        ]
      }
    ]
  }
}
```

**Dependencies**: Phase 1 (content files must exist)

**Verification**: Extension loads without errors; walkthrough visible in Getting Started.

---

### Phase 3: Open Walkthrough Command

**Goal**: Create command to programmatically open the walkthrough.

**Components Affected**:
- `src/vscode/commands/walkthrough/OpenWalkthroughCommand.ts` (new)
- `src/vscode/commands/walkthrough/OpenWalkthroughCommand.test.ts` (new)
- `src/vscode/startup/commandFactory/ServerIndependentCommandFactory.ts` (modify)

**Key Steps**:
1. Create `OpenWalkthroughCommand` class implementing `NamedCommand`
2. Command ID: `thorg.walkthrough.open`
3. Implementation calls:
   ```typescript
   vscode.commands.executeCommand(
     'workbench.action.openWalkthrough',
     'thorg.thorg.walkthrough.gettingStarted',
     false  // false = don't open to side
   );
   ```
4. Register in `ServerIndependentCommandFactory.getThorgServerIndependentCommands()`
5. Run `UpdatePackageCommandsCommand` to add command to package.json (via dev command)

**Dependencies**: None (can run in parallel with Phase 1-2)

**Verification**:
- Command appears in Command Palette: "Thorg/Help: Open Getting Started Walkthrough"
- Executing command opens the walkthrough
- Unit test passes

---

### Phase 4: Auto-Open on First Run

**Goal**: Automatically show walkthrough when extension is first installed.

**Components Affected**:
- `src/extension.ts` (minor modification)
- `src/vscode/startup/Initializer.ts` (modification)

**Key Integration Point**:
The `Initializer.initialize()` method, specifically **after** `registerCommands()` returns. This is the appropriate location because:
1. Commands are registered and available
2. Still in the early activation phase (before long server poll)
3. Server is NOT required for walkthrough (server-independent command)

**Key Steps**:

1. **Modify `extension.ts`** to create and pass `ExtensionRunManagerVSC`:
   ```typescript
   const extensionRunManager = new ExtensionRunManagerVSC(context);
   ```
   Pass to `Initializer.create()`.

2. **Modify `Initializer`** constructor to accept `ExtensionRunManager`:
   - Store as private readonly field
   - No new dependencies needed (already has vscode context)

3. **In `Initializer.initialize()`**, after `registerCommands()`:
   ```typescript
   // After registerCommands() returns:
   await this.openWalkthroughOnFirstRunIfNeeded();
   ```

4. **Create helper method `openWalkthroughOnFirstRunIfNeeded()`**:
   ```typescript
   private async openWalkthroughOnFirstRunIfNeeded(): Promise<void> {
     const runInfo = await this.extensionRunManager.getInfo();
     if (runInfo.isFirstRun) {
       await vscode.commands.executeCommand('thorg.walkthrough.open');
       await this.extensionRunManager.markAsRun();
     }
   }
   ```

**Timing Consideration**: The walkthrough opens BEFORE server is ready. This is intentional because:
- Walkthrough is educational/informational, not functional
- Commands requiring server will wait (via `ServerDependentCommandWrapper`)
- User can start learning while server initializes in background
- Better UX: immediate engagement rather than waiting

**Dependencies**: Phase 3 (command must exist)

**Verification**: Fresh install shows walkthrough automatically; subsequent activations do not.

---

### Phase 5: Unit Tests for OpenWalkthroughCommand

**Goal**: Add automated test coverage for the walkthrough command.

**Components Affected**:
- `src/vscode/commands/walkthrough/OpenWalkthroughCommand.test.ts` (new)

**Key Steps**:
1. Create test file using vitest
2. Test cases:
   - Command ID is `thorg.walkthrough.open`
   - Command title follows naming convention
   - `func()` calls `vscode.commands.executeCommand` with correct parameters
3. Mock `vscode.commands.executeCommand` using vitest mocks

**Test Structure**:
```typescript
describe('OpenWalkthroughCommand', () => {
  describe('GIVEN OpenWalkthroughCommand', () => {
    it('THEN has correct command ID', () => {
      // Verify id === 'thorg.walkthrough.open'
    });

    it('THEN has correct title', () => {
      // Verify title follows "Thorg/Help: Open Getting Started Walkthrough"
    });
  });

  describe('WHEN func() is called', () => {
    it('THEN executes openWalkthrough with correct ID', async () => {
      // Mock vscode.commands.executeCommand
      // Verify called with ('workbench.action.openWalkthrough', 'thorg.thorg.walkthrough.gettingStarted', false)
    });
  });
});
```

**Dependencies**: Phase 3

**Verification**: `npm run test` passes including new tests.

---

## 4. Technical Considerations

### Walkthrough Step Content Guidelines

Each step markdown file should:
- Be concise (3-5 sentences max)
- Include one command link if applicable: `[Try Quick Search](command:thorg.search.quick.all)`
- Include one doc link: `[Learn more](https://notes.thorg.app/notes/<id>)`
- Avoid images initially (add later if needed for clarity)

### Walkthrough ID Format
- Publisher ID: `thorg`
- Extension ID: `thorg`
- Walkthrough ID: `thorg.walkthrough.gettingStarted`
- Full VSCode ID: `thorg.thorg.walkthrough.gettingStarted`

### Command Links in Markdown
```markdown
[Open Quick Search](command:thorg.search.quick.all)
[Register a Vault](command:thorg.workspace.vault.register)
```

### External Links
```markdown
[Note Documentation](https://notes.thorg.app/notes/kdxjdpvdevmblpn3zkfywz1)
```

### Error Handling
- If walkthrough command fails, log error but don't block activation
- First-run check errors should not prevent extension activation

---

## 5. Testing Strategy

### Automated Tests
- Unit test for `OpenWalkthroughCommand` (see Phase 5)
- Integration test not feasible (requires VSCode runtime for walkthrough rendering)

### Manual Testing
1. **Walkthrough Visibility**: Open Getting Started (`Cmd+Shift+P` > "Welcome: Open Walkthrough")
2. **Command Trigger**: Execute `thorg.walkthrough.open`
3. **Step Navigation**: Click through all steps
4. **Command Links**: Verify command links execute correctly
5. **External Links**: Verify doc links open in browser
6. **First Run**: Clear extension state (via dev tools), restart, verify auto-open

### Key Scenarios
| Scenario | Expected Behavior |
|----------|------------------|
| Fresh install | Walkthrough auto-opens |
| Second activation | Walkthrough does NOT auto-open |
| `thorg.walkthrough.open` | Opens Getting Started with Thorg walkthrough selected |
| Click command link in step | Executes the command (may wait for server) |
| Click external link | Opens https://notes.thorg.app in browser |
| All steps completed | Walkthrough shows checkmarks |

### Edge Cases
- Server-dependent commands wait appropriately
- User dismisses walkthrough mid-way (state tracked by VSCode)
- Extension state cleared (treats as first run)

---

## 6. Decisions Summary

### From `decisions.md`
| Decision | Choice |
|----------|--------|
| First-Run Auto-Open | Yes, on first installation only |
| Walkthrough Scope | Comprehensive (10+ steps) |
| Visual Media | Text/Markdown only |
| PackageJsonUpdater | Manual edit for walkthroughs (command via UpdatePackageCommandsCommand) |
| Completion Events | `.yesterday` for visit history, `.all` for quick search |

### Timing Decision (NEW)
**Question**: Should walkthrough open BEFORE or AFTER server is ready?

**Decision**: BEFORE server is ready.

**Rationale**:
1. Educational content doesn't require server
2. Commands requiring server use `ServerDependentCommandWrapper` which handles waiting
3. Faster perceived startup for new users
4. Server initialization continues in background

### Settings Mentions (NEW)
**Question**: Should settings be inline within existing steps or separate dedicated steps?

**Decision**: Inline within relevant steps, PLUS one dedicated "Settings Overview" step.

**Rationale**:
1. Most settings are contextual (e.g., visit history settings in visit history step)
2. One dedicated step provides discoverability
3. Balances comprehensiveness with flow

---

## 7. Proposed Walkthrough Steps (10 Steps - Comprehensive)

Based on the requirements and decisions:

| Step | Title | Content Focus | Command Link | Completion Event |
|------|-------|---------------|--------------|------------------|
| 1 | Welcome to Thorg | What is Thorg PKM, local-first philosophy | None | onStepSelected |
| 2 | Notes: Your Building Blocks | Markdown + frontmatter + unique ID | None | onStepSelected |
| 3 | Hierarchical Organization | Dot-delimited naming (grandparent.parent.child) | None | onStepSelected |
| 4 | Vaults and Workspaces | Vault = folder, Workspace = collection of vaults, Register Vault setting | `thorg.workspace.vault.register` | `onCommand:thorg.workspace.vault.register` |
| 5 | Visit History | What is visit history, personalized filtering, inline mention of visit history settings | `thorg.search.quick.visited-since.yesterday` | `onCommand:thorg.search.quick.visited-since.yesterday` |
| 6 | Quick Search | Find notes instantly with filters (all, visited-since, updated-since) | `thorg.search.quick.all` | `onCommand:thorg.search.quick.all` |
| 7 | Time-Based Filters | Visit history filters: today, yesterday, this week, etc. | `thorg.search.quick.visited-since.this-week` | onStepSelected |
| 8 | Settings Overview | How to access Thorg settings, key settings categories | `workbench.action.openSettings?q=thorg` | onStepSelected |
| 9 | Machine Name & Username | Explain machine name and Thorg username for multi-device tracking | None | onStepSelected |
| 10 | Getting Help | Resources: command palette, documentation, troubleshooting | None | onStepSelected |

### Step Order Rationale
- **Visit History (5) before Quick Search (6)**: Establishes the concept of "visited notes" before showing search that uses it
- **Settings Overview (8) after core features**: Users understand what they're configuring
- **Getting Help (10) last**: Natural conclusion with resources for next steps

---

## 8. File Structure Summary

```
thorg-vscode/
├── package.json                           # MODIFY: Add walkthroughs contribution (manual)
├── media/
│   └── walkthrough/                       # NEW: Walkthrough markdown content
│       ├── step-welcome.md
│       ├── step-notes.md
│       ├── step-hierarchy.md
│       ├── step-vaults-workspaces.md
│       ├── step-visit-history.md
│       ├── step-quick-search.md
│       ├── step-time-filters.md
│       ├── step-settings-overview.md
│       ├── step-machine-username.md
│       └── step-getting-help.md
└── src/
    ├── extension.ts                       # MODIFY: Create/pass ExtensionRunManager
    └── vscode/
        ├── commands/
        │   └── walkthrough/               # NEW: Walkthrough command
        │       ├── OpenWalkthroughCommand.ts
        │       └── OpenWalkthroughCommand.test.ts
        └── startup/
            ├── Initializer.ts             # MODIFY: First-run walkthrough logic
            └── commandFactory/
                └── ServerIndependentCommandFactory.ts  # MODIFY: Register command
```

---

## 9. Implementation Order Recommendation

1. **Phase 1** - Content files (can be iterated on)
2. **Phase 2** - Package.json walkthrough definition
3. **Phase 3** - Open command and registration
4. **Phase 5** - Unit tests for command (can parallel with Phase 3)
5. **Phase 4** - Auto-open on first run (after command works)
6. **Final** - End-to-end manual testing

**Estimated Effort**: ~4-6 hours for all phases.

---

## 10. Reviewer Feedback Resolution

### Critical Issues - RESOLVED

| Issue | Resolution |
|-------|------------|
| Step count (6 vs 10+) | Expanded to 10 steps (Section 7) |
| Step order (Quick Search before Visit History) | Fixed: Visit History (step 5) now before Quick Search (step 6) |
| Completion event (`.today` vs `.yesterday`) | Fixed: Using `thorg.search.quick.visited-since.yesterday` |

### Major Concerns - RESOLVED

| Concern | Resolution |
|---------|------------|
| Auto-open lacks detail | Specified exact integration point: `Initializer.initialize()` after `registerCommands()`, with code snippets (Phase 4) |
| Missing test strategy | Added Phase 5 with unit test plan for `OpenWalkthroughCommand` |
| Delay in Phase 4 | **REMOVED** - No delays. Walkthrough opens immediately after commands are registered |
| package.json edit clarity | Clarified: `contributes.walkthroughs[]` is manual, command goes through `UpdatePackageCommandsCommand` |

### Questions - ANSWERED

| Question | Answer |
|----------|--------|
| Additional 4+ steps? | Added: Time-Based Filters, Settings Overview, Machine Name & Username, Getting Help (Section 7) |
| Walkthrough BEFORE or AFTER server? | BEFORE - Server not needed, commands wait via wrapper, better UX (Section 6) |
| Settings inline or separate? | Both: Inline mentions in relevant steps + one dedicated "Settings Overview" step (Section 6) |

### Rejected Feedback
None - all feedback was valid and has been incorporated.

---

## 11. Open Items for Implementor

1. Verify note IDs are accessible at https://notes.thorg.app
2. Update `CommandTitleGenerator` when adding new command
3. Test command links in markdown work correctly
4. Ensure walkthrough shows in Getting Started page
5. Verify `ExtensionRunManagerVSC.reset()` works for testing first-run scenario
