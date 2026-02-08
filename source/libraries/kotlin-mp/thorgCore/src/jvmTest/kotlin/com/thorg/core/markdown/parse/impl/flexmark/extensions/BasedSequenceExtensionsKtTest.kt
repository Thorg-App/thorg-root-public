package com.thorg.core.markdown.parse.impl.flexmark.extensions

import com.vladsch.flexmark.util.sequence.BasedSequence
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class BasedSequenceExtensionsKtTest :
  DescribeSpec({

    describe("containsNewLine") {

      it("should return true if the sequence contains a new line") {
        val sequence =
          BasedSequence.of(
            """
          line-1
          line-2
        """,
          )
        sequence.containsNewLine() shouldBe true
      }

      it("should return false if the sequence does not contain a new line") {
        val sequence = BasedSequence.of("Hello World")
        sequence.containsNewLine() shouldBe false
      }
    }
  })
