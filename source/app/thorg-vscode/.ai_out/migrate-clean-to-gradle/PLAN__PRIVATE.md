# Private Notes: Migrate Clean to Gradle

## Discovery Notes

### Module Structure Analysis
- `thorg-test-tools-ts` exists and has `src/` and `tsconfig.json` but is NOT in current clean script
- This is a BUG in current clean.sh - it should be added

### .gitignore Analysis
Shows these patterns are generated and should be cleaned:
- `*.d.ts`, `*.d.ts.map` - TypeScript declaration files
- `*.tsbuildinfo` - Build info files
- `dist/` directories
- `out/` directory
- `server/` directory
- `kotlin-libs/` directory

### Existing Pattern in build.gradle.kts
The `removeVsixFiles` task shows the pattern to follow:
```kotlin
tasks.register<Delete>("removeVsixFiles") {
    delete(fileTree(projectDir) { include("*.vsix") })
}
```

### rimraf Usage
Current clean uses `rimraf` npm package. The Gradle `Delete` task does the same thing natively.

### Windows Compatibility
Gradle `Delete` task handles cross-platform file deletion automatically - no special handling needed.

### Testing Checklist
After implementation:
1. Run `./gradlew cleanTs` on Linux
2. Run `./gradlew cleanTs` on Windows
3. Verify `npm run clean` works on both platforms
4. Build and then clean to verify all artifacts are removed
