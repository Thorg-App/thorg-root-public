# Kotlin Development Standards

## Core Principles
You should already have the following in your context `${THORG_ROOT:?}/ai_input/memory/principles.md` make sure to follow them.

## Kotlin specific 
### 5. Always Favor Compile-Time Checking Over Runtime
- Push checks to compilation time instead of runtime
- Let the compiler catch errors early

**Avoid `else` branches in `when` expressions for sealed classes/enums:**

```kotlin
fun SomeElement.convert(): ThorgElement = when (this) {
    // ✅ DO: Handle all cases explicitly
    is X -> ThorgX
    is Y -> ThorgY
    // ❌ DON'T: Hide missing cases with else - prevents compile-time checking
    // else -> throw IllegalArgumentException("Unknown: $this")
}
```

## Thread-Safety is a MUST
- Use mutexes where necessary.
- Double check libraries to adhere with their thread safety.
- Use synchronized wrappers like MutableSynchronizedList 

## Exception Handling

### Structured Exceptions
- All exceptions MUST be descendants of `AsgardBaseException`
- User-caused exceptions should be descendants of `AsgardUserCausedException`

## Logging

### Use Structured Logging with Specific ValType

```kotlin
private val out = outFactory.getOutForClass(OrderProcessor::class)

suspend fun processOrder(orderId: String) {
    // ✅ DO: Use specific ValType
    out.info("processing_order", Val(orderId, ValType.ORDER_ID))
    
    // ❌ DON'T: Use println
    // println("Processing order: $orderId")
    
    // ❌ DON'T: Use incorrect ValType
    // out.info("processing_order", Val(orderId, ValType.STRING))
}
```

**Important:**
- ValType MUST be **specific** to the type of value being logged
- ✅ DO CREATE new ValType enumerations when there isn't a good fit already
- ❌ DON'T use incorrect ValType when using Val
- ❌ DON'T use println



## Kotlin Multiplatform Best Practices

### 1. Maximize Common Code
- Put as much code as possible in `commonMain`
- Minimize platform-specific implementations

### 2. Favor Kotlin MP Constructs Over Java
- Use Kotlin Multiplatform constructs instead of Java equivalents
- Example: `kotlinx.coroutines.sync.Mutex` instead of `synchronized`

### 3. Prefer Interfaces Over expect/actual Classes
- Use dependency injection with interfaces instead of expect/actual classes
- More flexible and testable approach

```kotlin
// ✅ DO: Interface-based approach
interface DateFormatter {
    fun format(timestamp: Long): String
}
expect fun createDateFormatter(): DateFormatter

// ❌ AVOID: expect/actual classes
expect class DateFormatter {
    fun format(timestamp: Long): String
}
```

### 4. Minimal Expectations
- Define only essential platform differences in `expect` declarations
- Keep platform-specific code to a minimum

## Refactoring Policy

### Clean Changes: Avoid `@Deprecated`
- Refactor directly rather than marking code as `@Deprecated`
- When deprecation is unavoidable:
    1. Execute as a multi-step process for safety
    2. Commit as you go

## Naming Conventions

### Gradle Build Files
Follow this pattern for easier searching in IntelliJ:
```
- rootDir/
  - rootDir.build.gradle.kts
  - settings.gradle.kts
  - subA/
    - subA.build.gradle.kts
  - subB/
    - subB.build.gradle.kts
```

**Reason:** Easier to search for build scripts in IntelliJ by package name

### JavaScript Target Naming
- `*Shared` modules: Browser + Node.js support
- `*NodeJs` modules: Node.js only support

