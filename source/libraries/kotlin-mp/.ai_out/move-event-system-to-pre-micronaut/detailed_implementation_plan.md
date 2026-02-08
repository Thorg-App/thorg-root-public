# Detailed Implementation Plan - Move EventSystem to PreMicronautFactory

## Implementation Order

The changes should be made in this order to minimize compilation errors:

1. Update PreMicronautStartupData (add fields)
2. Update PreMicronautFactory (create instances)
3. Update ThorgKernelBuilder (accept instances)
4. Update ServerThorgAppFactory (pass instances)
5. Update ShutdownCleanupListener (close EventSystem)
6. Update test factories if needed

## Step-by-Step Changes

### Step 1: Update PreMicronautStartupData

**File**: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/nonMicronaut/PreMicronautFactory.kt`

**Changes to data class** (around line 53):

```kotlin
data class PreMicronautStartupData(
  val mainStartTimeMark: MainStartTimeMark,
  val directoryWorkspace: DirectoryWorkspace,
  val thorgUsername: ThorgUsername,
  val machineName: MachineName,
  val outFactory: OutFactory,
  val startupEligibilityChecker: StartupEligibilityChecker,
  val portMarker: PortMarker,
  val thorgConfigManager: ThorgConfigManager,
  val osProcessChecker: OSProcessChecker,
  val shutdownLatch: CountDownLatch,
  val thorgBackendConfig: ThorgBackendConfig,
  val appRuntime: AppRuntime,
  val homeThorgDirectory: HomeThorgDirectory,
  val dispatcherProvider: DispatcherProvider,
  val topCoroutineScope: TopCoroutineScope,  // NEW
  val eventSystem: EventSystem,  // NEW
)
```

**Required imports** (add to top of file):
```kotlin
import com.asgard.core.threading.scope.TopCoroutineScope
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.impl.EventSystemImpl
import com.asgard.core.threading.extensions.namedChildScope
```

### Step 2: Update PreMicronautFactory Implementation

**File**: Same as Step 1

**Changes in `getStartupData()` method** (after line 104, before the `return` statement):

```kotlin
    // Configure gitignore for the home Thorg directory to prevent accidental commits
    homeThorgDirectory.ensureGitIgnoreConfigured(outFactory)

    StartupEnvVariableUtil.logEnvironmentVariablesOfInterest(outFactory)

    // Create TopCoroutineScope for use by EventSystem and other early components
    val topCoroutineScope = TopCoroutineScope.default(dispatcherProvider, outFactory)

    // Create EventSystem early so it can be used by OutConsumer and other early components
    val eventSystem =
      EventSystemImpl(
        outFactory,
        topCoroutineScope.namedChildScope("EventSystem"),
      )

    val instanceDir = directoryWorkspace.thorg.tmp.serverDir.instanceDir

    // We are currently looking checking if the server is already running as and connect
    // to it from VSC code [ThorgServerLifecycleManager](thorg://notes/kmixws8msb6872tuqlbmgoc)
    // as that's our only client for now, simplifying the startup process to avoid
    // startup check of processes.
    val startupEligibilityChecker = NoOpStartupEligibilityChecker()

    return PreMicronautStartupData(
      mainStartTimeMark,
      directoryWorkspace,
      ThorgUsername(thorgBackendConfig.startup.thorgUsername),
      MachineName(thorgBackendConfig.startup.machineName),
      outFactory,
      startupEligibilityChecker,
      PortMarker(
        PortFile(instanceDir, outFactory),
        outFactory,
      ),
      ThorgConfigManager.standard(directoryWorkspace.thorg.dataDir),
      OSProcessChecker.standard(),
      CountDownLatch(1),
      thorgBackendConfig = thorgBackendConfig,
      appRuntime = appRuntime,
      homeThorgDirectory = homeThorgDirectory,
      dispatcherProvider = dispatcherProvider,
      topCoroutineScope = topCoroutineScope,  // NEW
      eventSystem = eventSystem,  // NEW
    )
```

**Comments to add in PreMicronautStartupData**:

Update the comment block (around line 44) to reflect EventSystem ownership:

```kotlin
/**
 * ### Regarding closing
 * This object contains data that is [com.asgard.core.lifecycle.AsgardCloseable] however, we
 * do not make this entire object closeable, due to difference in time when we can close
 * different fields of this object.
 *
 * For example, we can close [portMarker] (delete port file), right at beginning of
 * server shutdown. However, we cannot close [outFactory] until one of the last
 * steps that we do as others could very well be writing logs during their close operations.
 *
 * Similarly, [eventSystem] must be closed before [outFactory] since it uses OutFactory
 * for logging during its close operation. See [ShutdownCleanupListener] for the closing sequence.
 * */
```

### Step 3: Update ThorgKernelBuilder

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/impl/ThorgKernelBuilder.kt`

**Changes to constructor** (around line 91):

**IMPORTANT**: REMOVE the default value for `topCoroutineScope` to make it a required constructor parameter. This forces PreMicronautFactory to provide the instance.

Current code (line 108):
```kotlin
  private val topCoroutineScope: TopCoroutineScope = TopCoroutineScope.default(dispatcherProvider, outFactory),
```

Updated code:
```kotlin
class ThorgKernelBuilder(
  private val workspaceDir: DirectoryWorkspace,
  private val thorgUsername: ThorgUsername,
  private val machineName: MachineName,
  private val mainStartTimeMark: MainStartTimeMark,
  private val thorgConfigManager: ThorgConfigManager,
  private val outFactory: OutFactory,
  private val appRuntime: AppRuntime,
  private val homeThorgDirectory: HomeThorgDirectory,
  private val topCoroutineScope: TopCoroutineScope,  // CHANGED: REMOVE default value = TopCoroutineScope.default(...)
  private val eventSystem: EventSystem,  // CHANGED: was created internally in build(), now injected
  private val eventListeners: List<EventListener> = listOf(),
  private val waitForInitialization: Boolean = ThorgKernel.DEFAULT_WAIT_FOR_INITIALIZATION,
  private val yamlMapper: YamlMapper = YamlMapperDefault(),
  private val noteShallowParserL2Factory: NoteShallowParserL2Factory = RealNoteShallowParserL2Factory(),
  private val chaosSnail: ChaosSnail = ChaosSnail.standardNoOpSnail(),
  private val timeProvider: TimeProvider,
  private val fileWatcherFactory: FileWatcherFactory = RealFileWatcherFactory(),
  private val dispatcherProvider: DispatcherProvider,
  private val visitationHistoryConfig: VisitationHistoryConfig,
)
```

**Changes in `build()` method** (around line 116-130):

**REMOVE** these lines:
```kotlin
    val pathToNoteMap = PathToNoteMapImpl()
    val eventSystem =
      EventSystemImpl(
        outFactory,
        topCoroutineScope.namedChildScope("EventSystem"),
      )

    val asgardSupportersForKernel =
```

**REPLACE WITH**:
```kotlin
    val pathToNoteMap = PathToNoteMapImpl()
    // EventSystem is now injected via constructor rather than created here
    // This allows it to be available earlier in the initialization sequence

    val asgardSupportersForKernel =
```

### Step 4: Update ServerThorgAppFactory

**File**: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgAppFactory.kt`

**Changes in `getThorgKernel()` method** (around line 87):

```kotlin
      val thorgKernelFactory =
        ThorgKernelBuilder(
          startupData.directoryWorkspace,
          startupData.thorgUsername,
          startupData.machineName,
          startupData.mainStartTimeMark,
          thorgConfigManager = startupData.thorgConfigManager,
          outFactory = startupData.outFactory,
          appRuntime = startupData.appRuntime,
          homeThorgDirectory = startupData.homeThorgDirectory,
          topCoroutineScope = startupData.topCoroutineScope,  // NEW
          eventSystem = startupData.eventSystem,  // NEW
          timeProvider = RealTimeProvider(),
          fileWatcherFactory = fileWatcherFactory,
          dispatcherProvider = startupData.dispatcherProvider,
          visitationHistoryConfig =
            VisitationHistoryConfigImpl(
              minVisitationMillis = startupData.thorgBackendConfig.visit.minVisitationTimeMillis,
              autoUnfocusTtlMillis = startupData.thorgBackendConfig.visit.autoUnfocusTtlMillis,
            ),
          // By default, don't wait for initialization (Lucene indexing) before completing wire-up.
          // Port file will be written as soon as Micronaut is ready.
          // Client uses PingController to check if server has achieved desired state.
          // Tests can set waitForInitialization=true to wait for initialization before running assertions.
          waitForInitialization = startupData.thorgBackendConfig.startup.waitForInitialization,
        )
```

### Step 5: Update ShutdownCleanupListener

**File**: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/shutdown/ShutdownCleanupListener.kt`

**Changes in `onApplicationEvent()` method** (around line 45):

```kotlin
      val closeUtil = CloseUtil(outFactory, ShutdownCleanupListener::class)

      closeUtil.closeIfErrorLogDontThrow(thorgKernel)
      
      // Close EventSystem before OutFactory since EventSystem uses OutFactory for logging
      // Note: EventSystem is no longer closed by ThorgKernel since it's now owned at the
      // PreMicronautStartupData level
      closeUtil.closeIfErrorLogDontThrow(startupData.eventSystem)
      
      closeUtil.closeIfErrorLogDontThrow(startupData.startupEligibilityChecker)
      closeUtil.closeIfErrorLogDontThrow(startupData.portMarker)

      GlobalEventExecutor.INSTANCE
        .shutdownGracefully(0, 100, TimeUnit.MILLISECONDS)
        .awaitUninterruptibly()

      out.infoHighlight("ServerShutdownEvent - clean up complete.")

      // Let's close down out factory as we are close to exiting the process.
      // This should trigger any clean up in the output sinks (like flushing log files).
      closeUtil.closeIfErrorLogDontThrow(startupData.outFactory)
```

**Update ThorgKernelImpl.close()** to remove EventSystem closing:

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/impl/ThorgKernelImpl.kt`

**Changes in `close()` method** (around line 137):

```kotlin
  override suspend fun close() {
    out.info("closing_thorg_kernel")

    val closeUtil = CloseUtil(outFactory, this::class)

    closeUtil.closeIfErrorLogDontThrow(delayedTaskScheduler)
    // REMOVE: closeUtil.closeIfErrorLogDontThrow(eventSystem)
    // EventSystem is now closed at the PreMicronautStartupData level in ShutdownCleanupListener
    // since it was created earlier and needs to be available for early components
    closeUtil.closeIfErrorLogDontThrow(fileWatcher)
    closeUtil.closeIfErrorLogDontThrow(threader)
    closeUtil.closeIfErrorLogDontThrow(visitHistoryService)
```

### Step 6: Check Test Factory

**File**: `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/core/testutil/TF.kt`

Review how tests create ThorgKernelBuilder. Most tests should be unaffected since they likely use helper methods, but verify that:

1. Any direct ThorgKernelBuilder instantiation provides the new required parameters
2. Test helper methods are updated if needed

**Expected changes**: Look for ThorgKernelBuilder construction and ensure topCoroutineScope and eventSystem are provided. Tests that currently don't provide these will need to:

```kotlin
val topCoroutineScope = TopCoroutineScope.default(dispatcherProvider, outFactory)
val eventSystem = EventSystemImpl(outFactory, topCoroutineScope.namedChildScope("EventSystem"))
```

Then pass them to ThorgKernelBuilder.

## Verification Steps

After implementation, verify:

1. **Compilation**: All modules compile without errors
2. **Server Startup**: ThorgServer starts successfully
3. **Shutdown**: Server shuts down cleanly with proper closing order
4. **Tests**: Run test suite to ensure no regressions
   ```bash
   ./gradlew jvmTest
   ```
5. **Log Output**: Check that EventSystem logs appear correctly during startup and shutdown

## Rollback Plan

If issues arise:

1. Revert commits in reverse order (Step 6 → Step 1)
2. Each step is isolated and can be reverted independently
3. Git history should show clear commit boundaries for each step

## Success Criteria

- [ ] EventSystem is created in PreMicronautFactory
- [ ] TopCoroutineScope is created in PreMicronautFactory
- [ ] Both are available through PreMicronautStartupData
- [ ] ThorgKernelBuilder receives these as constructor parameters
- [ ] Shutdown sequence closes EventSystem before OutFactory
- [ ] All tests pass
- [ ] Server starts and shuts down cleanly
### Step 5: Update ShutdownCleanupListener

**File**: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/shutdown/ShutdownCleanupListener.kt`

**Changes in `onApplicationEvent()` method** (around line 45):

```kotlin
      val closeUtil = CloseUtil(outFactory, ShutdownCleanupListener::class)

      closeUtil.closeIfErrorLogDontThrow(thorgKernel)
      
      // Close EventSystem before OutFactory since EventSystem uses OutFactory for logging
      // Note: EventSystem is no longer closed by ThorgKernel since it's now owned at the
      // PreMicronautStartupData level
      closeUtil.closeIfErrorLogDontThrow(startupData.eventSystem)
      
      closeUtil.closeIfErrorLogDontThrow(startupData.startupEligibilityChecker)
      closeUtil.closeIfErrorLogDontThrow(startupData.portMarker)

      GlobalEventExecutor.INSTANCE
        .shutdownGracefully(0, 100, TimeUnit.MILLISECONDS)
        .awaitUninterruptibly()

      out.infoHighlight("ServerShutdownEvent - clean up complete.")

      // Let's close down out factory as we are close to exiting the process.
      // This should trigger any clean up in the output sinks (like flushing log files).
      closeUtil.closeIfErrorLogDontThrow(startupData.outFactory)
```

**Update ThorgKernelImpl.close()** to remove EventSystem closing:

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/impl/ThorgKernelImpl.kt`

**Changes in `close()` method** (around line 137):

```kotlin
  override suspend fun close() {
    out.info("closing_thorg_kernel")

    val closeUtil = CloseUtil(outFactory, this::class)

    closeUtil.closeIfErrorLogDontThrow(delayedTaskScheduler)
    // REMOVE: closeUtil.closeIfErrorLogDontThrow(eventSystem)
    // EventSystem is now closed at the PreMicronautStartupData level in ShutdownCleanupListener
    // since it was created earlier and needs to be available for early components
    closeUtil.closeIfErrorLogDontThrow(fileWatcher)
    closeUtil.closeIfErrorLogDontThrow(threader)
    closeUtil.closeIfErrorLogDontThrow(visitHistoryService)
```

