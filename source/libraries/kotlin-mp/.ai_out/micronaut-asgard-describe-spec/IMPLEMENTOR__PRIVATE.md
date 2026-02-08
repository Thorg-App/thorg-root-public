# MicronautAsgardDescribeSpec Implementation - Private Context

## Analysis Summary

### Current State
- Tests using `@MicronautTest` are JUnit5-based and use `@Inject` field injection
- `ThorgKernelDescribeSpec` extends `AsgardDescribeSpec` but creates its own kernel (not Micronaut-wired)
- Micronaut test setup uses:
  - `TestPreMicronautFactory` to create `MicronautTestWorkspace` and `PreMicronautStartupData`
  - These beans are registered as singletons via `@Factory` classes
  - Tests inject beans like `ThorgKernel`, `HttpClient`, `MicronautTestWorkspace`, `AppRuntime`

### Key Insights from Code Review

1. **AsgardDescribeSpec Pattern** (from `AsgardDescribeSpec.kt`):
   - Extends Kotest's `DescribeSpec`
   - Manages test lifecycle via `beforeSpec()` and `afterSpec()`
   - Provides `outFactory` for structured logging
   - Has extensions for log checking, dumping, etc.
   - Config object controls behavior (auto-clear logs, stop on first failure, etc.)

2. **ThorgKernelDescribeSpec Pattern** (from `ThorgKernelDescribeSpec.kt`):
   - Takes config object with kernel factory method
   - Creates kernel in `beforeSpec()` after calling `super.beforeSpec()`
   - Exposes kernel via property: `val kernel: ThorgKernelForTests get() = kernelImpl`
   - Closes kernel in `afterSpec()` before calling `super.afterSpec()`

3. **Micronaut Test Setup** (from `TestPreMicronautFactory.kt`):
   - `TestWorkspaceFactory` creates `MicronautTestWorkspace` (workspace + copied test data)
   - `TestStartupDataFactory` creates `PreMicronautStartupData` (config, startup state)
   - These are `@Singleton` beans that get injected into tests

4. **Micronaut in Production** (from `ThorgServerMain.kt`):
   - Uses `CustomMicronaut.build().mainClass().singletons().start()`
   - Pre-creates instances before context starts
   - Uses `.use { }` for lifecycle management

5. **Current @MicronautTest Tests** (from `DeepHealthCheckControllerIntegTest.kt`):
   - JUnit5 + `@MicronautTest` annotation
   - Field injection: `@Inject lateinit var httpClient: HttpClient`
   - Use `runBlocking {}` for suspend functions
   - Tests can access all Micronaut beans

## Implementation Plan

### 1. Create MicronautAsgardDescribeSpecConfig
Location: `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/test/MicronautAsgardDescribeSpecConfig.kt`

```kotlin
data class MicronautAsgardDescribeSpecConfig(
  val asgardDescribeSpecConfig: AsgardDescribeSpecConfig = AsgardDescribeSpecConfig.FOR_INTEG_TEST,
) {
  companion object {
    val FOR_INTEG_TEST = MicronautAsgardDescribeSpecConfig(
      asgardDescribeSpecConfig = AsgardDescribeSpecConfig.FOR_INTEG_TEST,
    )
  }
}
```

### 2. Create MicronautAsgardDescribeSpec
Location: `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/test/MicronautAsgardDescribeSpec.kt`

Key responsibilities:
- Extend `AsgardDescribeSpec`
- Start Micronaut `ApplicationContext` in `beforeSpec()`
- Get beans from context and expose as properties
- Start `EmbeddedServer` for HTTP testing
- Close everything properly in `afterSpec()`

Properties to expose:
- `val applicationContext: ApplicationContext`
- `val embeddedServer: EmbeddedServer`
- `val httpClient: HttpClient`
- `val thorgKernel: ThorgKernel`
- `val micronautTestWorkspace: MicronautTestWorkspace`
- `val appRuntime: AppRuntime`

Implementation approach:
```kotlin
abstract class MicronautAsgardDescribeSpec(
  body: MicronautAsgardDescribeSpec.() -> Unit = {},
  private val config: MicronautAsgardDescribeSpecConfig = MicronautAsgardDescribeSpecConfig(),
) : AsgardDescribeSpec(
    config = config.asgardDescribeSpecConfig,
  ) {

  private lateinit var applicationContextImpl: ApplicationContext
  private lateinit var embeddedServerImpl: EmbeddedServer
  private lateinit var httpClientImpl: HttpClient
  private lateinit var thorgKernelImpl: ThorgKernel
  private lateinit var micronautTestWorkspaceImpl: MicronautTestWorkspace
  private lateinit var appRuntimeImpl: AppRuntime

  // Public accessors
  val applicationContext: ApplicationContext get() = applicationContextImpl
  val embeddedServer: EmbeddedServer get() = embeddedServerImpl
  val httpClient: HttpClient get() = httpClientImpl
  val thorgKernel: ThorgKernel get() = thorgKernelImpl
  val micronautTestWorkspace: MicronautTestWorkspace get() = micronautTestWorkspaceImpl
  val appRuntime: AppRuntime get() = appRuntimeImpl

  override suspend fun beforeSpec(spec: Spec) {
    super.beforeSpec(spec)

    // Start Micronaut context
    applicationContextImpl = ApplicationContext.run()

    // Get embedded server and start it
    embeddedServerImpl = applicationContextImpl.getBean(EmbeddedServer::class.java)
    embeddedServerImpl.start()

    // Create HTTP client for the server
    httpClientImpl = applicationContextImpl.createBean(HttpClient::class.java, embeddedServerImpl.url)

    // Get other beans
    thorgKernelImpl = applicationContextImpl.getBean(ThorgKernel::class.java)
    micronautTestWorkspaceImpl = applicationContextImpl.getBean(MicronautTestWorkspace::class.java)
    appRuntimeImpl = applicationContextImpl.getBean(AppRuntime::class.java)
  }

  override suspend fun afterSpec(spec: Spec) {
    // Close in reverse order
    if (::httpClientImpl.isInitialized) {
      httpClientImpl.close()
    }
    if (::embeddedServerImpl.isInitialized) {
      embeddedServerImpl.stop()
    }
    if (::applicationContextImpl.isInitialized) {
      applicationContextImpl.close()
    }

    super.afterSpec(spec)
  }

  init {
    body()
  }
}
```

### 3. Create Verification Test
Location: `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/test/MicronautAsgardDescribeSpecSanityIntegTest.kt`

Test should verify:
- Spec can start and access all beans
- HTTP client can make requests
- Kernel is accessible and functional
- Logging works (via `outFactory`)
- Proper cleanup happens

### 4. Test Migration Example
Could optionally convert one existing test (e.g., `DeepHealthCheckControllerIntegTest`) to show the pattern.

## Potential Issues & Solutions

### Issue 1: ApplicationContext.run() parameters
- Need to check if we need to pass environment, properties, etc.
- Solution: Start simple with no args, add if needed

### Issue 2: HttpClient creation
- May need to use different API to create client
- Alternative: `HttpClient.create(embeddedServer.url)`

### Issue 3: Bean availability
- Beans are created by test factories - need to ensure they're scanned
- Solution: Trust existing `@Factory` classes in `TestPreMicronautFactory.kt`

### Issue 4: Integration test guard
- Should we guard the describe block like ThorgKernelDescribeSpec does?
- Solution: Yes, follow the pattern with `.config(enabledIf = { isIntegTestEnabled() })`

### Issue 5: Logging integration
- AsgardDescribeSpec uses `TestOutManagerStatic` for logging
- Need to ensure this works with Micronaut context
- Solution: Should be fine as it's a separate static instance

## File Placement Rationale

Placing in `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/test/`:
- Server-specific test infrastructure
- Only needed for thorgServer tests (not shared across modules)
- Consistent with other server test utilities
- If later needed elsewhere, can move to shared test tools

## Next Steps

1. Create config class
2. Create spec class
3. Create sanity test
4. Run test to verify
5. Document in public file
