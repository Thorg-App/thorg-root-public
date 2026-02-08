# Detailed Implementation Steps

## Phase 1: Create Event Infrastructure (thorgCore)

### Step 1.1: Add EventType Entry
**File:** `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/EventType.kt`

Add import and enum entry:
```kotlin
import com.thorg.core.orchestration.events.data.ErrorLoggedEvent

// Add after InstantiationError:
/**
 * Emitted when a log message at [LogLevel.ERROR] or [LogLevel.FATAL] is recorded.
 * Enables error notification systems to react to logged errors.
 *
 * Note: [LogLevel.DATA_ERROR] does NOT trigger this event.
 */
ErrorLogged(ErrorLoggedEvent::class, isError = true),
```

### Step 1.2: Create ErrorLoggedEvent
**File:** `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/data/ErrorLoggedEvent.kt`

```kotlin
package com.thorg.core.orchestration.events.data

import com.asgard.core.out.LogLevel
import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/**
 * Event emitted when a log message at [LogLevel.ERROR] or [LogLevel.FATAL] is recorded.
 *
 * Enables error notification systems to react to logged errors,
 * such as displaying notifications in the UI or triggering alerts.
 *
 * Note: [LogLevel.DATA_ERROR] does NOT trigger this event, as it represents
 * user data issues rather than application errors.
 */
@Serializable
class ErrorLoggedEvent(
    /** The log level of the error (ERROR or FATAL). */
    val logLevel: LogLevel,
    /** The log message. */
    val message: String,
    /** The class where the log originated. */
    val sourceClass: String,
    /** When the error was logged (epoch milliseconds). */
    val timestampMillis: Long,
) : Event(EventType.ErrorLogged)
```

## Phase 2: Implement OutConsumer (thorgCore)

### Step 2.1: Create ErrorLogEventOutConsumer
**File:** `thorgCore/src/commonMain/kotlin/com/thorg/core/out/ErrorLogEventOutConsumer.kt`

```kotlin
package com.thorg.core.out

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutConsumer
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.threading.collections.MutableSynchronizedList
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.orchestration.events.data.ErrorLoggedEvent
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * OutConsumer that emits [ErrorLoggedEvent] for ERROR and FATAL log levels.
 *
 * Handles the initialization order problem:
 * - Created before EventSystem exists
 * - Caches up to [MAX_CACHED_EVENTS] events while unhooked
 * - Flushes and emits directly once hooked
 *
 * Note: If more than [MAX_CACHED_EVENTS] errors occur before EventSystem initialization,
 * excess events are dropped. This is an acceptable trade-off because:
 * 1. 100+ errors before initialization indicates a catastrophic startup failure
 * 2. The primary use case (UI notifications) doesn't require historical completeness
 * 3. Logging dropped events could cause recursion
 *
 * Thread-safe via mutex for state transitions and MutableSynchronizedList for caching.
 */
@ThreadSafe("Uses mutex for state transitions and MutableSynchronizedList for caching")
class ErrorLogEventOutConsumer : OutConsumer {
    private sealed interface HookState {
        data object Unhooked : HookState
        data class Hooked(val eventEmitter: EventEmitter) : HookState
    }

    private val mutex = Mutex()
    private var hookState: HookState = HookState.Unhooked
    private val cachedEvents = MutableSynchronizedList<ErrorLoggedEvent>()
    private val droppedEventCount = atomic(0)

    companion object {
        /** Maximum events to cache before hook. Prevents unbounded memory growth. */
        private const val MAX_CACHED_EVENTS = 100

        /** Log levels that trigger error events. */
        private val ERROR_LEVELS = setOf(LogLevel.ERROR, LogLevel.FATAL)
    }

    override suspend fun consume(outDataLine: OutDataLine) {
        if (!isErrorLevel(outDataLine.logLevel)) {
            return
        }

        val event = createEvent(outDataLine)

        when (val state = mutex.withLock { hookState }) {
            is HookState.Unhooked -> {
                if (cachedEvents.size() < MAX_CACHED_EVENTS) {
                    cachedEvents.add(event)
                } else {
                    // Track dropped events - cannot log here (would cause recursion)
                    droppedEventCount.incrementAndGet()
                }
            }
            is HookState.Hooked -> {
                // ignoreIfClosing=true: Error events should not block shutdown.
                // During shutdown, the EventSystem may already be closing, and blocking
                // would delay the shutdown process. Error notifications are best-effort.
                state.eventEmitter.enqueueEventForEmission(event, ignoreIfClosing = true)
            }
        }
    }

    /**
     * Hooks this consumer to the EventSystem for event emission.
     *
     * After this call:
     * - Any cached events are flushed to the EventSystem
     * - Future events are emitted directly
     *
     * This method should only be called once.
     */
    suspend fun hookEventSystem(eventEmitter: EventEmitter) {
        val eventsToFlush: List<ErrorLoggedEvent>

        mutex.withLock {
            if (hookState is HookState.Hooked) {
                // Already hooked - this shouldn't happen but handle gracefully
                return
            }

            // Capture and clear cache atomically with state transition
            eventsToFlush = cachedEvents.toList()
            cachedEvents.clear()
            hookState = HookState.Hooked(eventEmitter)
        }

        // Flush cached events outside the lock
        eventsToFlush.forEach { event ->
            eventEmitter.enqueueEventForEmission(event, ignoreIfClosing = true)
        }
    }

    private fun isErrorLevel(logLevel: LogLevel): Boolean =
        logLevel in ERROR_LEVELS

    private fun createEvent(outDataLine: OutDataLine): ErrorLoggedEvent =
        ErrorLoggedEvent(
            logLevel = outDataLine.logLevel,
            message = outDataLine.message,
            sourceClass = outDataLine.clazz,
            timestampMillis = outDataLine.timestamp.toEpochMilliseconds(),
        )
}
```

## Phase 3: Wire Up in thorgServer

### Step 3.1: Modify ServerOutFactory
**File:** `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/nonMicronaut/ServerOutFactory.kt`

Add import:
```kotlin
import com.thorg.core.out.ErrorLogEventOutConsumer
```

Add instance field and getter:
```kotlin
class ServerOutFactory(...) {
    // ... existing fields ...

    /** Error event consumer for hooking to EventSystem after initialization. */
    private var errorLogEventOutConsumer: ErrorLogEventOutConsumer? = null

    /** Returns the error event consumer for hooking to EventSystem. */
    fun getErrorLogEventOutConsumer(): ErrorLogEventOutConsumer? = errorLogEventOutConsumer

    // ... existing getOutFactory() ...
}
```

Modify `getOutConsumers()` to create and store the consumer:
```kotlin
private fun getOutConsumers(fileFactory: SetupLevelFilePathsFactory): MutableList<OutConsumer> {
    val outConsumers = mutableListOf<OutConsumer>()

    // ... existing consumer setup code ...

    // Create error log event consumer for event emission
    val consumer = ErrorLogEventOutConsumer()
    this.errorLogEventOutConsumer = consumer
    outConsumers.add(consumer)

    return outConsumers
}
```

### Step 3.2: Modify PreMicronautFactory
**File:** `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/nonMicronaut/PreMicronautFactory.kt`

Store ServerOutFactory instance as a variable:
```kotlin
val serverOutFactory = ServerOutFactory(
    loggingScope,
    directoryWorkspace,
    thorgBackendConfig.devOptions.extraOutOptions,
    homeThorgDirectory,
    logBackupFile,
    configuredLogLevel = thorgBackendConfig.advancedConfig.logLevel
)

val outFactory = serverOutFactory.getOutFactory()
```

After EventSystem creation, add hook call:
```kotlin
// Create EventSystem early so it can be used by OutConsumer and other early components
val eventSystem =
    EventSystemImpl(
        outFactory,
        topCoroutineScope.namedChildScope("EventSystem"),
    )

// Hook ErrorLogEventOutConsumer to EventSystem for error event emission
serverOutFactory.getErrorLogEventOutConsumer()?.hookEventSystem(eventSystem)
```

## Phase 4: Testing

### Step 4.1: Unit Tests
**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/out/ErrorLogEventOutConsumerTest.kt`

Test scenarios:
1. ERROR log level cached when unhooked
2. FATAL log level cached when unhooked
3. DATA_ERROR does NOT trigger event
4. WARN, INFO do NOT trigger event
5. Cached events flushed on hook
6. Events emitted directly after hook
7. Max cache limit respected (events dropped after 100)
8. Double-hook handled gracefully (no-op)
9. Thread safety under concurrent access

## Phase 5: Verification

1. Build: `./gradlew thorgCore:compileKotlinJvm thorgCore:compileTestKotlinJvm thorgServer:compileKotlin`
2. Test: `./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.out.ErrorLogEventOutConsumerTest"`
3. Full test: `./gradlew thorgCore:jvmTest`
