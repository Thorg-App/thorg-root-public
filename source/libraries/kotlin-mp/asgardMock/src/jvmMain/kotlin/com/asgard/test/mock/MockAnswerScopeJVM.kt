package com.asgard.test.mock

import io.mockk.Call
import io.mockk.MockKAnswerScope

actual class MockAnswerScopeAs<T> {
  var mockKAnswerScope: MockKAnswerScope<T, T>

  constructor(mockKAnswerScope: MockKAnswerScope<T, T>) {
    this.mockKAnswerScope = mockKAnswerScope
  }

  companion object {
    fun <T> bridgeToMockKAnswerScope(block: MockAnswerScopeAs<T>.(CallAs) -> T): MockKAnswerScope<T, T>.(Call) -> T =
      { call -> MockAnswerScopeAs(this).block(CallAs(call)) }
  }
}
