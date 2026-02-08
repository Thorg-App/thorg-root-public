package com.thorg.thorg.serverInterface.data.reply

import com.thorg.core.data.context.data.Context
import com.thorg.serverInterface.data.reply.ContextApiReply
import com.thorg.serverInterface.data.reply.ContextFileApiApiReply
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.string.shouldContain
import java.net.URI

class ContextApiReplyTest :
  DescribeSpec({

    describe("ContextApiReply") {

      describe("toJson()") {

        it("SHOULD serialize empty context") {
          val reply =
            ContextApiReply(
              type = Context.Type.SELF_ONLY,
              items = emptyList(),
            )

          val json = reply.toJson()

          json shouldContain "SELF_ONLY"
          json shouldContain "items"
        }

        it("SHOULD serialize context with file item") {
          val reply =
            ContextApiReply(
              type = Context.Type.SELF_ONLY,
              items =
                listOf(
                  ContextFileApiApiReply(uri = URI.create("file:///path/to/file.md")),
                ),
            )

          val json = reply.toJson()

          json shouldContain "SELF_ONLY"
          json shouldContain "file:///path/to/file.md"
          json shouldContain "file" // SerialName
        }

        it("SHOULD serialize context with multiple file items") {
          val reply =
            ContextApiReply(
              type = Context.Type.SELF_ONLY,
              items =
                listOf(
                  ContextFileApiApiReply(uri = URI.create("file:///first.md")),
                  ContextFileApiApiReply(uri = URI.create("file:///second.md")),
                ),
            )

          val json = reply.toJson()

          json shouldContain "SELF_ONLY"
          json shouldContain "file:///first.md"
          json shouldContain "file:///second.md"
        }
      }
    }
  })
