### Serialization of Request & Reply Data Classes

Two approaches depending on where the class is defined:

1. **Server-local classes** → annotate with `@Serdeable`
2. **Deep-library classes** (thorgCore, asgard, etc.) → use `@Serializable` (kotlinx) on the class, then register via `@SerdeImport` in `SerdeConfiguration`

The `@SerdeImport` pattern allows API request/response objects to live deep in the library stack without any Micronaut dependency. The server module bridges them into Micronaut Serde at compile time.

- `SerdeConfiguration` location: `serverInterface/config/SerdeConfiguration.kt`
- Add one `@SerdeImport(YourClass::class)` annotation per deep-library class