# thorg-react-primitives Implementation

## Plan

**Goal**: Create a skeleton React primitives library with working build, tests, and dev server.

**Steps**:
1. [x] Create directory structure
2. [x] Create configuration files (package.json, tsconfig.*, vite.config.ts, eslint.config.js, playwright.config.ts)
3. [x] Create .mcp.json for Playwright MCP
4. [x] Create source files (index.ts, main.tsx, App.tsx, CSS files)
5. [x] Create Button component (Button.tsx, Button.css, index.ts)
6. [x] Create Button tests (Button.test.tsx)
7. [x] Create test setup (setup.ts)
8. [x] Create CLAUDE.md with Playwright MCP instructions
9. [x] Create .gitignore
10. [x] Create e2e test file
11. [x] Install dependencies
12. [x] Verify build works
13. [x] Verify unit tests pass
14. [x] Verify dev server starts
15. [x] **ITERATION 1**: Fix E2E test failure (exact: true)
16. [x] **ITERATION 1**: Fix minor issues (favicon, CLAUDE.md port)

## Reference Library Analysis

Used `thorg-wysiwyg-editor-ts` as reference:
- Copied package.json structure (adapted dependencies for primitives library)
- Copied tsconfig pattern (base + app + node configs)
- Copied vite.config.ts with vitest config
- Copied eslint.config.js with no-sync rule
- Copied playwright.config.ts (changed port to 5175 to avoid conflicts)
- Copied .mcp.json exactly as specified

## Decisions Made

1. **Port 5175**: Used port 5175 for Playwright tests to avoid conflicts with:
   - thorg-vscode dev server (5173)
   - thorg-wysiwyg-editor-ts (5174)

2. **Simplified dependencies**: Removed Milkdown and asgard-core-shared dependencies since this is a standalone primitives library.

3. **Test setup simplified**: Removed Milkdown-specific cleanup logic from test setup since this library doesn't use Milkdown.

4. **Button component design**: Created a simple but complete component with:
   - Three variants (primary, secondary, ghost)
   - Disabled state support
   - Custom className pass-through
   - Full accessibility support (button role, disabled attribute)
   - Light/dark mode support via CSS media queries

## Iteration 1 - Addressing Reviewer Feedback

### Fixed Issues

1. **E2E test failure** - Added `exact: true` to button locators in `e2e/button.spec.ts` lines 10-12
   - Problem: `getByRole('button', { name: 'Primary' })` matched both "Primary" and "Primary Disabled"
   - Solution: Added `exact: true` option to all three locators

2. **Missing vite.svg** - Removed the favicon reference from `index.html`
   - The file didn't exist, causing 404 in browser console

3. **CLAUDE.md port clarification** - Fixed the example workflow to show correct port (5173)
   - Added note explaining that Playwright uses 5175 while dev server uses 5173

## Current State

**Complete**: Library skeleton is fully functional
- Build: Working (tsc + vite build)
- Unit tests: 9/9 passing
- E2E tests: 3/3 passing
- Dev server: Starts on localhost:5173

## Files Created

```
libs/ui/thorg-react-primitives/
├── .gitignore
├── .mcp.json
├── CLAUDE.md
├── eslint.config.js
├── index.html
├── package.json
├── playwright.config.ts
├── tsconfig.json
├── tsconfig.app.json
├── tsconfig.node.json
├── vite.config.ts
├── e2e/
│   └── button.spec.ts
└── src/
    ├── App.css
    ├── App.tsx
    ├── index.css
    ├── index.ts
    ├── main.tsx
    ├── components/
    │   └── Button/
    │       ├── Button.css
    │       ├── Button.test.tsx
    │       ├── Button.tsx
    │       └── index.ts
    └── test/
        └── setup.ts
```
