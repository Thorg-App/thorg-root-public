# JavaScript Target Validation Guide for asgardCoreShared

This guide explains how to validate that the JavaScript (browser) target is working correctly for `asgardCoreShared`.

## Quick Start

To verify the JS target works in a browser:

```bash
cd $THORG_ROOT/source/libraries/kotlin-mp
./gradlew asgardCoreShared:jsBrowserDevelopmentRun
```

Then open http://localhost:8081 in your web browser.

## What to Expect

### Browser Display
You should see a styled page displaying:
```
✓ CommonMain code is accessible from JS! asgardCoreShared is working.
```

### Browser Console
Open the developer console (F12 in most browsers) and you should see:
```
🚀 Kotlin/JS says: ✓ CommonMain code is accessible from JS! asgardCoreShared is working.
```

### Network Tab
Check the Network tab - you should see:
- `index.html` - 200 OK
- `asgardCoreShared.js` - 200 OK (the compiled Kotlin/JS bundle)

## Compilation Validation

### 1. Compile JVM Target Only
```bash
./gradlew asgardCoreShared:compileKotlinJvm
```
**Expected**: Success - JVM compilation should work as before.

### 2. Compile JS Target Only
```bash
./gradlew asgardCoreShared:compileKotlinJs
```
**Expected**: Success - JS compilation generates bundle at:
```
build/dist/js/productionExecutable/asgardCoreShared.js
```

### 3. Compile All Targets
```bash
./gradlew asgardCoreShared:build
```
**Expected**: Success - Builds JVM and JS targets.

### 4. Root-Level Compile Task
```bash
cd $THORG_ROOT/source/libraries/kotlin-mp
./gradlew compile
```
**Expected**: Success - Compiles all subprojects including asgardCoreShared with JS target.

## Runtime Validation (Browser)

### Start Development Server
```bash
./gradlew asgardCoreShared:jsBrowserDevelopmentRun
```

This command:
1. Compiles Kotlin code to JavaScript
2. Starts webpack dev server on http://localhost:8081
3. Enables live reload (code changes auto-refresh the browser)

### Stop Development Server
Press `Ctrl+C` in the terminal where the server is running.

### Manual Verification Steps

1. **Open browser**: Navigate to http://localhost:8081
2. **Check display**: Page should show success message (not "Loading...")
3. **Open console**: Press F12, check Console tab for log message
4. **Check network**: In Network tab, verify `asgardCoreShared.js` loaded (200 OK)
5. **Verify shared code**: The message comes from `JsValidationHelper.kt` in commonMain

## What This Validates

✅ **Kotlin/JS compilation works**: Code compiles to JavaScript
✅ **Browser target configured**: Webpack generates browser-compatible bundle
✅ **Bundle naming correct**: Generated as `asgardCoreShared.js` (matches module name)
✅ **CommonMain accessible**: JS code can call shared Kotlin code
✅ **DOM APIs work**: Browser `window` and `document` APIs accessible
✅ **Dev server works**: Webpack dev server runs without errors

## Troubleshooting

### Problem: "Loading..." never changes
**Cause**: JavaScript bundle not loading
**Check**:
- Open browser console - look for 404 errors for `.js` file
- Verify `index.html` references `asgardCoreShared.js` (not `app.js`)

### Problem: Build fails with "unresolved reference"
**Cause**: Dependency issue or misconfigured source sets
**Check**:
- Verify `buildlogic.kotlin-multiplatform-with-shared-js` plugin is applied
- Check that dependencies in commonMain are JS-compatible

### Problem: Port 8081 already in use
**Solution**:
- Stop other services using port 8081, or
- Configure different port in `build.gradle.kts` (webpack dev server defaults to 8081)

### Problem: Other libraries fail to build
**Cause**: JS target applied to libraries with JVM-only dependencies
**Solution**: Only `asgardCoreShared` and `thorgCoreShared` should use `buildlogic.kotlin-multiplatform-with-shared-js` plugin. Other libraries use base `buildlogic.kotlin-multiplatform`.

## Production Build

To create a production-optimized bundle:

```bash
./gradlew asgardCoreShared:jsBrowserProductionWebpack
```

Output location:
```
build/dist/js/productionExecutable/
├── asgardCoreShared.js (minified)
└── index.html
```

## Architecture Notes

### Plugin Structure
```
buildlogic.kotlin-multiplatform (base plugin)
    ├── buildlogic.kotlin-multiplatform-with-shared-js (extends base, for Browser + Node.js)
    │       └── Used by: asgardCoreShared, thorgCoreShared
    └── buildlogic.kotlin-multiplatform-with-node-js (extends base, for Node.js only)
            └── Used by: Future Node.js-only libraries
```

**Note**: The old `buildlogic.kotlin-multiplatform-with-js` plugin was renamed to `buildlogic.kotlin-multiplatform-with-shared-js` to clarify it supports both Browser and Node.js targets.

### Why Layered Plugins?
- **Opt-in JS support**: Only libraries explicitly using the with-js plugin get JS target
- **No breaking changes**: Other libraries (asgardCore, thorgCore) continue using base plugin
- **JVM-only dependencies safe**: Libraries with JGit, Lucene, etc. don't attempt JS compilation

### Source Sets
```
asgardCoreShared/src/
├── commonMain/  - Shared code (compiles to all targets)
├── jvmMain/     - JVM-specific code
└── jsMain/      - JavaScript-specific code (browser APIs)
```

## Next Steps

Once validation is successful, you can:

1. **Move shared code**: Migrate code from `asgardCore` to `asgardCoreShared`
2. **Update dependencies**: Make `asgardCore` depend on `asgardCoreShared`
3. **Add more shared libraries**: Create other `*Shared` libraries using same plugin pattern
4. **Write JS tests**: Add tests in `src/jsTest/kotlin/`

## References

- [Kotlin/JS Project Setup](https://kotlinlang.org/docs/js-project-setup.html)
- [Running Kotlin/JS](https://kotlinlang.org/docs/running-kotlin-js.html)
- Reference implementation: `/home/nickolaykondratyev/git_repos/glassthought-sandbox`
