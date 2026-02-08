# Phase 1: Core Infrastructure

## Objective

Set up Reactor dependencies and basic SSE infrastructure.

## Related Decisions

- [d01-reactor-flux-not-kotlin-flow](../../decisions_why/d01-reactor-flux-not-kotlin-flow.md)

## Tasks

### 1.1 Add Reactor Core Dependency

**gradle/libs.versions.toml:**
```toml
[libraries]
reactor-core = { module = "io.projectreactor:reactor-core" }  # Version managed by Micronaut BOM
```

**kotlin-jvm/thorgServer/build.gradle.kts:**
```kotlin
dependencies {
    implementation(libs.reactor.core)
}
```

> **Note**: Version intentionally omitted - Micronaut Platform BOM manages compatible versions.

### 1.2 Verify Build

```bash
./gradlew thorgServer:compileKotlinJvm
```

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              thorg-server                                    │
│                                                                              │
│  ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────────────┐  │
│  │ RequestIdFilter │───>│  SSE Controller │───>│   Event Service         │  │
│  │ (correlation)   │    │                 │    │   (Sinks.multicast()    │  │
│  └─────────────────┘    │  Flux<Event<T>> │    │   .directBestEffort())  │  │
│                         └────────┬────────┘    └─────────────────────────┘  │
│                                  │                                           │
│                                  ▼                                           │
│                    ┌─────────────────────────┐                              │
│                    │  GlobalExceptionHandler │                              │
│                    │  (pre-stream errors)    │                              │
│                    └─────────────────────────┘                              │
└─────────────────────────────────────────────────────────────────────────────┘
                                   │
                                   ▼
                      ┌────────────────────────┐
                      │  HTTP/1.1 (localhost)  │
                      │  Content-Type:         │
                      │  text/event-stream     │
                      └────────────────────────┘
```

## Acceptance Criteria

- [ ] Reactor Core dependency added and resolves
- [ ] Build passes with new dependency
- [ ] `Flux` and `Sinks` types available in server module
