package com.asgard.core.file.lock

import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath
import com.asgard.core.lifecycle.use
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.platform.pidGetter
import com.asgard.core.testTools.tmpTestDir
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

@OptIn(ExperimentalKotest::class)
class PidWritingProcessFileLockIntegTest :
  AsgardDescribeSpec({

    describe("PidWritingProcessFileLockIntegTest").config(enabledIf = { isIntegTestEnabled() }) {

      val testDir = tmpTestDir()
      val sep = SimplifiedOS.CURRENT.fileSeparator

      fun lockPath(name: String): FilePath = filePath("${testDir.absoluteNormalizedPathStr}$sep$name.pid")

      describe("GIVEN PidWritingProcessFileLock") {

        describe("WHEN acquire is called") {
          it("THEN should acquire the lock and write PID to the file") {
            val pidFilePath = lockPath("pid_write_test")
            val lock = PidWritingProcessFileLock(outFactory, pidFilePath)

            lock.use {
              lock.acquire()
              lock.isHeld shouldBe true

              // Verify PID was written to file.
              // Use lock.readContent() instead of pidFilePath.toFile().readText() because
              // on Windows, files locked with FileChannel are exclusively locked.
              val fileContent = lock.readContent()
              val expectedPid = pidGetter().getPID().toString()
              fileContent shouldContain expectedPid
            }
          }
        }

        describe("WHEN release is called after acquire") {
          it("THEN should release the lock") {
            val pidFilePath = lockPath("release_test")
            val lock = PidWritingProcessFileLock(outFactory, pidFilePath)

            lock.acquire()
            lock.isHeld shouldBe true

            lock.release()
            lock.isHeld shouldBe false
          }
        }

        describe("WHEN isHeld is checked before acquire") {
          it("THEN should return false") {
            val pidFilePath = lockPath("is_held_before_acquire")
            val lock = PidWritingProcessFileLock(outFactory, pidFilePath)

            lock.isHeld shouldBe false

            // Clean up
            lock.close()
          }
        }

        describe("WHEN close is called (via AsgardCloseable)") {
          it("THEN should release the lock") {
            val pidFilePath = lockPath("close_test")
            val lock = PidWritingProcessFileLock(outFactory, pidFilePath)

            lock.acquire()
            lock.isHeld shouldBe true

            lock.close()
            lock.isHeld shouldBe false
          }
        }
      }
    }
  })
