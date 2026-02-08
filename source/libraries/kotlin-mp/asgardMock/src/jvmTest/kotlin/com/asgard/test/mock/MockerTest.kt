package com.asgard.test.mock

import io.kotest.core.spec.style.DescribeSpec
import io.mockk.*

class MockerTest :
  DescribeSpec({

    /**
     * when adding support for iOS, we will also need to add a mock here for the iOS bytecode class.
     *  See thorg://notes/y2fu2zt9uj2uq6yqihf6akn/
     */
    mockkStatic("com.asgard.test.mock.MockerJVMKt")

    /**
     * Note: Because inline functions cannot properly be mocked, this class does not directly check if
     *  the correct mockk and mockkStatic functions are called, and only checks against `every` and `verify`.
     *  See thorg://notes/7udbzoa2h2grq1ej0klcefh/
     */
    describe("Mocker class") {

      it("uses expect functions for mock implementations") {

        val testObject = Mocker.mock<TestInterface>(true)

        testObject.testFunction()
        Mocker.every { testObject.testFunction() }
        Mocker.verify({ testObject.testFunction() }, 1)

        verify { verifyImpl(any(), 1) }
        verify { everyImpl(any<(Any) -> TestInterface>()) }
      }
    }
  })
