# Development Workflow

## Commands

```bash
# Development server with HMR
npm run dev

# Build (type-check + bundle)
npm run build

# Lint
npm run lint

# Run tests in watch mode
npm run test

# Run tests once
npm run test:run

# Run a single test file
npx vitest run src/test/example.test.ts
```

## Dev Bootstrap

The `src/internal/dev/` directory contains development testing components for local bidirectional sync testing.

### Running the Dev Bootstrap

```bash
npm run dev
```

Opens `DevBootstrapApp` which provides side-by-side editors:
- **Left**: VSCode emulator (raw textarea, simulates external source)
- **Right**: ThorgMarkdownEditor (WYSIWYG)

### Focus-Based Sync Guards

The dev bootstrap demonstrates the production VSCode integration pattern using a simple boolean (`isVscodeActive`):

| VSCode Focused | VSCode Edit | WYSIWYG Edit |
|----------------|-------------|--------------|
| true           | SYNC        | BLOCK        |
| false          | BLOCK       | SYNC         |

Visual feedback: The active panel has a cyan border highlight. Initially, WYSIWYG is considered active (`isVscodeActive = false`).

### Files

- `DevBootstrapApp.tsx` - Main dev testing component with sync guards
- `DevVSCEditorEmulator.tsx` - Simple textarea emulating VSCode text editor
- `DevBootstrapApp.css` - Styling including active panel indicator

## Documentation Hierarchy

```
doc/
├── external/    # Consumer-facing documentation (integration guides, API docs)
│   └── synchronization-guide.md  # How to integrate with ThorgMarkdownEditor
└── internal/    # Implementation details, design decisions, analysis
    └── fork-editor/              # Analysis of forked/referenced projects
```

- **`doc/external/`**: Documentation for consumers of this library
- **`doc/internal/`**: Internal design docs, not for external consumption
