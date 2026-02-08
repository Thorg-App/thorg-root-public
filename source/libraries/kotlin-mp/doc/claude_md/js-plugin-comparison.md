# Kotlin Multiplatform JavaScript Plugin Comparison

Quick reference for choosing the right build plugin for your library.

## Plugin Comparison Matrix

| Feature | Base | Shared JS | Node.js Only |
|---------|------|-----------|--------------|
| **Plugin ID** | `buildlogic.kotlin-multiplatform` | `buildlogic.kotlin-multiplatform-with-shared-js` | `buildlogic.kotlin-multiplatform-with-node-js` |
| **JVM Target** | ✅ | ✅ | ✅ |
| **iOS Target** | ✅ (if enabled) | ✅ (if enabled) | ✅ (if enabled) |
| **JS Node.js Target** | ❌ | ✅ (tests + binaries) | ✅ (tests + binaries) |
| **JS Browser Target** | ❌ | ✅ (tests + binaries) | ❌ |
| **TypeScript Definitions** | ❌ | ✅ | ✅ |
| **Webpack Dev Server** | ❌ | ✅ (port 8081) | ❌ |
| **Kotest JS Support** | ❌ | ✅ | ✅ |
| **Build Speed** | Fastest | Slower (browser compilation) | Fast (no browser) |
| **Naming Convention** | `libName` | `libNameShared` | `libNameNodeJs` |

## Decision Tree

```
Does library need JavaScript support?
├─ No → buildlogic.kotlin-multiplatform
└─ Yes
   └─ Does it need to run in browser?
      ├─ Yes → buildlogic.kotlin-multiplatform-with-shared-js
      └─ No
         └─ Does it need Node.js APIs?
            ├─ Yes → buildlogic.kotlin-multiplatform-with-node-js
            └─ No → buildlogic.kotlin-multiplatform
```

## Use Cases by Plugin

### Base Plugin: `buildlogic.kotlin-multiplatform`

**Use for:**
- Libraries with JVM-only dependencies (JGit, Lucene, etc.)
- Pure JVM/iOS libraries with no JavaScript need
- Performance-critical code not suited for JS

**Examples:**
- `asgardCore` (uses JGit)
- `thorgCore` (uses Lucene)
- `asgardTestTools` (JVM testing utilities)

### Shared JS Plugin: `buildlogic.kotlin-multiplatform-with-shared-js`

**Use for:**
- VSCode extension UI/webview code
- Browser-based utilities
- Libraries shared between web and mobile
- Code that needs to run in both Node.js and browser environments

**Examples:**
- `asgardCoreShared` (common utilities for web)
- `thorgCoreShared` (core logic for browser)

**Benefits:**
- Full browser API access
- Webpack dev server for rapid iteration
- TypeScript definitions for web consumption

**Tradeoffs:**
- Slower build times (browser + Node.js compilation)
- Larger output bundles
- Limited to JS-compatible dependencies

### Node.js Only Plugin: `buildlogic.kotlin-multiplatform-with-node-js`

**Use for:**
- VSCode extension backend (runs in Node.js)
- Server-side JavaScript utilities
- CLI tools compiled to JavaScript
- Code using Node.js-specific APIs (fs, child_process, etc.)

**Examples:**
- Future `asgardFileSystemNodeJs` (Node.js file operations)
- Future `thorgCliNodeJs` (CLI tools)

**Benefits:**
- Faster builds than Shared JS (no browser)
- Full Node.js API access
- TypeScript definitions for Node.js consumption
- Lighter output (no webpack)

**Tradeoffs:**
- Cannot run in browser
- Still limited to JS-compatible dependencies

## Common Dependencies Compatibility

| Dependency | Base | Shared JS | Node.js Only |
|------------|------|-----------|--------------|
| `kotlin-stdlib` | ✅ | ✅ | ✅ |
| `kotlinx-coroutines-core` | ✅ | ✅ | ✅ |
| `kotlinx-serialization` | ✅ | ✅ | ✅ |
| `kotlinx-io` | ✅ | ✅ | ✅ |
| JGit | ✅ | ❌ | ❌ |
| Lucene | ✅ | ❌ | ❌ |
| Guava | ✅ (JVM only) | ⚠️ (jvmMain only) | ⚠️ (jvmMain only) |
| Kotest | ✅ | ✅ (with KSP) | ✅ (with KSP) |

**Legend:**
- ✅ Fully supported across all source sets
- ⚠️ Supported in JVM source sets only (jvmMain, jvmTest)
- ❌ Not compatible (JVM-only library)
