# Implementation Summary: Remove Extension-to-Webview Focus Messaging

## Status: COMPLETED

All 6 phases of the plan have been implemented successfully.

## Files Deleted

1. `/thorg-vscode-shared-ts/src/messaging/handler/FocusNoteChangeHandlerTowardsWebview.ts`
2. `/webview/thorg/context/FocusNoteContext.tsx`
3. `/webview/thorg/hook/useForceRerender.ts`

## Files Modified

### Phase 1: Message Type Infrastructure

| File | Changes |
|------|---------|
| `thorg-vscode-shared-ts/src/messages/MessageType.ts` | `ExtensionToWebviewMessageType` now `never` with comment explaining SSE flow |
| `thorg-vscode-shared-ts/src/messages/types.ts` | Removed `FocusNoteChangedMessage`, `ExtensionToWebviewMessage` is now `never`, `isExtensionToWebviewMessage()` always returns false |
| `thorg-vscode-shared-ts/src/messages/validators.ts` | `isValidThorgMessage()` now only validates `log` type |
| `thorg-vscode-shared-ts/src/messages/types.test.ts` | Removed focus message tests, added test for `never` direction |

### Phase 2: Messaging Interfaces

| File | Changes |
|------|---------|
| `thorg-vscode-shared-ts/src/messaging/ExtensionMessageHandler.ts` | Removed `send()` method from interface |
| `thorg-vscode-shared-ts/src/messaging/WebviewMessageHandler.ts` | Removed `on()` method from interface |
| `thorg-vscode-shared-ts/src/messaging/impl/ExtensionMessageHandlerImpl.ts` | Removed `send()` method, factory returns `ExtensionMessageHandler` instead of `FocusNoteChangeHandlerTowardsWebview` |
| `thorg-vscode-shared-ts/src/messaging/impl/WebviewMessageHandlerImpl.ts` | Removed `on()` method, listeners map, and message handling logic |

### Phase 3: Handler Index

| File | Changes |
|------|---------|
| `thorg-vscode-shared-ts/src/messaging/handler/index.ts` | Now empty module with comment explaining deletion |

### Phase 4: Extension-Side Views

| File | Changes |
|------|---------|
| `src/vscode/webview/mainTab/ThorgTabView.ts` | Removed `focusNoteChangeListener` parameter and handler registration, changed `messageHandler` type to `ExtensionMessageHandler` |
| `src/vscode/webview/mainTab/ThorgTabViewProvider.ts` | Removed `focusNoteChangeListener` parameter from constructor |
| `src/vscode/startup/Initializer.ts` | Updated `ThorgTabViewProvider` instantiation (removed focusNoteChangeListener param) |
| `src/vscode/webview/ThorgPanelView.ts` | Removed `focusNoteChangeListener` parameter and handler registration, changed `_messageHandler` type to `ExtensionMessageHandler` |

### Phase 5: Webview Focus Handling

| File | Changes |
|------|---------|
| `webview/thorg/index.tsx` | Removed `FocusNoteProvider` wrapper and `useFocusNote` hook, removed `focusNoteInfo` prop from `ThorgViewVSC` |
| `thorg-presentation/src/components/vsc/view/ThorgViewVSC/ThorgViewVSC.types.ts` | Removed `FocusNoteInfo` interface and `focusNoteInfo` prop |
| `thorg-presentation/src/components/vsc/view/ThorgViewVSC/ThorgViewVSC.tsx` | Completely rewrote to use SSE-only focus handling via `focusState`, removed message-based focus path, simplified UI to show `noteId` from SSE or "Waiting for focus events..." |
| `thorg-presentation/src/components/vsc/view/ThorgViewVSC/ThorgViewVSC.stories.tsx` | Added explicit `null` values for required props |

### Phase 6: Documentation

| File | Changes |
|------|---------|
| `thorg-vscode-shared-ts/CLAUDE.md` | Rewrote to document unidirectional messaging (Webview->Extension only) and SSE-based focus flow |

## Key Decisions Made (from Plan)

1. **Initial Focus Bootstrap**: Accepted limitation - user must change focus once after webview opens
2. **Logging Infrastructure**: KEPT for future use - `LogMessage`, `send()` method, `WebviewToExtensionMessage`
3. **`useWebviewMessageHandler`**: KEPT - but the hook's `on()` method is no longer available (removed from interface)
4. **`never` Types**: KEPT - documents intentionally empty Extension-to-Webview direction
5. **UI Display**: Shows `noteId` from SSE or "Waiting for focus events..."

## Verification

- `npm run compile`: SUCCESS
- Grep verification: No remaining code references to `focusNoteChanged`, `FocusNoteChangedMessage`, `FocusNoteChangeHandlerTowardsWebview`, `FocusNoteProvider`, `useFocusNote`, `FocusNoteContext`, or `FocusNoteInfo`
- Tests: All relevant tests pass (131 passed). ENOSPC errors in test runner are disk space issues unrelated to code changes.

## Architecture After Change

```
Extension                          Webview
   |                                  |
   |--[Server API]--> Server -------->|---> SSE (noteInFocus)
                      (broadcasts)         |
                                      ThorgViewVSC uses SSE only
                                      Shows noteId or "Waiting..."
```

Logging infrastructure preserved for future use:
```
Webview --[log message]--> Extension (via postMessage)
```
