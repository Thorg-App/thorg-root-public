# Phase 2: Library Infrastructure & Build Integration

**Parent:** [react_flow_move-high-level.md](../../react_flow_move-high-level.md)

**Depends on:** Phase 1 (ThemeProperties must be in `@thorg/core-data-only`)

## Goal

Create `thorg-react-flow` library structure with full build integration.

## Context

We need a new library at `libs/ui/thorg-react-flow/` that will house ReactFlow components. This phase sets up the infrastructure without moving any components yet.

## Sub-tasks

### 2.1 Create Directory Structure

```
libs/ui/
  thorg-react-flow/
    src/
      index.ts                   # Stub exports for now
      components/
        ReactFlowContainer/
        EdgePatterns/
      edge/
      layout/
      poc/
    e2e/
```

### 2.2 Create Configuration Files

**package.json:**
```json
{
  "name": "thorg_thorg-react-flow",
  "private": true,
  "version": "0.0.0",
  "type": "module",
  "exports": {
    ".": {
      "types": "./src/index.ts",
      "import": "./src/index.ts"
    }
  },
  "scripts": {
    "dev": "vite",
    "build": "tsc -b && vite build",
    "lint": "eslint .",
    "test": "vitest run && playwright test",
    "test:unit": "vitest",
    "test:unit:run": "vitest run",
    "test:e2e": "playwright test"
  },
  "dependencies": {
    "@thorg/core-data-only": "file:../../core-shared/thorg-core-data-only-ts",
    "@xyflow/react": "^12.0.0",
    "@dagrejs/dagre": "^1.0.0",
    "react": "^19.2.0",
    "react-dom": "^19.2.0"
  },
  "devDependencies": {
    "@vitejs/plugin-react": "^5.1.1",
    "@playwright/test": "^1.58.0",
    "@testing-library/react": "^16.3.1",
    "happy-dom": "^20.3.4",
    "typescript": "~5.9.3",
    "vite": "^7.2.4",
    "vitest": "^4.0.17"
  }
}
```

**Other config files:**
- `tsconfig.json`, `tsconfig.app.json`, `tsconfig.node.json`
- `vite.config.ts`
- `eslint.config.js`
- `build.gradle.kts` (minimal, idea plugin only)
- `settings.gradle.kts`

### 2.3 Create Stub index.ts

```typescript
// src/index.ts
// Placeholder - components will be added in Phase 3
export {};
```

### 2.4 Update Root build.gradle.kts

```kotlin
// Task to run npm install for thorg-react-flow
val npmInstallReactFlow = tasks.register<Exec>("npmInstallReactFlow") {
    description = "Runs npm install for thorg-react-flow library"
    group = "build"
    commandLine(npmCmd(), "install")
    workingDir = file("libs/ui/thorg-react-flow")
    mustRunAfter(npmInstall)  // After root install (core-data-only available)
}

// Update prepareBuild to include new library
val prepareBuild = tasks.register("prepareBuild") {
    // ... existing deps ...
    dependsOn(npmInstallReactFlow)
}

// Update idea plugin
idea {
    module {
        excludeDirs = setOf(
            // ... existing ...
            file("libs/ui/thorg-react-flow/.ai_out"),
            file("libs/ui/thorg-react-flow/.tmp"),
            file("libs/ui/thorg-react-flow/dist"),
            file("libs/ui/thorg-react-flow/node_modules"),
        )
        sourceDirs = setOf(
            // ... existing ...
            file("libs/ui/thorg-react-flow/src"),
        )
    }
}
```

### 2.5 Verify Dependency Resolution

```bash
cd libs/ui/thorg-react-flow
npm install
```

## Testing

- [ ] `npm install` succeeds for `thorg-react-flow`
- [ ] Library compiles with stub exports: `npm run build`
- [ ] IDEA indexes the new source directory
- [ ] `./compile.sh` still works (build pipeline intact)

## Exit Criteria

- [ ] Directory structure created at `libs/ui/thorg-react-flow/`
- [ ] All config files in place
- [ ] `npm install` and `npm run build` succeed
- [ ] Gradle tasks added and working
- [ ] `./compile.sh` passes

## Files to Create

- `libs/ui/thorg-react-flow/package.json`
- `libs/ui/thorg-react-flow/tsconfig.json`
- `libs/ui/thorg-react-flow/tsconfig.app.json`
- `libs/ui/thorg-react-flow/tsconfig.node.json`
- `libs/ui/thorg-react-flow/vite.config.ts`
- `libs/ui/thorg-react-flow/eslint.config.js`
- `libs/ui/thorg-react-flow/build.gradle.kts`
- `libs/ui/thorg-react-flow/settings.gradle.kts`
- `libs/ui/thorg-react-flow/src/index.ts`

## Files to Modify

- Root `build.gradle.kts`

## Reference

Use existing library configs as templates:
- `libs/ui/wysiwyg-editor/` for vite/React patterns
- `libs/core-shared/thorg-core-data-only-ts/` for tsconfig patterns
