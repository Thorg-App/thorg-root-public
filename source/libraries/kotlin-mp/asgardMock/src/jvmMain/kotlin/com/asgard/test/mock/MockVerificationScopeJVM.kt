package com.asgard.test.mock

import io.mockk.MockKVerificationScope

actual class MockVerificationScope : MockMatcherScope {
  constructor(mockKVerificationScope: MockKVerificationScope) : super(mockKVerificationScope)

  companion object {
    fun <T> bridgeToMockKVerificationScope(block: MockVerificationScope.() -> T): MockKVerificationScope.() -> T =
      { block(MockVerificationScope(this)) }

    fun <T> bridgeToMockKVerificationScope(block: suspend MockVerificationScope.() -> T): suspend MockKVerificationScope.() -> T =
      {
        block(MockVerificationScope(this))
      }
  }
}
