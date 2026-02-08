# Implementation Summary: Route Webview Logging to Extension

## Overview

Successfully implemented routing of webview `Out`/`OutFactory` logging to the VSCode extension's output channel and rotating log files.

## Changes Summary

### New Files Created (4)

| File | Description |
|------|-------------|
| `thorg-vscode-shared-ts/src/logging/WebviewLogSink.ts` | LogSink implementation that sends log entries to the extension via `vscodeApi.postMessage()` |
| `thorg-vscode-shared-ts/src/logging/index.ts` | Barrel export for logging module |
| `src/vscode/logging/receiver/WebviewLogReceiver/WebviewLogReceiver.ts` | Extension-side receiver that forwards webview logs to the main logging infrastructure |
| `src/vscode/logging/receiver/WebviewLogReceiver/index.ts` | Barrel export |

### Test Files Created (2)

| File | Description |
|------|-------------|
| `thorg-vscode-shared-ts/src/logging/WebviewLogSink.test.ts` | Unit tests for WebviewLogSink |
| `src/vscode/logging/receiver/WebviewLogReceiver/WebviewLogReceiver.test.ts` | Unit tests for WebviewLogReceiver |

### Modified Files (8)

| File | Change |
|------|--------|
| `thorg-vscode-shared-ts/src/messages/types.ts` | Changed `LogMessage` to carry `LogEntry` instead of `level`/`message`/`values` |
| `thorg-vscode-shared-ts/src/messages/types.test.ts` | Updated tests for new `LogMessage` structure |
| `thorg-vscode-shared-ts/src/index.ts` | Added export for `logging` module |
| `thorg-vscode-shared-ts/vitest.unittest.config.mts` | Added alias resolution for `thorg-core-shared-ts` |
| `src/vscode/logging/factory/MainOutFactory/MainOutFactory.ts` | Added `getLogSink()` method |
| `src/vscode/logging/index.ts` | Added export for `WebviewLogReceiver` |
| `webview/thorg/index.tsx` | Replaced `ConsoleOutFactory` with webview-routed logging |
| `src/vscode/webview/mainTab/ThorgTabView.ts` | Added `WebviewLogReceiver` wiring |
| `src/vscode/webview/mainTab/ThorgTabViewProvider.ts` | Added `LogSink` parameter for webview logging |
| `src/vscode/startup/Initializer.ts` | Changed `outFactory` type to `MainOutFactory`, wired `logSink` |

## Architecture

```
[Webview]                        [Extension]
    |                                 |
OutGeneral                            |
    |                                 |
LogEntryFactory (creates LogEntry)    |
    |                                 |
WebviewLogSink                        |
    |   (wraps LogEntry in LogMessage)
    v                                 |
vscodeApi.postMessage(LogMessage)     |
    |                                 |
    +----- window.postMessage() ----->|
                                      v
                          ExtensionMessageHandler.on('log')
                                      |
                                      v
                          WebviewLogReceiver.handleLog()
                                      |
                                      v
                          MainOutFactory.getLogSink()
                                      |
                          OutputChannel + File Sinks
```

## Key Design Decisions

1. **WebviewLogSink directly uses `WebviewApi<unknown>`** - Avoids circular dependency with `WebviewMessageHandler` which requires `OutFactory` in its constructor.

2. **LogMessage carries full LogEntry** - Preserves all metadata (origin, sequence number, timestamp, class name) for debugging. The `ClientLogOrigin.WEBVIEW_MAIN` origin identifies webview logs.

3. **MainOutFactory.getLogSink()** - New method exposes an aggregate sink wrapped in `NoThrowLogSinkDecorator` for error isolation.

4. **Inline OutFactory in index.tsx** - Simple enough not to warrant a separate class (KISS/PARETO).

## Test Results

- All unit tests pass (852 tests)
- Compilation successful
- One pre-existing flaky integration test timeout (unrelated to these changes)

## Manual Testing Required

1. Open Thorg webview in VSCode
2. Trigger an action that logs (e.g., component mount)
3. Check Thorg output channel for webview logs (should show `WEBVIEW_MAIN` origin)
4. Check rotating log file for webview entries
