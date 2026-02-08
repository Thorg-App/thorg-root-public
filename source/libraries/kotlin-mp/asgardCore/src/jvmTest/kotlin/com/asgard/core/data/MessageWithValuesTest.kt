package com.asgard.core.data

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class MessageWithValuesTest :
  DescribeSpec({

    describe("coverage tests") {
      it("should have the correct message and values") {
        val message = "Hello, World!"
        val values = listOf(Val("hi.txt", ValType.FILE_NAME))
        val messageWithValues = MessageWithValues(message, values)
        messageWithValues.message shouldContain message
        messageWithValues.values shouldBe values
      }
    }
  })
