## Motivation
This library is intended to contain kotlin code which must execute 
for the app to build successfully, but should not be included in the runtime source code.

As such, no runtime libraries should be dependent on this one. However, this library may (and will)
have dependencies on runtime libraries.

An example use case is keeping EvenTypes in sync across Kotlin and TypeScript. This module can use
the [EventType] class to generate a TypeScript file containing the same individual types at build-time.
These types can then be used in JS-land with no need for manual updates.

### Usage
This package is configured with the `application` gradle plugin to execute
`commonMain/kotlin/com/thorg/buildtime/Main.kt` whenever 
```shell
./gradlew build
```
is successfully executed. To add build-time functionality, implement new classes in the `com.thorg.buildtime` package
and call them in `Main.kt`.