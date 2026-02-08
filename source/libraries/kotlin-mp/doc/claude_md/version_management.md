All library versions are managed through **Gradle Version Catalog** in `gradle/libs.versions.toml`.

### Single Source of Truth

**Never hardcode versions** in build files. Always reference the version catalog:

```kotlin
// ✅ DO: Use version catalog
dependencies {
    implementation(libs.kotlin.coroutine.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.jackson.databind)
}

// ❌ DON'T: Hardcode versions
dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
}
```

### Adding New Dependencies

1. **Add version to catalog** (`gradle/libs.versions.toml`):
   ```toml
   [versions]
   my-library = "1.2.3"

   [libraries]
   my-library = { module = "com.example:my-library", version.ref = "my-library" }
   ```

2. **Reference in build file**:
   ```kotlin
   dependencies {
       implementation(libs.my.library)
   }
   ```

### Version Catalog Access

- **Regular build files**: Use `libs.*` directly
- **Convention plugins** (`build-logic/*.gradle.kts`): Use `libs.findLibrary()` or `libs.findVersion()`

