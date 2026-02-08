package com.asgard.core.util

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class UUIDFactoryJVMTest :
  DescribeSpec({

    describe("randomUUID") {
      it("THEN returns a valid UUID") {
        val uuid = UUIDFactoryJVM().randomUUID()
        uuid.length shouldBe 36
        uuid.split("-").size shouldBe 5
      }

      it("THEN returns a different UUID each time") {
        val uuid1 = UUIDFactoryJVM().randomUUID()
        val uuid2 = UUIDFactoryJVM().randomUUID()
        uuid1 shouldNotBe uuid2
      }
    }
  })
