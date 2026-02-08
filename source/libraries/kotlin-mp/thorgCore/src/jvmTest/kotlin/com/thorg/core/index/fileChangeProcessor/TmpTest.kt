package com.thorg.core.index.fileChangeProcessor

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest

@OptIn(ExperimentalKotest::class)
class TmpTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(TmpTest::class)

      describe(TmpTest::class.simpleName!!).config(isIntegTestEnabled()) {

        it("test") {
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
