### thorg-server
- `ThorgServerMain.kt` - entry point into the server.

### kotlin-mp claude.md
Look at ${THORG_KOTLIN_MP_ROOT:?}/CLAUDE.md for kotlin-mp claude md

### SerdeConfiguration.kt - Registering Serializable Types

When adding new kotlinx `@Serializable` types (from KMP libraries like `thorgCore`) that appear in API responses, you **MUST** register them in `SerdeConfiguration.kt`:

```kotlin
// In src/main/kotlin/com/thorg/server/config/SerdeConfiguration.kt
@SerdeImport(YourNewType::class)
```

**Why**: Micronaut Serde needs compile-time introspection for kotlinx serializable types. Without `@SerdeImport`, API endpoints returning these types will fail with 500 errors.

### Micronaut Integration Test Naming: Use camelCase
**REQUIRED**: `@MicronautTest` classes MUST use camelCase for test methods.
- DON'T use backticks: