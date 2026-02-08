package com.asgard.test.mock

import kotlin.reflect.KClass

/**
 * Class responsible for calling implementation of `mock` APIS. Should be directly called by test classes.
 *
 * If cases arise in which we can support cross-platform test infrastructure, we may need to augment this class
 * to conditionally call either platform-specific, or cross-platform, test framework. See
 * See https://gitlab.com/vintrin/thorg-root/-/merge_requests/161#note_1582992540 for suggested code.
 */
class Mocker {
  companion object {
    inline fun <reified T : Any> mock(relaxed: Boolean = false): T = mockImpl<T>(relaxed)

    inline fun <reified T : Any> mockRelaxed(): T = mock(relaxed = true)

    fun <T> every(block: MockMatcherScope.() -> T): MockStubScope<T> = everyImpl(block)

    fun verify(
      block: MockVerificationScope.() -> Unit,
      times: Int = 1,
    ) {
      verifyImpl(block, times)
    }

    fun coVerify(
      block: suspend MockVerificationScope.() -> Unit,
      times: Int = 1,
    ) {
      coVerifyImpl(block, times)
    }

    fun <T> coEvery(block: suspend MockMatcherScope.() -> T): MockStubScope<T> = coEveryImpl(block)

    /**
     * This function is intended to help with mocking Kotlin `expect` functions. Functions declared with `expect`
     * do not actually exist after compile time, so we cannot mock them directly. Instead, we must mock the
     * platform-specific bytecode of the class containing the function.
     *
     * See thorg://notes/y2fu2zt9uj2uq6yqihf6akn/ for more details.
     *
     * For each package-qualified file name (package + name, no extension) string provided, this function will mock the
     * platform-specific static class of the same name, and the variation that appears in bytecode:
     * - ClassName + JVMkt // standard convention for JVM implementations used by Thorg
     *
     * Usage:
     *
     * For this function to be helpful, the `actual` implementation of the `expect` functions you want to mock
     * must be in a file named with one of the variations above of the `common` class name containing the `expect`
     * functions. In addition, the classes in each platform folder should be in the same package name.
     *
     * Example:
     *
     * Let's say that `my.package.name.MyExpectClass.kt` contains the following `expect` function in `commonMain`:
     * ```kt
     * expect fun myExpectFunction(): String
     * ```
     *
     * In `jvmMain`, we have the following `actual` implementation within `my.package.name.MyExpectClassJVM.kt`:
     * ```kt
     * actual fun myExpectFunction(): String {
     *   ...
     * }
     * ```
     *
     * At compile time, the implemented function will be output to bytecode in a file named
     * `my.package.name.MyExpectClassJVMKt`.
     *
     * If I call this function:
     * ```kt
     *    Mocker.mockKotlinClassesCrossPlatform("my.package.name.MyExpectClass")
     * ```
     *
     * Then I can mock the contained `expect` function in my test:
     * ```kt
     *    Mocker.every ({ myExpectFunction() }) returns "mocked string"
     * ```
     */
    inline fun mockKotlinClassesCrossPlatform(vararg classes: String) {
      mockKotlinClassesCrossPlatformImpl(*classes)
    }

    inline fun <reified T : Any> slot(): CapturingSlotAs<T> = slotImpl()

    inline fun <reified T : Any> spy(
      objToCopy: T,
      name: String? = null,
      vararg moreInterfaces: KClass<*>,
      recordPrivateCalls: Boolean = false,
      block: T.() -> Unit = {},
    ): T = spyImpl(objToCopy, name, *moreInterfaces, recordPrivateCalls = recordPrivateCalls, block = block)

    fun clearMocks(
      firstMock: Any,
      vararg mocks: Any,
      answers: Boolean = true,
      recordedCalls: Boolean = true,
      childMocks: Boolean = true,
      verificationMarks: Boolean = true,
      exclusionRules: Boolean = true,
    ) {
      clearMocksImpl(
        firstMock,
        *mocks,
        answers = answers,
        recordedCalls = recordedCalls,
        childMocks = childMocks,
        verificationMarks = verificationMarks,
        exclusionRules = exclusionRules,
      )
    }
  }
}

expect inline fun <reified T : Any> mockImpl(relaxed: Boolean): T

expect fun <T> everyImpl(block: MockMatcherScope.() -> T): MockStubScope<T>

expect fun verifyImpl(
  block: MockVerificationScope.() -> Unit,
  times: Int,
)

expect fun coVerifyImpl(
  block: suspend MockVerificationScope.() -> Unit,
  times: Int,
)

expect fun <T> coEveryImpl(block: suspend MockMatcherScope.() -> T): MockStubScope<T>

expect inline fun <reified T : Any> slotImpl(): CapturingSlotAs<T>

expect inline fun <reified T : Any> spyImpl(
  objToCopy: T,
  name: String?,
  vararg moreInterfaces: KClass<*>,
  recordPrivateCalls: Boolean,
  block: T.() -> Unit,
): T

expect fun clearMocksImpl(
  firstMock: Any,
  vararg mocks: Any,
  answers: Boolean = true,
  recordedCalls: Boolean = true,
  childMocks: Boolean = true,
  verificationMarks: Boolean = true,
  exclusionRules: Boolean = true,
)

expect inline fun mockKotlinClassesCrossPlatformImpl(vararg commonClasses: String)
