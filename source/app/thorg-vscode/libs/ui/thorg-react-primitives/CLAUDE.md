# thorg-react-primitives

## Layer Classification
**Purple** (React-dependent, NodeJS-free)

## Dependencies
- **Depends on:** React, `@thorg/core-data-only` (for `ThemeProperties`)
- **Depended on by:** `thorg-wysiwyg-editor-ts`, `thorg-presentation`, `thorg-react-flow`
- **MUST NOT depend on:** NodeJS libraries (runs in browser context)

## Project Overview

A React component library providing UI primitives (buttons, icons, etc.) and the centralized theme system for Thorg applications. This is a browser-safe library with no Node.js dependencies in production code.

### Theme Module (`src/theme/`)
Centralized theme variable application. `useApplyThemeVariables(theme)` sets all CSS custom properties (`--thorg-*`) on `:root` from a `ThemeProperties` object. `PreSetThemes.Craft` is the first concrete theme. All components should consume `var(--thorg-*)` CSS variables instead of inline theme styles.

**Key Architecture Note**: This is a focused UI primitives library. Keep it:
- VSCode-agnostic
- Browser-safe (no Node.js APIs)
- Pure presentation components
- Minimal dependencies

## Tech Stack

- **Framework**: React 19 + TypeScript
- **Build**: Vite 7
- **Testing**: Vitest (unit), Playwright (visual/E2E)
- **Linting**: ESLint with TypeScript and React plugins

## Commands

```bash
# Development server with HMR
npm run dev

# Build (type-check + bundle)
npm run build

# Lint
npm run lint

# Run all tests (unit + e2e)
npm run test

# Run unit tests in watch mode
npm run test:unit

# Run unit tests once
npm run test:unit:run

# Run Playwright E2E tests
npm run test:e2e
```

## Visual Development with Playwright MCP

When making visual changes or creating new components:

1. Run the dev server: `npm run dev`
2. Use Playwright MCP to navigate and take screenshots
3. Analyze screenshots to verify visual appearance
4. Save screenshots to `.ai_out/` for documentation

### Example workflow

```
1. Start dev server: npm run dev (runs on http://localhost:5173)
2. browser_navigate to http://localhost:5173
3. browser_screenshot to capture component appearance
4. Verify layout, colors, spacing match expectations
5. Make changes to component CSS/TSX
6. Refresh and screenshot again to compare
```

**Note**: Playwright E2E tests use port 5175 (configured in `playwright.config.ts`) to avoid conflicts with other dev servers. The `npm run dev` command uses the default Vite port 5173.

### Screenshot locations

- Development screenshots: `.ai_out/screenshots/`
- Test failure screenshots: `test-results/` (gitignored)

## Testing Strategy

### Test Structure

Tests are collocated with source files:

```
src/
  |- components/
      |- Button/
          |- Button.tsx
          |- Button.test.tsx  # Unit tests
```

### Unit Tests (Vitest)

Use BDD GIVEN/WHEN/THEN pattern:

```typescript
import { describe, it, expect } from 'vitest';

describe('Button', () => {
  describe('GIVEN a Button component', () => {
    it('WHEN rendered THEN displays children', () => {
      // test implementation
    });
  });
});
```

### Visual/E2E Tests (Playwright)

E2E tests live in `e2e/` directory:

```typescript
import { test, expect } from '@playwright/test';

test.describe('Button', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
  });

  test('GIVEN primary button WHEN viewed THEN has correct styling', async ({ page }) => {
    const button = page.getByRole('button', { name: 'Primary' });
    await expect(button).toBeVisible();
    // Visual assertions
  });
});
```

## Code Organization

### Directory Structure

```
src/
  |- index.ts           # Public API barrel
  |- main.tsx           # Dev entry point
  |- App.tsx            # Dev showcase app
  |- components/        # Component implementations
      |- Button/
          |- Button.tsx
          |- Button.css
          |- Button.test.tsx
          |- index.ts   # Component barrel
      |- StatusPanel/   # Connection/status indicator (extracted as DRY fix)
          |- StatusPanel.tsx
          |- StatusPanel.css
          |- StatusPanel.test.tsx
          |- index.ts
  |- theme/             # Centralized theme system
      |- index.ts                         # Barrel: exports hook + PreSetThemes
      |- useApplyThemeVariables.ts        # Hook: ThemeProperties -> CSS vars on :root
      |- PreSetThemes.ts                  # Static class with preset theme constants (e.g. Craft)
  |- test/
      |- setup.ts       # Vitest setup
e2e/                    # Playwright E2E tests
```

### Component Guidelines

1. **One component per folder** with its own CSS and test files
2. **Export from index.ts** for clean imports
3. **TypeScript interfaces** for all props with JSDoc
4. **CSS BEM-style naming**: `.button`, `.button--primary`, `.button--disabled`
5. **Support both light and dark modes** via `prefers-color-scheme`

### Adding a New Component

1. Create folder: `src/components/ComponentName/`
2. Create files:
   - `ComponentName.tsx` - Component implementation
   - `ComponentName.css` - Styles
   - `ComponentName.test.tsx` - Unit tests
   - `index.ts` - Barrel export
3. Export from `src/index.ts`
4. Add showcase section in `src/App.tsx`
5. Take screenshots to verify visual appearance

## Core Principles

### Be Explicit
- Clear, descriptive prop names
- TypeScript interfaces for all props
- JSDoc comments on public APIs

### KISS (Keep It Simple)
- Minimal component surface area
- No over-engineering
- Simple CSS without preprocessors

### Browser-Safe
- No Node.js APIs in production code
- ESLint rule `n/no-sync` enforces this
- Test code may use Node.js utilities
