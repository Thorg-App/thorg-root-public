## Purpose
This library is intended to wrap the mocking library utilized by the rest of Asgard projects.

A wrapper is desirable because we would like to use a platform-agnostic library such as 
[mockative](https://github.com/mockative/mockative) which can execute in `commonTest` of KMP projects. However, currently, such libraries
are not available due to an unresolved issue:

thorg://notes/zsdkek4z02ozl99fndjqd17/
[[ tm.bug.unresolved.multiplatform-mocking-libraries-fail-to-build.md ]]

Until this is resolved, we should use the `asgardMock` library to write tests which execute only in `jvm`.
When a multiplatform mocking library is available, we can replace the implementation in this wrapper with that
implementation, and move tests from `jvmTest` to `commonTest` without modifying any test code.

## Usage
In `asgardMock`, we should have two wrappers:
- a platform-agnostic wrapper, which will eventually contain platform-agnostic mocks. Tests using this wrapper
    will eventually live in `commonTest`.
- platform-specific wrappers (only `jvm` for now) for test which need to remain in platform-specific folders.

In implementation, we have a flag which can be set (exposed in `Mocker.kt`) to tell this library if the currently
executing tests are cross-platform or not. In your test class:

```kt
import com.asgard.test.mock.Mocker

Mocker.isCrossPlatformTest = true // or false. Defaults to false
    ...

    Mocker.mock(...)

    Mocker.every {
       ... 
    } returns ...
            
    Mocker.verify {
        ...
    }

    ...
```

If `isCrossPlatformTest` is true, the library will use the mock implementation defined in the `common` module. If not,
it will find the platform-specific implementations within `expect` functions defined in `Mocker.kt`.

Otherwise, syntax is expected to match `mockK`. Though, not all of mockK is wrapped in this library. More functionality
may need to be wrapped over time.



