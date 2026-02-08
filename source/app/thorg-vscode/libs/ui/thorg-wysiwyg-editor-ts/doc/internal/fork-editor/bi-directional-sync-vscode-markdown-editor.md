# Bi-Directional Synchronization in VSCode Markdown Editor

## Overview

This document explains how the VSCode Markdown Editor extension maintains synchronization between:
- **VSCode text editor** (the source document)
- **Webview panel** (the Vditor WYSIWYG editor)

The core challenge is preventing infinite update loops when edits in one side trigger updates to the other.

## Architecture

```
+---------------------+                      +---------------------+
|    VSCode Host      |                      |   Webview (Vditor)  |
|---------------------|                      |---------------------|
|                     |    postMessage()     |                     |
|  TextDocument       | ------------------>  |  vditor.setValue()  |
|  (source of truth)  |   {command:'update'} |                     |
|                     |                      |                     |
|                     |    postMessage()     |                     |
|  WorkspaceEdit      | <------------------  |  vditor.getValue()  |
|  (applyEdit)        |   {command:'edit'}   |                     |
+---------------------+                      +---------------------+
         ^                                            |
         |                                            |
         +---- Loop Prevention: _panel.active --------+
```

## How Synchronization Works

### VSCode to Webview Flow

1. User edits document in VSCode text editor
2. `onDidChangeTextDocument` fires in extension
3. Guard check: `if (this._panel.active) return` - skip if webview is focused
4. 300ms debounce prevents rapid-fire updates
5. `_update()` sends content via `postMessage({command: 'update', ...})`
6. Webview receives message and calls `vditor.setValue(content)`

### Webview to VSCode Flow

1. User edits in Vditor WYSIWYG editor
2. Vditor `input()` callback fires
3. 100ms debounce batches rapid keystrokes
4. `postMessage({command: 'edit', content})` sent to extension
5. Guard check: `if (this._panel.active)` - only sync if webview IS focused
6. `syncToEditor()` applies edit via `WorkspaceEdit.replace()`

## Loop Prevention Mechanism

The implementation uses a **single, elegant mechanism**: the webview panel's `active` property (focus state).

### The Guard Pattern

```
Direction            | Guard Condition          | Behavior
---------------------|--------------------------|----------------------------------
VSCode -> Webview    | if (_panel.active) return | Skip sync when webview is focused
Webview -> VSCode    | if (_panel.active) {...}  | Only sync when webview is focused
```

**Why this works:**
- When user edits in webview: panel is active, so VSCode->Webview sync is blocked
- When user edits in VSCode: panel is inactive, so Webview->VSCode sync is blocked
- Only one direction can be active at a time based on focus state

### Exception: Save Command

The `save` command handler intentionally **bypasses** the `_panel.active` check:

```
extension.ts:222-227
case 'save': {
    await syncToEditor()      // No active check!
    await this._document.save()
    this._updateEditTitle()
    break
}
```

This ensures content is always persisted regardless of focus state.

## Debounce Timings

| Direction         | Timeout | Purpose                              |
|-------------------|---------|--------------------------------------|
| Webview to VSCode | 100ms   | Batches rapid keystrokes             |
| VSCode to Webview | 300ms   | Slower to avoid visual thrashing     |

## Key Code References

### Extension Side (`src/extension.ts`)

| Lines     | Component                                | Description                                    |
|-----------|------------------------------------------|------------------------------------------------|
| 148-162   | `onDidChangeTextDocument` handler        | VSCode->Webview sync with panel active guard   |
| 154       | `if (this._panel.active) { return }`     | The VSCode->Webview guard                      |
| 168-183   | `syncToEditor()` inner function          | Applies webview content to VSCode document     |
| 210-216   | `case 'edit':` handler                   | Webview->VSCode sync with panel active guard   |
| 212       | `if (this._panel.active)`                | The Webview->VSCode guard                      |
| 222-227   | `case 'save':` handler                   | Bypasses active check for explicit saves       |
| 330-346   | `_update()` method                       | Sends content to webview via postMessage       |

### Webview Side (`media-src/src/main.ts`)

| Lines     | Component                        | Description                              |
|-----------|----------------------------------|------------------------------------------|
| 65-69     | Vditor `input()` callback        | 100ms debounce, posts 'edit' command     |
| 96-144    | `message` event listener         | Handles 'update' from extension          |
| 117       | `vditor.setValue(msg.content)`   | Applies received content to editor       |

## Design Decisions

### Full Document Replacement

Every sync operation replaces the entire document content rather than computing incremental diffs. This is simpler but may be inefficient for very large documents.

### Single Panel Pattern

The extension maintains a single `EditorPanel` instance via `currentPanel` static property. Opening a new markdown file reuses or replaces the existing panel.

### Chinese Comments in Source

The original source contains Chinese comments that document design intent. Examples:

- Line 152-153: Explains the panel active guard
  > "don't change webview panel when webview panel is focus"

- Line 211: Documents the edit command guard
  > "Only sync to vsc editor when webview is in editing state, to avoid repeated refresh"

## Limitations

1. **Full document sync**: No incremental updates, entire content replaced each time
2. **No conflict resolution**: Last writer wins if both sides change simultaneously
3. **No error feedback**: If `applyEdit` fails, webview is not notified

## Summary

The bi-directional sync uses panel focus state (`_panel.active`) as the sole mechanism to prevent infinite loops. This approach is simple and effective: whichever side has focus is the "source" that can push changes to the other side.
