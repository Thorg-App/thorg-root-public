package com.asgard.gitDrivenTest

import io.kotest.core.spec.style.DescribeSpec

class CacheHolderTest :
  DescribeSpec({

    describe("coverage tests: ctor") {
      it("WHEN ctor is called THEN coverage is increased") {
        CacheHolder()
      }
    }
  })
