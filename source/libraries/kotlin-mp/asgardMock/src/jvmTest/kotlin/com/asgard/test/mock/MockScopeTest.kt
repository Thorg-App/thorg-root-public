package com.asgard.test.mock

import io.kotest.core.spec.style.DescribeSpec
import io.mockk.MockKStubScope
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

class MockScopeTest :
  DescribeSpec({

    describe("MockScope") {
      val mockKStubScope = mockk<MockKStubScope<String, String>>()
      val mockStubScope = MockStubScopeImpl(mockKStubScope)

      it("calls mockKStubScope.returns() with correct value") {
        // Arrange
        every { mockKStubScope.returns(any()) } returns mockk()

        // Act
        mockStubScope returns "some_value"

        // Assert
        verify(exactly = 1) { mockKStubScope.returns("some_value") }
      }
    }
  })
