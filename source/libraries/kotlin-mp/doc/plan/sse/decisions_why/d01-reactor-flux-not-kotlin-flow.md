# D01: Use Reactor Flux, NOT Kotlin Flow

## Decision

Use **Reactor Flux** for SSE streaming instead of Kotlin Flow.

## Rationale

Kotlin Flow has documented issues with Micronaut SSE:

| Issue | Problem |
|-------|---------|
| [GitHub #11138](https://github.com/micronaut-projects/micronaut-core/issues/11138) | Connection closes on first emit instead of staying open |
| [GitHub #8768](https://github.com/micronaut-projects/micronaut-core/issues/8768) | SafeFlow serialization errors with Micronaut Serialization |

## Validation

The demo implementation confirmed this: Initial Flow-based code failed, switched to Reactor Flux successfully.

## Implementation

Add Reactor Core dependency:

**gradle/libs.versions.toml:**
```toml
[libraries]
reactor-core = { module = "io.projectreactor:reactor-core" }  # Version managed by Micronaut BOM
```

**thorgServer/build.gradle.kts:**
```kotlin
dependencies {
    implementation(libs.reactor.core)
}
```

> **Note**: Version intentionally omitted - Micronaut Platform BOM manages compatible versions.
