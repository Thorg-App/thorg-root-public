### Library Architecture

- **`asgard*` modules**: General-purpose, lower-level libraries (asgardCore, asgardGit, asgardTestTools, etc.)
- **`thorg*` modules**: Application-specific code (thorgCore, thorgSandbox, etc.)
- Modules with JS target (in addition to JVM target) are split into two layers:
    - **`xxxShared` modules**: Libraries with additional Browser & NodeJS target support.
    - **`xxxNodeJS` modules**: Libraries with additional NodeJS support.
    - More info on JS see ${THORG_KOTLIN_MP_ROOT:?}/ai_input/memory/deep/5_js_target_support.md
- **Core constraint**: thorgCore must not include UI or server dependencies

### Module Structure

Each module follows this pattern:

```
moduleName/
├── moduleName.build.gradle.kts  # Named after module
├── src/
│   ├── commonMain/kotlin/       # Platform-independent code (best place for logic code)
│   ├── commonTest/kotlin/       # Platform-independent tests (primarily used in [xxxShared, xxxNodeJS] packages)
│   ├── jvmMain/kotlin/          # JVM-specific code
│   ├── jvmTest/kotlin/          # JVM-specific tests (for non [xxxShared, xxxNodeJS] put tests here).
│   ├── jsMain/kotlin/           # JavaScript-specific code (for JS-enabled modules)
│   └── jsTest/kotlin/           # JavaScript tests (avoid this use [commonTest] instead)
└── gradle.properties           # Module-specific properties
```