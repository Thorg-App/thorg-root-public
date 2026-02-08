package com.asgard.core.file.impl

import com.asgard.core.platform.SimplifiedOS
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest

/**
 * Windows-specific integration tests for FilePathImpl.
 *
 * Uses shared test definitions from [filePathImplSharedTests] with Windows-specific path data.
 */
@OptIn(ExperimentalKotest::class)
class FilePathImplWindowsIntegTest :
  AsgardDescribeSpec({

    describe("FilePathImplWindowsTest").config(isIntegTestEnabled(simplifiedOSSpecific = SimplifiedOS.Windows)) {
      filePathImplSharedTests(createWindowsTestData())
    }
  })
