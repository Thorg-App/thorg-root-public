# Implementation Plan: Remove Extension-to-Webview Focus Messaging

## Revision Summary

This revision addresses reviewer feedback with the following user decisions:

| Item | Decision | Rationale |
|------|----------|-----------|
| Initial Focus Bootstrap | Accept limitation | User must change focus once for webview to show content. Out of scope for this task. |
| Logging Infrastructure | Keep for future use | Will be used soon in a future task. Infrastructure remains intact but unused. |
| `useWebviewMessageHandler` | Keep | Required for logging infrastructure |
| `never` Types | Keep | Documents intentionally empty direction; clean type system |
| Console.log cleanup | Out of scope | Keep focus on messaging removal |

---

## Problem Understanding

### Goal
Remove the Extension-to-Webview messaging path for focus note changes. The webview should exclusively rely on SSE events (`noteInFocus`) from the server for focus information.

### Key Constraints
1. **Keep logging infrastructure**: Webview-to-Extension `log` message infrastructure MUST remain (for future use)
2. **SSE provides focus**: Webview gets focus info via SSE `noteInFocus` events (already implemented)
3. **Clean removal**: No dead code related to focus messaging, but logging infrastructure stays
4. **Tests pass**: Update/remove tests as needed
5. **Accepted limitation**: First focus requires user to change focus once (no bootstrap mechanism)

### Assumptions
- The SSE flow is stable and provides the authoritative focus state
- SSE provides `noteId` directly (superior to message-based `notePath`)
- The server-side `FocusNoteChangeHandlerSendToServer` remains unchanged
- Logging infrastructure will be used in a near-future task

---

## High-Level Architecture

### Current State (Dual Path - PROBLEM)
```
Extension                          Webview
   |                                  |
   |--[Message: focusNoteChanged]--->|---> FocusNoteContext
   |                                  |          |
   |--[Server API]--> Server -------->|---> SSE (noteInFocus)
                      (broadcasts)         |
                                      ThorgViewVSC uses BOTH
```

### Target State (SSE Only - SOLUTION)
```
Extension                          Webview
   |                                  |
   |--[Server API]--> Server -------->|---> SSE (noteInFocus)
                      (broadcasts)         |
                                      ThorgViewVSC uses SSE only

NOTE: On webview open, shows "Waiting..." until user changes focus.
      This is an accepted limitation for this task.
```

### Data Flow After Change
1. User focuses a note in VSCode editor
2. `FocusNoteChangeListener` detects change, notifies handlers
3. `FocusNoteChangeHandlerSendToServer` sends focus event to server (KEEP)
4. Server broadcasts `noteInFocus` SSE event with `noteId`
5. Webview's `ThorgSSEClient` receives event
6. `ThorgViewVSC` updates state directly from SSE event

---

## Implementation Phases

---

### Phase 1: Remove Message Type Infrastructure

**Goal**: Remove `focusNoteChanged` message type definition and related type guards

**Components Affected**:
- `thorg-vscode-shared-ts/src/messages/`

**Key Steps**:
1. **`MessageType.ts`**: Remove `'focusNoteChanged'` from `ExtensionToWebviewMessageType`
   - Result: `ExtensionToWebviewMessageType` becomes `never`
   - Keep the type alias (documents that Extension-to-Webview direction is intentionally empty)

2. **`types.ts`**:
   - Remove `FocusNoteChangedMessage` interface
   - Update `ExtensionToWebviewMessage` type (becomes `never`)
   - Keep `isExtensionToWebviewMessage()` type guard (returns `false` for clarity; documents intent)
   - Keep `LogMessage`, `WebviewToExtensionMessage`, `isWebviewToExtensionMessage()`

3. **`validators.ts`**:
   - Update `isValidThorgMessage()` to only check for `'log'`
   - Remove `'focusNoteChanged'` from validation

4. **`types.test.ts`**:
   - Remove tests for `FocusNoteChangedMessage`
   - Remove tests for `isExtensionToWebviewMessage()` identifying focus messages
   - Keep tests for `LogMessage` and `isWebviewToExtensionMessage()`

**Dependencies**: None

**Verification**:
- TypeScript compilation succeeds
- `npm run test:shared` passes

---

### Phase 2: Simplify Messaging Interfaces

**Goal**: Remove Extension-to-Webview messaging capability from handler interfaces while keeping logging infrastructure

**Components Affected**:
- `thorg-vscode-shared-ts/src/messaging/`

**Key Steps**:

1. **`ExtensionMessageHandler.ts`**:
   - Remove `send<T extends ExtensionToWebviewMessage>()` method from interface
   - Keep `on()` method for receiving Webview-to-Extension messages (logging)
   - Keep `dispose()` method

2. **`WebviewMessageHandler.ts`**:
   - Remove `on<T extends ExtensionToWebviewMessage['type']>()` method from interface
   - Keep `send()` method for Webview-to-Extension messages (logging)
   - Keep `initialize()` and `dispose()` methods

3. **`impl/ExtensionMessageHandlerImpl.ts`**:
   - Remove `send()` method implementation
   - Remove `FocusNoteChangeHandlerTowardsWebview` import
   - Update factory function `createExtensionMessageHandler()`:
     - Return `ExtensionMessageHandler` instead of `FocusNoteChangeHandlerTowardsWebview`
     - Simply return `new ExtensionMessageHandlerImpl(...)`

4. **`impl/WebviewMessageHandlerImpl.ts`**:
   - Remove `on()` method implementation
   - Remove `listeners` map for `ExtensionToWebviewMessageType`
   - Simplify `handleMessage()` - only validate it's a Webview message origin
   - Keep `send()` method (for logging infrastructure)

**Dependencies**: Phase 1 must be complete

**Verification**:
- TypeScript compilation succeeds
- No unused imports/types
- Logging infrastructure remains intact (verify `send()` method signature unchanged)

---

### Phase 3: Delete Focus Message Handler

**Goal**: Remove the `FocusNoteChangeHandlerTowardsWebview` class entirely

**Components Affected**:
- `thorg-vscode-shared-ts/src/messaging/handler/`

**Key Steps**:

1. **DELETE** `handler/FocusNoteChangeHandlerTowardsWebview.ts`

2. **`handler/index.ts`**:
   - Remove export of `FocusNoteChangeHandlerTowardsWebview`
   - File may become empty or only contain other exports

3. **`messaging/index.ts`**:
   - Update exports as needed (handler may still have other contents)

**Dependencies**: Phase 2 must be complete (factory no longer returns this type)

**Verification**:
- No compilation errors about missing exports
- Grep confirms no remaining imports of `FocusNoteChangeHandlerTowardsWebview`

---

### Phase 4: Update Extension-Side Views

**Goal**: Remove focus handler registration from webview providers

**Components Affected**:
- `src/vscode/webview/mainTab/ThorgTabView.ts`
- `src/vscode/webview/ThorgPanelView.ts`

**Key Steps**:

1. **`ThorgTabView.ts`**:
   - Remove import of `FocusNoteChangeHandlerTowardsWebview`
   - Change `messageHandler` type from `FocusNoteChangeHandlerTowardsWebview` to `ExtensionMessageHandler`
   - Remove `focusNoteChangeListener.registerHandler(this.messageHandler)`
   - Remove `focusNoteChangeListener.unregisterHandler(this.messageHandler)` from dispose
   - Keep `messageHandler` for logging infrastructure (even if unused now)

2. **`ThorgPanelView.ts`**:
   - Same changes as ThorgTabView.ts
   - Change `_messageHandler` type from `FocusNoteChangeHandlerTowardsWebview` to `ExtensionMessageHandler`

3. **Update imports in both files**:
   - Use `createExtensionMessageHandler` (returns `ExtensionMessageHandler` now)
   - Remove any `FocusNoteChangeHandlerTowardsWebview` imports

**Dependencies**: Phase 3 must be complete

**Verification**:
- TypeScript compilation succeeds
- Views still initialize without errors

---

### Phase 5: Rewrite Webview Focus Handling

**Goal**: Replace message-based FocusNoteContext with SSE-based focus handling

**Components Affected**:
- `webview/thorg/context/FocusNoteContext.tsx`
- `webview/thorg/hook/useForceRerender.ts`
- `webview/thorg/hook/useWebviewMessageHandler.ts`
- `webview/thorg/index.tsx`
- `thorg-presentation/src/components/vsc/view/ThorgViewVSC/`

**Key Steps**:

1. **DELETE** `webview/thorg/context/FocusNoteContext.tsx`:
   - This context is no longer needed
   - SSE handling already exists in `ThorgViewVSC`

2. **DELETE** `webview/thorg/hook/useForceRerender.ts`:
   - This was a workaround for message timing issues
   - No longer needed without message-based focus

3. **KEEP** `webview/thorg/hook/useWebviewMessageHandler.ts`:
   - Required for logging infrastructure (will be used in future task)
   - Remove any `on()` usage related to focus (if present)
   - Keep `send()` capability for logging

4. **`webview/thorg/index.tsx`**:
   - Remove `FocusNoteProvider` wrapper
   - Remove `useFocusNote` hook usage
   - Remove `focusNoteInfo` prop from `ThorgViewVSC`
   - Keep other providers (InitData, ServerClient, SSEClient)
   - Keep any logging-related message handler setup

5. **`ThorgViewVSC.tsx`** (thorg-presentation):
   - Remove `focusNoteInfo` prop
   - Use `sseFocusState.noteId` as the canonical focus source
   - Remove the `useEffect` that fetches note ID from path (was for message-based flow)
   - Rename `sseFocusState` to clearer name like `focusState` or `currentFocus`
   - Update graph request logic to use SSE-provided `noteId` directly
   - Remove `lastFocusedNoteId` state (SSE gives us noteId directly)
   - **UI Changes**:
     - "Current Note" panel: Display `focusState.noteId` (instead of `notePath`)
     - If `noteId` is null: Show "Waiting for focus events..." (accepted limitation)
     - Remove separate "SSE Focus Events" panel (redundant now)
     - Single unified display of current focus using SSE state

6. **`ThorgViewVSC.types.ts`**:
   - Remove `FocusNoteInfo` interface
   - Remove `focusNoteInfo` from `ThorgViewVSCProps`

**Important: UI Display Clarification**

After migration, the "Current Note" panel will show:
- When a note is focused: The `noteId` from SSE (e.g., "abc123")
- When no focus yet: "Waiting for focus events..."

This is a simplification. The `noteId` is the authoritative identifier. If displaying human-readable note title/path is needed, that would be a separate enhancement (fetch note details via API using `noteId`).

**Dependencies**: Phases 1-4 complete

**Verification**:
- Focus changes propagate via SSE when switching notes
- Graph updates correctly when focus changes
- No console errors related to focus handling
- UI shows `noteId` (or "Waiting...") correctly

---

### Phase 6: Update Documentation and Tests

**Goal**: Update documentation to reflect messaging is now unidirectional (Webview-to-Extension only)

**Components Affected**:
- `thorg-vscode-shared-ts/CLAUDE.md`
- Various test files

**Key Steps**:

1. **`thorg-vscode-shared-ts/CLAUDE.md`** - Rewrite messaging section:
   ```markdown
   ## Architecture

   ### Messaging (Unidirectional: Webview -> Extension only)

   The messaging system supports Webview-to-Extension communication for logging.
   Extension-to-Webview direction is intentionally disabled (types exist but are `never`).

   - Webview -> Extension: `log` (structured logging with values)

   ### Focus State

   Focus information flows via SSE (Server-Sent Events):
   - User focuses note in editor
   - Extension sends focus event to server
   - Server broadcasts `noteInFocus` SSE event to webview
   - Webview receives `noteId` directly via SSE

   NOTE: On webview open, focus shows "Waiting..." until user changes focus.
   This is because SSE broadcasts changes, not current state.
   ```

2. **Review and update any remaining tests** that reference:
   - `focusNoteChanged`
   - `FocusNoteChangedMessage`
   - `ExtensionToWebviewMessage` (tests should reflect it's `never` now)
   - `FocusNoteChangeHandlerTowardsWebview`

3. **Run full test suite**:
   - `npm run test`
   - `npm run test:vscode`
   - `npm run test:core`

4. **Grep verification**:
   - `grep -r "focusNoteChanged" --include="*.ts" --include="*.tsx"` should return no matches
   - `grep -r "FocusNoteChangedMessage" --include="*.ts" --include="*.tsx"` should return no matches

**Dependencies**: All previous phases complete

**Verification**:
- All tests pass
- Documentation accurately reflects current architecture
- Grep verification confirms complete removal

---

## Technical Considerations

### Type Safety After Removal
When `ExtensionToWebviewMessageType` becomes empty (`never`):
- `ExtensionToWebviewMessage` becomes `never`
- `isExtensionToWebviewMessage()` always returns `false`
- **Keep these types** - they document that Extension-to-Webview direction is intentionally empty
- Future extensibility if bidirectional messaging is ever needed

### Logging Infrastructure (PRESERVED)
The logging flow (Webview-to-Extension) infrastructure is preserved for future use:
- `WebviewMessageHandler.send({ type: 'log', ... })`
- `ExtensionMessageHandler.on('log', callback)`

**Note**: This infrastructure is currently unused but will be utilized in a future task. This is an intentional decision, not dead code.

### SSE Connection Lifecycle
Ensure SSE connection in `ThorgViewVSC`:
- Connects when `thorgSSEClient` becomes available
- Disconnects on cleanup
- Handles reconnection if needed

This is already implemented; just verify it remains stable.

### Accepted Limitation: Initial Focus State
When webview opens:
- If user already has a note focused, webview shows "Waiting for focus events..."
- User must change focus once for webview to display content
- This is accepted for this task; a bootstrap mechanism could be added later if needed

---

## Testing Strategy

### Unit Tests
1. **Message types**: Verify `LogMessage` still works correctly
2. **Validators**: Verify only `'log'` messages are validated
3. **Type guards**: Verify `isWebviewToExtensionMessage()` works
4. **Empty types**: Verify `ExtensionToWebviewMessageType` is `never`

### Integration Tests
1. **SSE focus flow**: Change focus in editor, verify webview receives SSE event and updates

### Manual Testing
1. Open Thorg tab view
2. Verify "Waiting for focus events..." is shown initially (accepted limitation)
3. Focus a note in editor
4. Verify:
   - Focus panel shows `noteId`
   - Graph updates to show focused note
   - No console errors
5. Focus different notes and verify updates

---

## Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Logging infrastructure unused | N/A | N/A | Intentional - will be used in future task |
| SSE timing issues | Low | Medium | SSE already working; no changes to SSE code |
| Missing focus updates | Low | High | Manual testing after phase 5 |
| Stale code references | Medium | Low | Use grep/TypeScript to find all references |
| Initial focus limitation confuses users | Medium | Low | Accepted limitation; clear "Waiting..." message |

---

## File Change Summary

### Files to DELETE
- `thorg-vscode-shared-ts/src/messaging/handler/FocusNoteChangeHandlerTowardsWebview.ts`
- `webview/thorg/context/FocusNoteContext.tsx`
- `webview/thorg/hook/useForceRerender.ts`

### Files to MODIFY (Major Changes)
- `thorg-vscode-shared-ts/src/messages/types.ts`
- `thorg-vscode-shared-ts/src/messages/MessageType.ts`
- `thorg-vscode-shared-ts/src/messages/validators.ts`
- `thorg-vscode-shared-ts/src/messages/types.test.ts`
- `thorg-vscode-shared-ts/src/messaging/ExtensionMessageHandler.ts`
- `thorg-vscode-shared-ts/src/messaging/WebviewMessageHandler.ts`
- `thorg-vscode-shared-ts/src/messaging/impl/ExtensionMessageHandlerImpl.ts`
- `thorg-vscode-shared-ts/src/messaging/impl/WebviewMessageHandlerImpl.ts`
- `thorg-vscode-shared-ts/src/messaging/handler/index.ts`
- `src/vscode/webview/mainTab/ThorgTabView.ts`
- `src/vscode/webview/ThorgPanelView.ts`
- `webview/thorg/index.tsx`
- `thorg-presentation/src/components/vsc/view/ThorgViewVSC/ThorgViewVSC.tsx`
- `thorg-presentation/src/components/vsc/view/ThorgViewVSC/ThorgViewVSC.types.ts`

### Files to KEEP (Infrastructure for Future Use)
- `webview/thorg/hook/useWebviewMessageHandler.ts` (logging infrastructure)
- `thorg-vscode-shared-ts/src/messages/types.ts` (LogMessage, WebviewToExtensionMessage)
- Type definitions with `never` (documents intentionally empty direction)

### Files to MODIFY (Documentation)
- `thorg-vscode-shared-ts/CLAUDE.md`

---

## Acceptance Criteria

1. **No Extension-to-Webview messages**: `focusNoteChanged` completely removed
2. **Logging infrastructure intact**: `LogMessage`, `send()` method, `WebviewToExtensionMessage` preserved
3. **Focus via SSE only**: `ThorgViewVSC` uses SSE `noteInFocus` events exclusively
4. **UI shows noteId**: "Current Note" panel displays `noteId` from SSE (or "Waiting...")
5. **Clean compilation**: No TypeScript errors
6. **Tests pass**: All existing tests (updated as needed) pass
7. **No dead code**: Grep finds no references to removed types/classes (except logging infra)
8. **Documentation updated**: CLAUDE.md reflects unidirectional messaging and SSE-based focus

---

## Ready for Implementation

This plan has been revised based on reviewer feedback and user decisions:
- Initial focus limitation: **ACCEPTED**
- Logging infrastructure: **KEPT** for future use
- `useWebviewMessageHandler` hook: **KEPT**
- `never` types: **KEPT** for type system documentation
- UI display: **Clarified** - will show `noteId` from SSE

**The plan is ready for implementation.**
