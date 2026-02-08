package com.asgard.core.out.impl

import com.asgard.core.out.impl.console.SimpleConsoleOutFactory
import com.asgard.core.out.testLogLevelProvider
import io.kotest.core.spec.style.DescribeSpec

class SimpleConsoleOutFactoryTest :
  DescribeSpec({

    describe("Happy test case") {
      val factory = SimpleConsoleOutFactory.standard(logLevelProvider = testLogLevelProvider())

      it("Gives a console out for a class without throwing") {
        factory.getOutForClass(SimpleConsoleOutFactoryTest::class)
      }
    }
  })
