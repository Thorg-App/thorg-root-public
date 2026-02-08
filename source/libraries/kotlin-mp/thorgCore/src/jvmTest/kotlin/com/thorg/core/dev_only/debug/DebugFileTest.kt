package com.thorg.core.dev_only.debug

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.string.shouldContain

class DebugFileTest :
  DescribeSpec({

    describe("Able to append to debug file") {

      it("WHEN append object THEN object is serialized and appended") {
        debugFile().clear()
        val obj = mapOf("key" to "value-1")
        debugFile().append(obj)
        debugFile().file.readText() shouldContain "{\"key\":\"value-1\""
      }

      it("WHEN append name and value THEN formatted JSON is appended") {
        debugFile().clear()
        debugFile().append("name", "value-1")
        debugFile().file.readText() shouldContain "{\"name\":\"name\",\"value\":\"value-1\""
      }
    }
  })
