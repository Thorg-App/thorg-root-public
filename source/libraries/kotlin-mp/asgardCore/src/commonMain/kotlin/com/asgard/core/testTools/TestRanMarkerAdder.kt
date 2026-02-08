package com.asgard.core.testTools

import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.core.util.env
import com.asgard.core.util.system

/** Class to add markers for test having ran.
 *
 *  Refer to ${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/README.md for more info.*/
class TestRanMarkerAdder(
  private val projectName: String,
) {
  private val directory =
    directory(
      filePath(
        env("THORG_ROOT"),
        OUT_DIR,
        TEST_RUN_MARKERS_DIR,
        projectName,
      ),
    )

  companion object {
    /** Output directory name under THORG_ROOT. */
    const val OUT_DIR = ".out"

    /** Test run markers directory name under OUT_DIR. */
    const val TEST_RUN_MARKERS_DIR = "test_run_markers"
  }

  init {
    directory.mkdirs()
  }

  fun markJVMIntegRan() {
    mark("jvm-integ")
  }

  fun markJVMUnitRan() {
    mark("jvm-unit")
  }

  fun markJVMLoadRan() {
    mark("jvm-load")
  }

  private fun mark(type: String) {
    directory.resolve(type).writeText("RAN_AT:${system().currentTimeMillis()}")
  }
}
