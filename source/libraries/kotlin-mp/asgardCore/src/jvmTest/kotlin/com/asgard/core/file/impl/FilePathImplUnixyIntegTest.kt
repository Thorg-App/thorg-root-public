package com.asgard.core.file.impl

import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.testTools.getTmpDirRootCanonical
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest

/**
 * Unix-like OS integration tests for FilePathImpl.
 *
 * Uses shared test definitions from [filePathImplSharedTests] with Unix-specific path data.
 */
@OptIn(ExperimentalKotest::class)
class FilePathImplUnixyIntegTest :
  AsgardDescribeSpec({

    describe("FilePathImplTest").config(isIntegTestEnabled(simplifiedOSSpecific = SimplifiedOS.Unixy)) {
      val tmpDir = getTmpDirRootCanonical()
      filePathImplSharedTests(createUnixyTestData(tmpDir))
    }
  })
