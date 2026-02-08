# Review Notes - thorg-react-primitives

## Files Reviewed

- libs/ui/thorg-react-primitives/package.json
- libs/ui/thorg-react-primitives/CLAUDE.md
- libs/ui/thorg-react-primitives/.mcp.json
- libs/ui/thorg-react-primitives/vite.config.ts
- libs/ui/thorg-react-primitives/playwright.config.ts
- libs/ui/thorg-react-primitives/tsconfig.json
- libs/ui/thorg-react-primitives/tsconfig.app.json
- libs/ui/thorg-react-primitives/tsconfig.node.json
- libs/ui/thorg-react-primitives/eslint.config.js
- libs/ui/thorg-react-primitives/.gitignore
- libs/ui/thorg-react-primitives/index.html
- libs/ui/thorg-react-primitives/src/index.ts
- libs/ui/thorg-react-primitives/src/main.tsx
- libs/ui/thorg-react-primitives/src/App.tsx
- libs/ui/thorg-react-primitives/src/App.css
- libs/ui/thorg-react-primitives/src/index.css
- libs/ui/thorg-react-primitives/src/test/setup.ts
- libs/ui/thorg-react-primitives/src/components/Button/Button.tsx
- libs/ui/thorg-react-primitives/src/components/Button/Button.css
- libs/ui/thorg-react-primitives/src/components/Button/Button.test.tsx
- libs/ui/thorg-react-primitives/src/components/Button/index.ts
- libs/ui/thorg-react-primitives/e2e/button.spec.ts

## Reference Files Compared

- libs/ui/thorg-wysiwyg-editor-ts/package.json
- libs/ui/thorg-wysiwyg-editor-ts/.mcp.json
- libs/ui/thorg-wysiwyg-editor-ts/CLAUDE.md
- libs/ui/thorg-wysiwyg-editor-ts/playwright.config.ts

## Test Commands Executed

1. `npm run build` - SUCCESS
2. `npm run test:unit:run` - SUCCESS (9/9 tests pass)
3. `npm run test:e2e` - FAILED (1/3 tests)

## E2E Test Failure Details

```
Error: strict mode violation: getByRole('button', { name: 'Primary' }) resolved to 2 elements:
    1) <button class="button button--primary">Primary</button>
    2) <button disabled class="button button--primary">Primary Disabled</button>
```

The test at e2e/button.spec.ts:10 needs `exact: true` to match only the "Primary" button, not "Primary Disabled".

## Key Observations

1. Package naming follows convention: `thorg_thorg-react-primitives`
2. Dependencies are minimal - only React 19
3. No dependency on asgard-core-shared (standalone as specified)
4. Port 5175 chosen for Playwright to avoid conflicts
5. ESLint configured with n/no-sync for browser safety
6. Button component is well-structured with proper prop types
7. Tests use BDD GIVEN/WHEN/THEN pattern per CLAUDE.md requirements
