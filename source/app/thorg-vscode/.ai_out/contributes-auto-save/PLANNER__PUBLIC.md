# Implementation Plan: VSCode Auto-Save for Markdown Files

## 1. Problem Understanding

### Goal
Add a VSCode extension contribution that sets sensible default auto-save settings for `.md` files:
- `files.autoSave`: `"afterDelay"`
- `files.autoSaveDelay`: `500` (milliseconds)

### Key Insight
This uses `contributes.configurationDefaults` - a static declaration in `package.json` that sets DEFAULT values for existing VSCode settings. This is NOT the same as `contributes.configuration` which defines Thorg's own custom settings.

### Constraints
- Users MUST be able to override these defaults in their own settings (VSCode behavior by design)
- Should follow KISS principle - this is a one-time static declaration
- NOT a candidate for code generation (unlike `contributes.configuration` which is generated from TypeScript definitions)

### Assumptions
- The 500ms delay is acceptable for the use case (fast enough to feel responsive, slow enough to avoid excessive saves)
- Targeting `[markdown]` language selector covers `.md` files appropriately

## 2. High-Level Architecture

### Component Overview
This is a **static configuration change only** - no TypeScript code changes required.

```
package.json
  └── contributes
        ├── configuration        <-- Existing (Thorg custom settings, GENERATED)
        ├── commands             <-- Existing (GENERATED)
        ├── configurationDefaults <-- NEW (static, NOT generated)
        └── ... other contributions
```

### Why NOT Code-Generated?
The existing `contributes.configuration` is generated because:
1. Thorg has many custom settings with complex validation rules
2. Settings definitions are maintained in TypeScript for type safety
3. The generator keeps package.json and TypeScript in sync

`configurationDefaults` is different:
1. It's a simple, static declaration
2. It sets defaults for VSCODE settings, not Thorg settings
3. Values rarely change
4. No TypeScript integration needed

**Conclusion**: Direct edit to `package.json` is the appropriate approach (KISS).

## 3. Implementation Phases

### Phase 1: Add configurationDefaults to package.json

**Goal**: Add the auto-save defaults for markdown files.

**Components Affected**: `package.json` only

**Key Steps**:
1. Open `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/package.json`
2. Add `configurationDefaults` section inside `contributes` object
3. Add the language-specific settings for `[markdown]`

**Target JSON structure** (to be added inside `contributes`):
```json
"configurationDefaults": {
  "[markdown]": {
    "files.autoSave": "afterDelay",
    "files.autoSaveDelay": 500
  }
}
```

**Placement**: Add after `configuration` section, before `menus` section (around line 385 in current package.json).

**Dependencies**: None

**Verification**:
- `npm run compile` succeeds
- Extension loads without errors
- Default settings are applied (see Testing Strategy)

### Phase 2: Create Deep Memory Documentation

**Goal**: Document this pattern for future reference.

**Components Affected**: `ai_input/memory/deep/` (new file)

**Key Steps**:
1. Create new deep memory file at: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/ai_input/memory/deep/vscode-configuration-defaults-vs-configuration.md`
2. Document the distinction between `contributes.configuration` and `contributes.configurationDefaults`
3. Explain when to use each approach

**Dependencies**: Phase 1 complete

**Verification**: File exists and is well-formatted

## 4. Technical Considerations

### VSCode Behavior
- `configurationDefaults` sets DEFAULT values that appear in "Default Settings"
- Users can override in User Settings, Workspace Settings, or Folder Settings
- Language-specific selectors like `[markdown]` apply only to files of that language type
- Multiple extensions can provide defaults for the same setting - last one wins (by extension ID alphabetical order)

### Potential Conflicts
- If user already has `files.autoSave` set globally, their setting takes precedence
- If another extension provides markdown defaults, behavior depends on extension load order
- This is expected and correct VSCode behavior

### No Code Changes Required
This is purely a declarative change. No TypeScript, no runtime code, no tests of our own code.

## 5. Testing Strategy

### Manual Verification Steps

1. **Clean State Test**:
   - Start VSCode with no user settings for `files.autoSave`
   - Open a `.md` file
   - Verify in Settings UI: `files.autoSave` shows "afterDelay" as default for markdown
   - Verify in Settings UI: `files.autoSaveDelay` shows "500" as default for markdown

2. **Override Test**:
   - Set `files.autoSave` to `"off"` in User Settings
   - Verify markdown files respect user setting (no auto-save)

3. **Extension Load Test**:
   - Run `./compile.sh` - should succeed
   - Run extension via `./run.sh` or F5
   - No errors in Extension Host output

### Acceptance Criteria
- [ ] `configurationDefaults` section exists in `package.json`
- [ ] Extension compiles without errors (`./compile.sh` succeeds)
- [ ] Extension loads without errors
- [ ] Default auto-save is "afterDelay" with 500ms delay for markdown files
- [ ] User can override defaults in their settings
- [ ] Deep memory file created and documented

## 6. Deep Memory File

### Location
`/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/ai_input/memory/deep/vscode-configuration-defaults-vs-configuration.md`

### Proposed Content
```markdown
---
desc: "Distinction between contributes.configuration and contributes.configurationDefaults in VSCode extensions"
---

## contributes.configuration vs contributes.configurationDefaults

These are TWO DIFFERENT contribution points in VSCode extensions:

### contributes.configuration (Thorg Custom Settings)
- Defines NEW settings specific to the extension (e.g., `thorg.startupSetup.machineName`)
- In Thorg: GENERATED from TypeScript via `PackageJsonConfigurationUpdater`
- Do NOT edit directly - modify TypeScript definitions instead

### contributes.configurationDefaults (VSCode Setting Defaults)
- Sets DEFAULT values for EXISTING VSCode settings
- Used to provide sensible defaults for the extension's use case
- In Thorg: STATIC declaration, edit directly in `package.json`
- Users can always override in their settings

### Example: Auto-save for Markdown
```json
"configurationDefaults": {
  "[markdown]": {
    "files.autoSave": "afterDelay",
    "files.autoSaveDelay": 500
  }
}
```

This sets defaults for markdown files only. Users retain full control to override.
```

## 7. Open Questions / Decisions Needed

None - the requirements are clear and the approach is straightforward.

---

## Summary

This is a minimal, focused change:
1. Add ~6 lines of JSON to `package.json`
2. Create a documentation file for future reference

Total estimated effort: ~10 minutes of implementation.
