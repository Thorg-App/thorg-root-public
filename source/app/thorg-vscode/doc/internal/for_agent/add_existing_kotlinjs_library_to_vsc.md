---
anchored: @AnchorPoint("anchor_point.tc1VgCww2BqchJx3OQFoJkgh")
---

# Guide: Adding Existing KotlinJS Library to VSCode Extension

**Audience:** This guide is intended for AI agents and developers adding a KotlinJS library (that has already been created) to the thorg-vscode extension.

**Prerequisites:**
- The Kotlin Multiplatform library has been created using [create_new_kotlin_library](thorg://notes/z0ffyhcv5t308d1xdrk1fis)
- The library has JavaScript target support configured (via `buildlogic.kotlin-multiplatform-with-js` plugin)
- The library has been built successfully and produces JS artifacts in `${THORG_KOTLIN_MP_ROOT}/build/js/packages/ThorgKotlinMP-<libraryName>/`

---

## Table of Contents

1. [Overview](#overview)
2. [Step-by-Step Integration](#step-by-step-integration)
3. [Verification & Testing](#verification--testing)
4. [Troubleshooting](#troubleshooting)
5. [Architecture Notes](#architecture-notes)

---

## Overview

### What This Guide Covers

This guide focuses on **VSCode-side integration** of an existing KotlinJS library. It does NOT cover:
- Creating the Kotlin library (use [create_new_kotlin_library](thorg://notes/z0ffyhcv5t308d1xdrk1fis))
- Configuring JavaScript target in Kotlin (that should already be done)

### Integration Approach

KotlinJS build artifacts are treated as **pre-compiled dependencies**:
1. Build artifacts are copied from Kotlin build output to `thorg-vscode/kotlin-libs/`
2. TypeScript and Webpack are configured to recognize the library
3. The library can be imported and used in TypeScript code

This approach follows the same pattern as `copy_thorg_server_to_vsc.sh`.

### Directory Structure

```
thorg-vscode/
├── kotlin-libs/                           # Generated, gitignored
│   ├── asgardCoreShared/                 # Example: first library
│   │   ├── package.json
│   │   └── kotlin/
│   │       ├── ThorgKotlinMP-asgardCoreShared.js
│   │       ├── ThorgKotlinMP-asgardCoreShared.d.ts
│   │       ├── ThorgKotlinMP-asgardCoreShared.js.map
│   │       └── [dependencies].js
│   └── <yourLibraryName>/                # Your new library
│       ├── package.json
│       └── kotlin/
│           ├── ThorgKotlinMP-<yourLibraryName>.js
│           ├── ThorgKotlinMP-<yourLibraryName>.d.ts
│           └── ...
├── copy_kotlin_js_libs_to_vsc.sh         # Copy script to modify
├── tsconfig.json                          # TypeScript config to modify
├── webpack.config.js                      # Webpack config to modify
└── package.json                           # Build scripts (no change needed)
```

---

## Step-by-Step Integration

### Step 1: Update Copy Script

**File:** `/usr/local/workplace/thorg-root/source/app/thorg-vscode/copy_kotlin_js_libs_to_vsc.sh`

**Location:** Find the `main()` function at `@AnchorPoint("anchor_point.2ffo0uhfpjad7APjQQivEFNl")`

**Action:** Add a call to `_copy_compile_if_needed` for your library.

**Example:**

If you're adding a library named `thorgCoreShared`, the `main()` function should look like:

```bash
# @AnchorPoint("anchor_point.2ffo0uhfpjad7APjQQivEFNl")
main() {
  _copy_compile_if_needed "asgardCoreShared"
  _copy_compile_if_needed "thorgCoreShared"  # <-- Add this line

  echo.green "🏁🏁🏁🏁"
  echo.green "🏁 ✅ Finished copying KotlinJS to VSC [./kotlin-libs] successfully."
  return 0
}
```

**Important:**
- Use the **exact library name** as it appears in Kotlin MP (the part after `ThorgKotlinMP-`)
- The script automatically compiles Kotlin JS before copying (no need to manually build)
- The copy script will:
  - Compile KotlinJS via Gradle
  - Copy from `${THORG_KOTLIN_MP_ROOT}/build/js/packages/ThorgKotlinMP-<libraryName>/`
  - Copy to `./kotlin-libs/<libraryName>/`
  - Include `package.json` and entire `kotlin/` directory

---

### Step 2: Update TypeScript Configuration

**File:** `/usr/local/workplace/thorg-root/source/app/thorg-vscode/tsconfig.json`

**Location:** `compilerOptions.paths` object

**Action:** Add a path mapping for your library.

**Example:**

```json
{
  "compilerOptions": {
    "paths": {
      "thorg-core-ts": ["thorg-core-ts/dist/index"],
      "thorg-core-shared-ts": ["thorg-core-shared-ts/dist/index"],
      "thorg-presentation": ["thorg-presentation/dist/index"],
      "thorg-vscode-shared-ts": ["thorg-vscode-shared-ts/dist/index"],
      "ThorgKotlinMP-asgardCoreShared": ["kotlin-libs/asgardCoreShared/kotlin/ThorgKotlinMP-asgardCoreShared"],
      "ThorgKotlinMP-thorgCoreShared": ["kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared"]
    }
  }
}
```

**Pattern:**
- **Key:** `"ThorgKotlinMP-<libraryName>"`
- **Value:** `["kotlin-libs/<libraryName>/kotlin/ThorgKotlinMP-<libraryName>"]`

**Why:**
- Allows TypeScript to find the library's `.d.ts` type definitions
- Enables IDE autocomplete and type checking
- Must point to the actual `.js` file location (without extension)

---

### Step 3: Update Webpack Configuration

**File:** `/usr/local/workplace/thorg-root/source/app/thorg-vscode/webpack.config.js`

**Location:** `extensionConfig.resolve.alias` object (for extension code) and `webviewConfig.resolve.alias` (for webview code)

**Action:** Add an alias for your library in **BOTH** configs if needed.

**Example for Extension Config:**

```javascript
const extensionConfig = {
  // ... existing config ...
  resolve: {
    extensions: ['.ts', '.js', '.tsx', '.jsx'],
    alias: {
      'thorg-core-ts': path.resolve(__dirname, 'thorg-core-ts/dist'),
      'thorg-core-shared-ts': path.resolve(__dirname, 'thorg-core-shared-ts/dist'),
      'thorg-vscode-shared-ts': path.resolve(__dirname, 'thorg-vscode-shared-ts/dist'),
      'thorg-presentation': path.resolve(__dirname, 'thorg-presentation/dist'),
      'ThorgKotlinMP-asgardCoreShared': path.resolve(__dirname, 'kotlin-libs/asgardCoreShared'),
      'ThorgKotlinMP-thorgCoreShared': path.resolve(__dirname, 'kotlin-libs/thorgCoreShared'),
    },
  },
  // ... rest of config ...
};
```

**Example for Webview Config:**

```javascript
const webviewConfig = {
  // ... existing config ...
  resolve: {
    extensions: ['.ts', '.tsx', '.js', '.jsx'],
    alias: {
      'thorg-core-ts': path.resolve(__dirname, 'thorg-core-ts/dist'),
      'thorg-core-shared-ts': path.resolve(__dirname, 'thorg-core-shared-ts/dist'),
      'thorg-vscode-shared-ts': path.resolve(__dirname, 'thorg-vscode-shared-ts/dist'),
      'thorg-presentation': path.resolve(__dirname, 'thorg-presentation/dist'),
      'ThorgKotlinMP-asgardCoreShared': path.resolve(__dirname, 'kotlin-libs/asgardCoreShared'),
      'ThorgKotlinMP-thorgCoreShared': path.resolve(__dirname, 'kotlin-libs/thorgCoreShared'),
      // ... other aliases ...
    },
  },
  // ... rest of config ...
};
```

**Pattern:**
- **Key:** `'ThorgKotlinMP-<libraryName>'`
- **Value:** `path.resolve(__dirname, 'kotlin-libs/<libraryName>')`

**Important:**
- Points to the **directory** containing `package.json`, NOT the `.js` file directly
- Webpack uses the `main` field in `package.json` to resolve to the actual `.js` file
- This follows standard Node.js module resolution
- Add to **both** `extensionConfig` and `webviewConfig` if your library is used in both contexts

---

### Step 4: Use the Library in TypeScript

**Import Pattern:**

```typescript
import { com } from 'ThorgKotlinMP-asgardCoreShared';

// Use functions from the library
const message = com.asgard.core.shared.getValidationMessage();
```

**Namespace Structure:**

KotlinJS exports use **dotted namespace notation**. For example, if your Kotlin code is:

```kotlin
package com.thorg.core.shared

@JsExport
fun someFunction(): String {
    return "Hello from Kotlin"
}
```

Then in TypeScript:

```typescript
import { com } from 'ThorgKotlinMP-thorgCoreShared';

const result = com.thorg.core.shared.someFunction();
```

**Type Safety:**

Auto-generated `.d.ts` files provide full type safety:
- IDE autocomplete works
- Type checking during compilation
- No need for `@ts-ignore` or type assertions

**Handling Naming Conflicts:**

If the namespace conflicts with other imports, use aliasing:

```typescript
import { com as kotlinCom } from 'ThorgKotlinMP-thorgCoreShared';

const result = kotlinCom.thorg.core.shared.someFunction();
```

---

## Verification & Testing

### Step 1: Build the Extension

```bash
cd /usr/local/workplace/thorg-root/source/app/thorg-vscode
npm run build
```

**Expected Output:**
- ✅ Copy script runs and copies artifacts to `kotlin-libs/<yourLibraryName>/`
- ✅ TypeScript compilation succeeds with no errors
- ✅ Webpack bundling succeeds
- ✅ `dist/extension.js` is created

**If Build Fails:**
- Check [Troubleshooting](#troubleshooting) section below

### Step 2: Verify Copied Artifacts

```bash
ls -la kotlin-libs/<yourLibraryName>/
# Should see: package.json, kotlin/

ls -la kotlin-libs/<yourLibraryName>/kotlin/
# Should see:
#   - ThorgKotlinMP-<yourLibraryName>.js
#   - ThorgKotlinMP-<yourLibraryName>.d.ts
#   - ThorgKotlinMP-<yourLibraryName>.js.map
#   - [Kotlin stdlib and other dependencies].js
```

### Step 3: Check Bundle Size

```bash
ls -lh dist/extension.js
```

**Typical Size Impact:**
- First KotlinJS library: +20-30KB (includes Kotlin stdlib)
- Additional libraries: +5-15KB each (stdlib already included)

### Step 4: Run Extension in Development Mode

```bash
./run.sh
```

**Expected:**
- VSCode launches with extension loaded
- No errors in "Extension Host" output
- Extension activates successfully

### Step 5: Test Your Integration

Create a simple test in your code to verify the library works:

```typescript
import { com } from 'ThorgKotlinMP-<yourLibraryName>';

// In some command or activation function
try {
  const result = com.your.package.yourFunction();
  console.log('KotlinJS integration working:', result);
} catch (error) {
  console.error('KotlinJS integration failed:', error);
}
```

### Step 6: Run Tests

```bash
npm run test
```

**Expected:**
- All existing tests pass (no regressions)
- Your new tests (if added) pass

---

## Troubleshooting

### Problem: "Module not found: ThorgKotlinMP-<libraryName>"

**Cause:** Kotlin artifacts not built or copy failed.

**Solutions:**

1. **Verify environment variable:**
   ```bash
   echo $THORG_KOTLIN_MP_ROOT
   # Should print: /usr/local/workplace/thorg-root/source/libraries/kotlin-mp
   ```

2. **Build Kotlin library manually:**
   ```bash
   cd ${THORG_KOTLIN_MP_ROOT}
   ./gradlew <yourLibraryName>:build
   ```

3. **Verify build output exists:**
   ```bash
   ls -la ${THORG_KOTLIN_MP_ROOT}/build/js/packages/ThorgKotlinMP-<yourLibraryName>/
   # Should see: package.json, kotlin/, node_modules/
   ```

4. **Run copy script manually:**
   ```bash
   cd /usr/local/workplace/thorg-root/source/app/thorg-vscode
   ./copy_kotlin_js_libs_to_vsc.sh
   ```

5. **Check for errors in copy output**

---

### Problem: TypeScript Cannot Find Type Definitions

**Symptoms:**
- IDE shows errors like `Cannot find module 'ThorgKotlinMP-<libraryName>'`
- No autocomplete for Kotlin functions

**Cause:** `tsconfig.json` path mapping incorrect or `.d.ts` file missing.

**Solutions:**

1. **Verify path in tsconfig.json:**
   ```json
   "ThorgKotlinMP-<libraryName>": ["kotlin-libs/<libraryName>/kotlin/ThorgKotlinMP-<libraryName>"]
   ```
   - Path must point to `.js` file location (without extension)
   - `.d.ts` file must be in same directory

2. **Verify `.d.ts` file exists:**
   ```bash
   ls -la kotlin-libs/<libraryName>/kotlin/ThorgKotlinMP-<libraryName>.d.ts
   ```

3. **Restart TypeScript server in IDE:**
   - VSCode: Cmd+Shift+P → "TypeScript: Restart TS Server"

---

### Problem: Runtime Error "Cannot find module" or Undefined Exports

**Symptoms:**
- Build succeeds but extension crashes at runtime
- Error: `Cannot find module './some-kotlin-dependency.js'`

**Cause:** Webpack alias pointing to wrong location or dependencies not copied.

**Solutions:**

1. **Verify webpack alias points to directory:**
   ```javascript
   'ThorgKotlinMP-<libraryName>': path.resolve(__dirname, 'kotlin-libs/<libraryName>')
   // NOT: 'kotlin-libs/<libraryName>/kotlin/ThorgKotlinMP-<libraryName>.js'
   ```

2. **Verify package.json was copied:**
   ```bash
   cat kotlin-libs/<libraryName>/package.json
   # Should have "main": "kotlin/ThorgKotlinMP-<libraryName>.js"
   ```

3. **Verify all dependency `.js` files copied:**
   ```bash
   ls kotlin-libs/<libraryName>/kotlin/
   # Should see: kotlin-kotlin-stdlib.js, asgardIncludedBuild-*.js, etc.
   ```

4. **Clean and rebuild:**
   ```bash
   npm run clean
   npm run build
   ```

---

### Problem: Copy Script Fails After `./gradlew clean`

**Symptom:**
```
[kotlin-libs/asgardCoreShared] is not available after compile.
```

**Cause:** Gradle clean removed build artifacts, and build didn't recreate them.

**Solution:**

The copy script automatically compiles KotlinJS, but if you see this error:

1. **Build Kotlin manually first:**
   ```bash
   cd ${THORG_KOTLIN_MP_ROOT}
   ./gradlew build
   ```

2. **Then rebuild VSCode extension:**
   ```bash
   cd /usr/local/workplace/thorg-root/source/app/thorg-vscode
   npm run build
   ```

---

### Problem: Library Added but Not Used in Both Extension and Webview

**Question:** Do I need to add the library to both webpack configs?

**Answer:**

- **Extension code** (`src/` directory): Add to `extensionConfig.resolve.alias`
- **Webview code** (`webview/` directory): Add to `webviewConfig.resolve.alias`

Only add where needed:
- If library is only used in extension code → Only add to `extensionConfig`
- If library is only used in webview → Only add to `webviewConfig`
- If library is used in both → Add to both configs

---

## Architecture Notes

### Why Treat KotlinJS as Pre-Built Dependency?

**Benefits:**
1. **Separation of Concerns:** Kotlin build (Gradle) separate from TypeScript build (npm)
2. **Build Performance:** Avoid triggering slow Gradle builds from npm
3. **Consistency:** Matches existing pattern (`copy_thorg_server_to_vsc.sh`)
4. **Developer Experience:** Clear separation between Kotlin and TypeScript build steps

**Alternatives Considered (and Rejected):**
- ❌ npm post-install hook calling Gradle (too slow, complex)
- ❌ Git submodule (doesn't solve build orchestration)
- ❌ Symlink to build output (breaks on Windows, fragile to `./gradlew clean`)

---

### Module Format: UMD (Universal Module Definition)

KotlinJS generates UMD format JavaScript:
- ✅ Works in Node.js (VSCode extension) via CommonJS `require()`
- ✅ Works in browser (webview) via AMD or global variables
- ✅ Dependencies resolved via relative paths (`./` prefix)
- ✅ Webpack bundles all dependencies automatically

---

### Why Copy Entire `kotlin/` Directory?

**What Gets Copied:**
- ✅ `ThorgKotlinMP-<libraryName>.js` - Main module
- ✅ `ThorgKotlinMP-<libraryName>.d.ts` - TypeScript definitions
- ✅ `ThorgKotlinMP-<libraryName>.js.map` - Source maps for debugging
- ✅ `kotlin-kotlin-stdlib.js` - Kotlin standard library
- ✅ Other dependency `.js` files

**What Does NOT Get Copied:**
- ❌ `node_modules/` - Build-time dependencies only (webpack, typescript)

**Why:**
1. Main module uses relative `require()` for dependencies
2. Source maps enable debugging with original Kotlin source
3. Type definitions provide full TypeScript support
4. Simpler than selective file copying

---

### Webpack Alias Strategy

**Configuration:**
```javascript
'ThorgKotlinMP-<libraryName>': path.resolve(__dirname, 'kotlin-libs/<libraryName>')
```

**Why Point to Directory, Not File:**
1. Lets webpack/Node.js use `package.json` `main` field
2. If Kotlin changes output structure, only `package.json` needs update
3. TypeScript can find `.d.ts` alongside `.js`
4. Follows standard Node.js module resolution

---

### Git Ignore Strategy

**Configuration:**
```gitignore
# Kotlin/JS build artifacts (copied from Kotlin Multiplatform build)
/kotlin-libs/
```

**Why Ignore:**
1. Build artifacts are generated files, not source code
2. Keeps repository size small
3. Matches pattern for server JAR (`/server/**`)
4. CI/CD generates these during build step

---

## Summary Checklist

When adding a new KotlinJS library to VSCode:

- [ ] **Step 1:** Add `_copy_compile_if_needed "<libraryName>"` to `copy_kotlin_js_libs_to_vsc.sh`
- [ ] **Step 2:** Add path mapping to `tsconfig.json`
- [ ] **Step 3:** Add webpack alias to `webpack.config.js` (both configs if needed)
- [ ] **Step 4:** Build and verify: `npm run build`
- [ ] **Step 5:** Check artifacts copied to `kotlin-libs/<libraryName>/`
- [ ] **Step 6:** Test extension works: `./run.sh`
- [ ] **Step 7:** Run tests: `npm run test`

---

## Reference

### First Integration Example

The first KotlinJS library (`asgardCoreShared`) was integrated in commits:
- Main integration: `28c5b54b6` - "Integrate Kotlin/JS (asgardCoreShared) into VSCode extension"
- Full range: `bde702a80` to `17c8ba979`

**Key Files Modified:**
- `copy_kotlin_js_libs_to_vsc.sh` - Created
- `.gitignore` - Added `/kotlin-libs/`
- `package.json` - Updated `compile` script (no change needed for new libraries)
- `tsconfig.json` - Added path mapping
- `webpack.config.js` - Added alias
- `src/vscode/sandbox/SandboxCommandGo.ts` - Used the library

### Related Documentation

- [Kotlin Library Creation Guide](thorg://notes/z0ffyhcv5t308d1xdrk1fis)
- [Compile JS Only Task](thorg://notes/y94wjaduii2w5a3h25pr19v)
- [Git Worktree Usage in thorg-vscode](thorg://notes/t77tyy6s3y74h90l2c4p55n)
- [Always Check Errors on Process Spawns](thorg://notes/pfim70830uay7ahqwu55s8d)

---

**End of Guide**
