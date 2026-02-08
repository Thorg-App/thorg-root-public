package com.asgard.test.mock

import io.mockk.MockKAdditionalAnswerScope

actual class AdditionalAnswerScopeAs<T> {
  private var mockKAdditionalAnswerScope: MockKAdditionalAnswerScope<T, T>

  constructor(mockKAdditionalAnswerScope: MockKAdditionalAnswerScope<T, T>) {
    this.mockKAdditionalAnswerScope = mockKAdditionalAnswerScope
  }
}
