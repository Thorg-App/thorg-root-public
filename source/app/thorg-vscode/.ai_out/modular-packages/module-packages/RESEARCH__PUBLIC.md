# TypeScript Monorepo Best Practices Research

## Summary

- **npm workspaces is a viable choice** for thorg-vscode's internal library structure, especially when combined with webpack bundling and `--no-dependencies` for vsce packaging
- **TypeScript project references + workspaces** is the recommended pattern - workspaces handle package linking while project references optimize incremental builds
- **pnpm offers advantages** over npm (stricter dependencies, faster installs, phantom dependency prevention) but adds migration complexity
- **Browser-safe enforcement** can be achieved via ESLint's `no-restricted-imports` or `eslint-plugin-import`'s `no-nodejs-modules` rule
- **vsce + workspaces has known issues** but the workaround (bundle everything + `--no-dependencies`) aligns with what thorg-vscode already does via webpack

## Research Questions

1. What are the pros/cons of npm workspaces vs alternatives?
2. What are best practices for package naming in private monorepos?
3. How should dependency versions be synchronized across workspaces?
4. How can browser-safe vs Node.js packages be enforced?
5. How do TypeScript project references interact with npm workspaces?
6. What are common pitfalls (circular deps, symlinks, duplicates)?
7. What are VSCode extension-specific considerations for workspaces?

---

## Findings by Theme

### 1. Package Manager Workspaces Comparison

#### npm Workspaces (v7+)
- **Pros**: Native to npm, no additional tooling, familiar ecosystem, automatic symlink creation
- **Cons**: Less mature than yarn workspaces, some edge cases with symlink resolution, hoisting can cause phantom dependencies, vsce compatibility issues
- **When to use**: Simple monorepos, teams already committed to npm, when external tooling complexity is undesirable

#### pnpm Workspaces
- **Pros**: Fastest installs (hard-linking), strict node_modules prevents phantom dependencies, 70% disk space reduction, workspace:* protocol, better deduplication
- **Cons**: Different mental model, some tools need adaptation, symlink-based structure can confuse some bundlers
- **When to use**: Performance-critical projects, large monorepos, teams wanting stricter dependency management

#### Yarn Workspaces
- **Pros**: Most mature, excellent documentation, wide ecosystem support, Plug'n'Play (PnP) eliminates node_modules
- **Cons**: PnP requires extensive ecosystem compatibility work, two versioning systems (Classic vs Berry)
- **When to use**: Established teams familiar with Yarn, projects needing PnP's zero-install benefits

#### Build Orchestrators (Turborepo, Nx)
- **Purpose**: Layer on top of package manager workspaces for build caching and task orchestration
- **Key feature**: Caching reduces 30-second builds to 0.2 seconds on repeat runs
- **When to add**: When build times become a bottleneck, not essential for thorg-vscode's current scale

### 2. Package Naming Conventions

Best practices for private/internal monorepo packages:

| Practice | Recommendation |
|----------|----------------|
| **Use scopes** | `@thorg/core-shared` rather than `thorg-core-shared` |
| **Register on npmjs.org** | Even for private packages, register the scope to prevent typosquatting |
| **Use descriptive suffixes** | `-shared`, `-core`, `-presentation` communicate purpose |
| **Mark as private** | `"private": true` in package.json prevents accidental publishing |
| **Consider future** | If publishing later, use an org-owned scope like `@thorg` |

**Current design document alignment**: The proposed `@thorg/core-shared` naming follows best practices.

### 3. Dependency Management

#### Workspace Protocol
```json
{
  "dependencies": {
    "@thorg/core-shared": "workspace:*"
  }
}
```
- `workspace:*` - Use whatever version exists in the workspace
- npm supports this natively in v7+; pnpm and Yarn also support it
- Prevents accidentally fetching from registry

#### Version Synchronization Strategies

| Approach | Description | Recommendation |
|----------|-------------|----------------|
| **Root overrides** | Use npm `overrides` in root package.json | Good for transitive deps |
| **Centralize shared deps** | Keep common deps (react, lodash) in root only | Best for thorg-vscode |
| **peerDependencies** | Workspace packages declare peerDeps, root satisfies them | Good for library packages |
| **Syncpack** | CI tool that fails on version mismatches | Add to CI pipeline |
| **check-dependency-version-consistency** | Similar CI check | Alternative to Syncpack |

**Design document note**: The document's recommendation to use `overrides` and `peerDependencies` is sound.

#### Deduplication Commands
```bash
npm dedupe --workspaces --include-workspace-root
npm install --prefer-dedupe
```

### 4. Browser-Safe Enforcement

#### Option 1: ESLint `no-restricted-imports` (Recommended in design doc)

```javascript
// eslint.config.js (flat config)
const nodeBuiltins = [
  'assert', 'buffer', 'child_process', 'cluster', 'crypto', 'dgram', 'dns',
  'domain', 'events', 'fs', 'http', 'https', 'module', 'net', 'os', 'path',
  'punycode', 'querystring', 'readline', 'repl', 'stream', 'string_decoder',
  'timers', 'tls', 'tty', 'url', 'util', 'vm', 'zlib'
];

export default [
  {
    files: ['thorg-core-shared-ts/**/*.ts', 'thorg-presentation/**/*.ts'],
    rules: {
      'no-restricted-imports': ['error', {
        paths: nodeBuiltins,
        patterns: ['node:*']
      }]
    }
  }
];
```

#### Option 2: eslint-plugin-import `no-nodejs-modules`

```javascript
{
  plugins: ['import'],
  rules: {
    'import/no-nodejs-modules': 'error'
  }
}
```

**Caveat**: Has false positives for cross-environment modules like `crypto` (available in browsers via Web Crypto API).

#### Option 3: package.json `exports` Conditional Exports

```json
{
  "exports": {
    ".": {
      "browser": "./dist/browser/index.js",
      "node": "./dist/node/index.js",
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  }
}
```

This doesn't prevent imports but allows different implementations per environment. More relevant if publishing libraries.

### 5. TypeScript Project References + Workspaces

#### How They Complement Each Other
- **Workspaces**: Handle package linking so Node can resolve `@thorg/core-shared`
- **Project References**: Enable incremental TypeScript compilation, type-only dependencies
- **Together**: Best of both worlds - npm understands the graph, TypeScript builds efficiently

#### Configuration Pattern

**Root tsconfig.json** (orchestrates builds):
```json
{
  "files": [],
  "references": [
    { "path": "./thorg-core-shared-ts" },
    { "path": "./thorg-core-ts" },
    { "path": "./thorg-presentation" }
  ]
}
```

**Package tsconfig.json** (each package):
```json
{
  "compilerOptions": {
    "composite": true,
    "rootDir": "src",
    "outDir": "dist"
  },
  "references": [
    { "path": "../thorg-core-shared-ts" }
  ]
}
```

**Build command**:
```bash
tsc --build --verbose  # Builds in correct order automatically
```

#### Key Points
- `composite: true` enables incremental builds
- TypeScript automatically determines build order from references
- Path aliases become unnecessary when workspaces create symlinks
- The design document correctly proposes removing path aliases post-migration

### 6. Common Pitfalls

#### Circular Dependencies
- **Prevention**: TypeScript project references cannot be circular (enforced at compile time)
- **Detection**: Tools like `madge` can detect cycles
- **Architecture**: Layer packages properly (core-shared -> core -> extension)

**Current codebase note**: thorg-vscode already uses `madge` (see package.json script `report-circular-dependency.sh`)

#### Duplicate Dependencies
- **Cause**: Different versions declared in different workspace packages
- **Impact**: Larger bundles, subtle runtime bugs
- **Fix**: Use `npm dedupe`, version synchronization, Syncpack/check-dependency-version-consistency

#### Symlink Issues
- **npm bug**: Sometimes creates incorrect symlink paths (e.g., `../packages/foo` instead of `../../../packages/foo`)
- **Workaround**: Delete `node_modules` and `package-lock.json`, reinstall
- **Alternative**: pnpm's stricter symlink management

#### Hoisting Problems
- **Issue**: npm hoists common dependencies to root, causing phantom dependencies
- **Impact**: Code works locally but fails when published
- **Solutions**:
  - Use pnpm (stricter)
  - Use `--install-strategy=nested` (npm)
  - Declare all dependencies explicitly

### 7. VSCode Extension Specific Considerations

#### vsce + Workspaces: The Problem
```bash
# vsce internally runs this, which fails with workspaces:
npm list --production --depth=99999 --loglevel=error
```

#### The Solution: Bundle + `--no-dependencies`
```json
{
  "scripts": {
    "vscode:prepublish": "webpack --mode production",
    "package": "vsce package --no-dependencies",
    "publish": "vsce publish --no-dependencies"
  }
}
```

**thorg-vscode alignment**: The project already bundles via webpack, so adding `--no-dependencies` to vsce commands should work.

#### Extension Host vs Webview Bundling
- **Extension host** (Node.js): Bundle with webpack, target: 'node'
- **Webview** (Browser): Bundle separately, target: 'web', no Node.js modules

**Current webpack.config.js**: Already has separate configs for `extensionConfig` (node) and `webviewConfig` (web).

#### Webview as Non-Workspace Package
The design document's decision to NOT make webview a workspace package is correct:
- Webview is not a reusable library
- Its output is a single bundle, not an npm package
- It consumes workspace packages but is not consumed

---

## Approaches Comparison Table

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **npm workspaces** | Native npm monorepo support | No new tools, familiar, good webpack compatibility | Hoisting issues, vsce quirks, less strict | Low | thorg-vscode current state |
| **npm workspaces + Turborepo** | Add build caching layer | 10-100x faster repeat builds, task graph | Additional config, overkill for small projects | Medium | Large monorepos with slow builds |
| **pnpm workspaces** | Alternative package manager | Strict deps, fastest, disk-efficient | Migration effort, different mental model, some tool incompatibilities | Medium | Teams wanting stricter guarantees |
| **yarn workspaces + PnP** | Yarn with Plug'n'Play | Zero-install, fastest cold starts | Significant ecosystem compatibility work | High | Teams committed to Yarn ecosystem |
| **Nx** | Full monorepo framework | Code generators, affected analysis, plugins | Heavy abstraction, learning curve | High | Enterprise-scale monorepos |

### Recommendation for thorg-vscode

**npm workspaces** is the right choice because:
1. Already using npm - no migration needed
2. Bundle everything via webpack - avoids hoisting issues
3. `--no-dependencies` flag solves vsce compatibility
4. Project is medium-sized - no need for Turborepo/Nx complexity
5. TypeScript project references already in place

---

## Best Practices Checklist

### Essential (Do These)
- [ ] Add `"private": true` to all workspace package.json files
- [ ] Use `@thorg/` scope for all packages
- [ ] Keep `workspace:*` for internal dependencies
- [ ] Enable `composite: true` in all package tsconfigs
- [ ] Use `tsc --build` for compilation
- [ ] Configure ESLint `no-restricted-imports` for browser-safe packages
- [ ] Add `--no-dependencies` to vsce package/publish commands
- [ ] Keep shared devDependencies in root package.json
- [ ] Run `npm dedupe` periodically or in CI

### Recommended (Strong Value)
- [ ] Add `check-dependency-version-consistency` or Syncpack to CI
- [ ] Use `exports` field in package.json for explicit entry points
- [ ] Configure npm `overrides` for transitive dependency control
- [ ] Remove tsconfig path aliases after migration (use symlink resolution)
- [ ] Document the dependency graph in a diagram

### Nice to Have (Future Improvements)
- [ ] Consider pnpm migration if phantom dependency issues arise
- [ ] Evaluate Turborepo if build times exceed acceptable thresholds
- [ ] Add workspace-level scripts for common operations

---

## Sources

### Package Manager Comparisons
- [NPM vs Yarn vs PNPM: Which Package Manager in 2026](https://nareshit.com/blogs/npm-vs-yarn-vs-pnpm-package-manager-2026)
- [Top 5 Monorepo Tools for 2025 | Aviator](https://www.aviator.co/blog/monorepo-tools/)
- [Monorepo Tools: A Comprehensive Comparison | Graphite](https://graphite.com/guides/monorepo-tools-a-comprehensive-comparison)
- [pnpm Workspaces Documentation](https://pnpm.io/workspaces)

### TypeScript Monorepo Setup
- [TypeScript Project References Documentation](https://www.typescriptlang.org/docs/handbook/project-references.html)
- [Setting up a monorepo using npm workspaces and TypeScript Project References](https://medium.com/@cecylia.borek/setting-up-a-monorepo-using-npm-workspaces-and-typescript-project-references-307841e0ba4a)
- [Managing TypeScript Packages in Monorepos | Nx Blog](https://nx.dev/blog/managing-ts-packages-in-monorepos)
- [Typescript Monorepo with NPM workspaces | Dmitry Kudryavtsev](https://yieldcode.blog/post/npm-workspaces/)
- [npm-ts-workspaces-example | GitHub](https://github.com/Quramy/npm-ts-workspaces-example)

### VSCode Extension Packaging
- [Bundling Extensions | VS Code Extension API](https://code.visualstudio.com/api/working-with-extensions/bundling-extension)
- [Packaging a VS Code Extension Using pnpm and VSCE | Open Science Labs](https://opensciencelabs.org/blog/packaging-a-vs-code-extension-using-pnpm-and-vsce/)
- [vsce package is broken with npm workspaces | GitHub Issue #929](https://github.com/microsoft/vscode-vsce/issues/929)
- [Support npm workspaces | GitHub Issue #580](https://github.com/microsoft/vscode-vsce/issues/580)

### ESLint and Browser Enforcement
- [ESLint no-restricted-imports Rule](https://eslint.org/docs/latest/rules/no-restricted-imports)
- [typescript-eslint no-restricted-imports](https://typescript-eslint.io/rules/no-restricted-imports/)
- [eslint-plugin-import no-nodejs-modules](https://github.com/import-js/eslint-plugin-import/blob/main/docs/rules/no-nodejs-modules.md)

### Dependency Management
- [Consistent dependencies across your monorepo with Syncpack](https://www.leopradel.com/blog/consistent-monorepo-dependencies-syncpack)
- [npm dedupe Documentation](https://docs.npmjs.com/cli/v7/commands/npm-dedupe/)
- [Package.json exports field Guide](https://hirok.io/posts/package-json-exports)
- [Node.js Packages Documentation](https://nodejs.org/api/packages.html)

### Pitfalls and Troubleshooting
- [Inside the pain of monorepos and hoisting](https://www.jonathancreamer.com/inside-the-pain-of-monorepos-and-hoisting/)
- [npm workspaces symlink issues | GitHub Issue #4921](https://github.com/npm/cli/issues/4921)
- [pnpm Symlinked node_modules structure](https://pnpm.io/symlinked-node-modules-structure)

---

## Open Questions

1. **KotlinJS package regeneration**: The kotlin-libs packages are generated by Gradle. How should the package.json name change from `ThorgKotlinMP-thorgCoreShared` to `@thorg/kotlin-core-shared` be handled in the Kotlin build scripts?

2. **Gradual migration testing**: Should there be an intermediate step where both path aliases AND workspace resolution work simultaneously?

3. **IDE performance**: Will adding 6+ workspaces impact VSCode's TypeScript language server performance?

4. **Test isolation**: Currently tests run from root. With workspaces, should each package have its own independent test run, or continue using root-level orchestration?

5. **Storybook compatibility**: Storybook is configured at root level. How does it interact with workspace packages?

---

## Recommendation for thorg-vscode

### Proceed with npm Workspaces

The design document's approach is well-aligned with industry best practices. Key points:

1. **npm workspaces is appropriate** - The project already uses npm, bundles with webpack, and is medium-sized. No need for pnpm or build orchestrators.

2. **Migration phases are sound** - The gradual approach (add package.json -> enable workspaces -> update imports -> add dependencies) minimizes risk.

3. **Browser-safe enforcement** - The ESLint `no-restricted-imports` configuration is the right choice. Consider also adding `eslint-plugin-import` for additional import validation.

4. **VSCode extension compatibility** - Add `--no-dependencies` to vsce commands. Since webpack already bundles everything, this is straightforward.

5. **KotlinJS integration** - Including kotlin-libs as workspaces is a good decision. Update the Gradle-generated package.json to use scoped names.

### Minor Suggestions

1. **Add `exports` field** to each package's package.json for explicit entry points:
   ```json
   {
     "exports": {
       ".": {
         "types": "./dist/index.d.ts",
         "default": "./dist/index.js"
       }
     }
   }
   ```

2. **Add CI checks**:
   - `check-dependency-version-consistency` or Syncpack
   - Validate no Node.js imports in browser-safe packages

3. **Consider updating vsce command** in build scripts:
   ```bash
   vsce package --no-dependencies
   ```

4. **Document the dependency hierarchy** with a diagram in the codebase (the design doc already has this - consider moving it to the main docs).
