# Before/After Comparison: thorgServer/build.gradle.kts

## Changes Made

Replaced string interpolation with idiomatic Gradle Provider API for cross-platform path handling.

### Line 102 - JavaExec task

**Before:**
```kotlin
tasks.named<JavaExec>("run") {
    classpath += files("${layout.buildDirectory.get()}/generated/ksp/main/classes")
}
```

**After:**
```kotlin
tasks.named<JavaExec>("run") {
    classpath += files(layout.buildDirectory.dir("generated/ksp/main/classes"))
}
```

### Lines 107-115 - Test task configuration

**Before:**
```kotlin
tasks.withType<Test>().configureEach {
    // Add KSP-generated test classes to the classpath (required for KSP 2.x)
    classpath += files("${layout.buildDirectory.get()}/generated/ksp/test/classes")
    // Add KSP-generated test resources to the classpath (required for KSP 2.x)
    classpath += files("${layout.buildDirectory.get()}/generated/ksp/test/resources")
    // Add KSP-generated main classes to the classpath (required for KSP 2.x with Micronaut HTTP clients)
    classpath += files("${layout.buildDirectory.get()}/generated/ksp/main/classes")
    // Add KSP-generated main resources to the classpath (required for KSP 2.x - contains bean introspections)
    classpath += files("${layout.buildDirectory.get()}/generated/ksp/main/resources")
    // Ensure main resources are available (contains Micronaut bean definitions)
    classpath += files("${layout.buildDirectory.get()}/resources/main")
}
```

**After:**
```kotlin
tasks.withType<Test>().configureEach {
    // Add KSP-generated test classes to the classpath (required for KSP 2.x)
    classpath += files(layout.buildDirectory.dir("generated/ksp/test/classes"))
    // Add KSP-generated test resources to the classpath (required for KSP 2.x)
    classpath += files(layout.buildDirectory.dir("generated/ksp/test/resources"))
    // Add KSP-generated main classes to the classpath (required for KSP 2.x with Micronaut HTTP clients)
    classpath += files(layout.buildDirectory.dir("generated/ksp/main/classes"))
    // Add KSP-generated main resources to the classpath (required for KSP 2.x - contains bean introspections)
    classpath += files(layout.buildDirectory.dir("generated/ksp/main/resources"))
    // Ensure main resources are available (contains Micronaut bean definitions)
    classpath += files(layout.buildDirectory.dir("resources/main"))
}
```

### Lines 120-121 - Jar task configuration

**Before:**
```kotlin
tasks.withType<Jar>().configureEach {
    from(files("${layout.buildDirectory.get()}/generated/ksp/main/classes"))
    from(files("${layout.buildDirectory.get()}/generated/ksp/main/resources"))
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}
```

**After:**
```kotlin
tasks.withType<Jar>().configureEach {
    from(files(layout.buildDirectory.dir("generated/ksp/main/classes")))
    from(files(layout.buildDirectory.dir("generated/ksp/main/resources")))
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}
```

## Why This Change?

### Technical Explanation

**Old Pattern: String Interpolation**
- `"${layout.buildDirectory.get()}/path"`
- Calls `.get()` which evaluates the Provider eagerly
- Concatenates with `/` as a string
- Passes complete path string to `files()`
- Not idiomatic Gradle Kotlin DSL

**New Pattern: Provider API**
- `layout.buildDirectory.dir("path")`
- Returns `Provider<Directory>` (lazy evaluation)
- Uses Gradle's type-safe navigation
- `files()` unwraps the Provider automatically
- Idiomatic Gradle Kotlin DSL

### Benefits

1. **Cross-Platform:** Gradle handles path separators automatically
2. **Type-Safe:** Using `DirectoryProperty` instead of String
3. **Lazy Evaluation:** Provider pattern delays evaluation until needed
4. **Idiomatic:** Follows Gradle best practices
5. **Future-Proof:** Better compatibility with Gradle configuration cache

## Verification

Build tested successfully:
```bash
./gradlew :kotlin-jvm:thorgServer:clean \
          :kotlin-jvm:thorgServer:compileKotlin \
          :kotlin-jvm:thorgServer:compileTestKotlin
```

Result: BUILD SUCCESSFUL in 12s
