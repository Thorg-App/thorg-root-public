package com.asgard.test.mock

import com.asgard.test.mock.MockMatcherScope.Companion.bridgeToMockKMatcherScope
import com.asgard.test.mock.MockVerificationScope.Companion.bridgeToMockKVerificationScope
import io.mockk.*
import kotlin.reflect.KClass
import io.mockk.coEvery as mockkCoEvery
import io.mockk.coVerify as mockkCoVerify
import io.mockk.every as mockkEvery
import io.mockk.slot as mockkSlot
import io.mockk.verify as mockkVerify

/**
 * Wrappers around basic mockK functions accessible to `common` module.
 */

actual inline fun <reified T : Any> mockImpl(relaxed: Boolean): T = mockk(relaxed = relaxed)

actual fun <T> everyImpl(block: MockMatcherScope.() -> T): MockStubScope<T> =
  MockStubScopeImpl(mockkEvery(bridgeToMockKMatcherScope(block)))

actual fun verifyImpl(
  block: MockVerificationScope.() -> Unit,
  times: Int,
) {
  mockkVerify(exactly = times, verifyBlock = bridgeToMockKVerificationScope(block))
}

actual fun coVerifyImpl(
  block: suspend MockVerificationScope.() -> Unit,
  times: Int,
) {
  mockkCoVerify(exactly = times, verifyBlock = bridgeToMockKVerificationScope(block))
}

actual fun <T> coEveryImpl(block: suspend MockMatcherScope.() -> T): MockStubScope<T> =
  MockStubScopeImpl(mockkCoEvery(bridgeToMockKMatcherScope(block)))

actual inline fun <reified T : Any> slotImpl(): CapturingSlotAs<T> = CapturingSlotAs(mockkSlot())

actual inline fun <reified T : Any> spyImpl(
  objToCopy: T,
  name: String?,
  vararg moreInterfaces: KClass<*>,
  recordPrivateCalls: Boolean,
  block: T.() -> Unit,
): T =
  spyk(
    objToCopy,
    name = name,
    recordPrivateCalls = recordPrivateCalls,
    moreInterfaces = moreInterfaces,
    block = block,
  )

actual fun clearMocksImpl(
  firstMock: Any,
  vararg mocks: Any,
  answers: Boolean,
  recordedCalls: Boolean,
  childMocks: Boolean,
  verificationMarks: Boolean,
  exclusionRules: Boolean,
) {
  io.mockk.clearMocks(
    firstMock,
    *mocks,
    answers = answers,
    recordedCalls = recordedCalls,
    childMocks = childMocks,
    verificationMarks = verificationMarks,
    exclusionRules = exclusionRules,
  )
}

actual inline fun mockKotlinClassesCrossPlatformImpl(vararg commonClasses: String) {
  for (clazz in commonClasses) {
    mockkStatic(
      // standard convention for JVM implementations used by Thorg
      clazz + "JVMKt",
    )
  }
}
