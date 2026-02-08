package com.asgard.core.file

import com.asgard.core.testTools.tmpFile
import com.asgard.testTools.benchmarker.BenchMarkerJVM
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isLoadTestEnabled
import io.kotest.common.ExperimentalKotest

@OptIn(ExperimentalKotest::class)
class FilePathLoadTest :
  AsgardDescribeSpec({

    // TODO: add assertions.
    describe("FilePathLoadTest").config(isLoadTestEnabled()) {
      it("absoluteNormalizedPathStr") {
        val path = tmpFile().writeText("some-content").path.absoluteNormalizedPathStr

        val result =
          BenchMarkerJVM
            .benchMark(iterations = 100) {
              getAbsoluteNormalizedPath(path)
            }.printFormattedTable()
      }
    }
  })
