# Private Planning Notes: asgard-core-shared-ts

## Research Summary

### Existing Library Patterns Observed

**package.json pattern:**
```json
{
  "name": "@thorg/<name>",
  "version": "0.0.1",
  "private": true,
  "main": "./dist/index.js",
  "types": "./dist/index.d.ts",
  "exports": {
    ".": {
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  },
  "dependencies": {
    // workspace deps use "*"
  }
}
```

**tsconfig.json pattern:**
```json
{
  "extends": "../tsconfig.base.json",
  "compilerOptions": {
    "composite": true,
    "outDir": "./dist",
    "rootDir": "./src",
    "lib": ["ES2022", "DOM"]  // for browser-safe libs
  },
  "include": ["src/**/*"],
  "exclude": ["node_modules", "dist"],
  "references": [/* deps */]
}
```

### Workspace Configuration Details

- Root uses `workspace:*` protocol (npm 8+ feature)
- Workspaces array in root package.json determines what gets symlinked
- TypeScript project references control build order

### Key Files Examined

1. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/thorg-core-shared-ts/package.json` - Minimal config
2. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/thorg-vscode-shared-ts/package.json` - Has scripts section (optional)
3. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/package.json` - Root with workspaces
4. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/tsconfig.json` - Root with references
5. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/doc/plan_non_symlinked/vsc-modular-packages/vsc-modular-packages-high-level.md` - Design doc

### Naming Convention Decision Factors

The CLAUDE.md states: "asgard must NOT depend on thorg"

This architectural constraint suggests asgard is conceptually a lower-level, independent layer. Using `@asgard/` scope reinforces this:
- Clear separation of concerns
- Prevents accidental coupling
- Self-documenting architecture

However, `@thorg/asgard-core-shared` keeps everything under one umbrella which simplifies tooling.

**My recommendation:** `@asgard/core-shared` - matches the architectural intent.

### Potential Gotchas

1. **Build Order:** Must compile before thorg-core-shared-ts
2. **Test Scripts:** Need to add unittest and integtest scripts to root
3. **CLAUDE.md Generation:** Need to update auto_load files, not CLAUDE.md directly
4. **ESLint:** May need to configure no-restricted-imports for browser safety

### Things NOT in Scope

- Moving existing code from `thorg-core-shared-ts/src/asgard/`
- Adding actual utility code (just placeholder)
- Setting up ESLint browser-safety rules (could be a follow-up)

### Verification Commands

```bash
# After implementation, run these:
npm install
./compile.sh
npm run test

# Verify symlink:
ls -la node_modules/@asgard/

# Verify import works:
# Add temporary import to thorg-core-shared-ts/src/index.ts and compile
```

### Time Estimates

| Phase | Estimated Time |
|-------|----------------|
| Phase 1: Create library | 10 min |
| Phase 2: Root config | 5 min |
| Phase 3: Add dependency | 5 min |
| Phase 4: Build scripts | 5 min |
| Phase 5: Documentation | 5 min |
| Phase 6: Validation | 10 min |
| **Total** | **~40 min** |

This is a low-risk change. The main complexity is ensuring all configuration files are updated consistently.
