package com.asgard.test.mock

import com.asgard.test.mock.MockAnswerScopeAs.Companion.bridgeToMockKAnswerScope
import io.mockk.*

class MockStubScopeImpl<T> : MockStubScope<T> {
  var mockKStubScope: MockKStubScope<T, T>

  constructor(mockKStubScope: MockKStubScope<T, T>) {
    this.mockKStubScope = mockKStubScope
  }

  override infix fun returns(value: T) {
    mockKStubScope.returns(value)
  }

  override infix fun answers(answer: MockAnswerScopeAs<T>.(CallAs) -> T): AdditionalAnswerScopeAs<T> =
    AdditionalAnswerScopeAs(mockKStubScope.answers(bridgeToMockKAnswerScope(answer)))

  override infix fun throws(ex: Throwable) {
    mockKStubScope.throws(ex)
  }
}
