# Files to Create and Modify

## New Files

### 1. ErrorLoggedEvent.kt
**Path:** `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/data/ErrorLoggedEvent.kt`

### 2. ErrorLogEventOutConsumer.kt
**Path:** `thorgCore/src/commonMain/kotlin/com/thorg/core/out/ErrorLogEventOutConsumer.kt`

### 3. ErrorLogEventOutConsumerTest.kt
**Path:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/out/ErrorLogEventOutConsumerTest.kt`

## Files to Modify

### 1. EventType.kt
**Path:** `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/EventType.kt`

**Add import:**
```kotlin
import com.thorg.core.orchestration.events.data.ErrorLoggedEvent
```

**Add enum entry after `InstantiationError`:**
```kotlin
/**
 * Emitted when a log message at [LogLevel.ERROR] or [LogLevel.FATAL] is recorded.
 * Enables error notification systems to react to logged errors.
 *
 * Note: [LogLevel.DATA_ERROR] does NOT trigger this event.
 */
ErrorLogged(ErrorLoggedEvent::class, isError = true),
```

### 2. ServerOutFactory.kt
**Path:** `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/nonMicronaut/ServerOutFactory.kt`

**Add import:**
```kotlin
import com.thorg.core.out.ErrorLogEventOutConsumer
```

**Add instance field and getter:**
```kotlin
private var errorLogEventOutConsumer: ErrorLogEventOutConsumer? = null

fun getErrorLogEventOutConsumer(): ErrorLogEventOutConsumer? = errorLogEventOutConsumer
```

**Modify getOutConsumers to create and store ErrorLogEventOutConsumer**

### 3. PreMicronautFactory.kt
**Path:** `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/nonMicronaut/PreMicronautFactory.kt`

**Store ServerOutFactory instance and hook after EventSystem creation:**
```kotlin
val serverOutFactory = ServerOutFactory(...)
val outFactory = serverOutFactory.getOutFactory()

// ... EventSystem creation ...

serverOutFactory.getErrorLogEventOutConsumer()?.hookEventSystem(eventSystem)
```

## Summary Table

| File | Action | Module |
|------|--------|--------|
| `ErrorLoggedEvent.kt` | CREATE | thorgCore/commonMain |
| `ErrorLogEventOutConsumer.kt` | CREATE | thorgCore/commonMain |
| `ErrorLogEventOutConsumerTest.kt` | CREATE | thorgCore/jvmTest |
| `EventType.kt` | MODIFY | thorgCore/commonMain |
| `ServerOutFactory.kt` | MODIFY | thorgServer |
| `PreMicronautFactory.kt` | MODIFY | thorgServer |
