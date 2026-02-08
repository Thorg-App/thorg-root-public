---
desc: Guide on JavaScript target support in Kotlin Multiplatform libraries.
---

## JavaScript Target Support

Some libraries support JavaScript compilation in addition to JVM.
There are two types of JavaScript support depending on the runtime environment:

1. **Shared JS (Browser + Node.js)**: Libraries using `*Shared` naming (e.g., `asgardCoreShared`)
    - Plugin: `buildlogic.kotlin-multiplatform-with-shared-js`
    - Targets: JVM + JS (Node.js + Browser)
    - Use for: UI components, browser-based features, libraries consumed by web applications

2. **Node.js Only**: Libraries using `*NodeJs` naming (e.g., `asgardUtilsNodeJs`)
    - Plugin: `buildlogic.kotlin-multiplatform-with-node-js`
    - Targets: JVM + JS (Node.js only)
    - Use for: VSCode extension backend, server utilities, CLI tools

**Quick commands**:

```bash
# Shared JS (Browser) libraries:
./gradlew myLibraryShared:jsTest                    # Run tests in Node.js AND Browser
./gradlew myLibraryShared:jsNodeTest                # Run tests in Node.js only
./gradlew myLibraryShared:jsBrowserTest             # Run tests in Browser only
./gradlew myLibraryShared:jsBrowserDevelopmentRun   # Dev server at :8081

# Node.js only libraries:
./gradlew myLibraryNodeJs:jsTest                    # Run tests in Node.js
./gradlew myLibraryNodeJs:compileProductionExecutableKotlinJs  # Compile for Node.js
```

**See**: `${THORG_KOTLIN_MP_ROOT:?}/doc/javascript-target-guide.md` if need details.