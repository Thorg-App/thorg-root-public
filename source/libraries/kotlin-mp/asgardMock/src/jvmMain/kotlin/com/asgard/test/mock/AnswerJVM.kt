package com.asgard.test.mock

actual class AnswerAs<T> {
  var mockKAnswer: io.mockk.Answer<T>

  constructor(mockKAnswer: io.mockk.Answer<T>) {
    this.mockKAnswer = mockKAnswer
  }
}
