package com.asgard.testTools

import com.asgard.core.file.impl.filePath
import com.asgard.core.testTools.tmpFileInOutDirectory
import com.asgard.core.util.env
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith

@OptIn(ExperimentalKotest::class)
class TmpFileKtTest :
  AsgardDescribeSpec({
    describe("TmpFileKtTest").config(isIntegTestEnabled()) {
      it("should create a file") {
        val file = tmpFileInOutDirectory()

        file.path.toString() shouldStartWith filePath(env("THORG_ROOT"), ".out").absoluteNormalizedPathStr

        file.exists() shouldBe false

        file.writeText("hello")
        file.readText() shouldBe "hello"
      }
    }
  })
